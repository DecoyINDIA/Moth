#!/usr/bin/env python3
"""Deterministically preserve the supplied draft copy bank; never promote approval status."""
from __future__ import annotations

import argparse
import hashlib
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/research/SOURCE_BRIEF.md"
ASSETS = ROOT / "app/src/main/assets/copy"
GENERATED = ROOT / "app/src/main/kotlin/com/moth/app/copy/ResearchCopyCatalog.kt"
LOCALES = ("en-001", "hi-Latn-IN", "pt-BR", "fil-PH", "en-GB", "es-MX")
IDENTIFIER = re.compile(r"(en-001|hi-Latn-IN|pt-BR|fil-PH|en-GB|es-MX)-\d{3}")
PLACEHOLDER = re.compile(r"\{([a-z_]+)\}")
ALLOWED_PLACEHOLDERS = {"count", "minutes", "city", "band", "activity", "units"}
SURFACES = {"live", "recap", "city", "equivalent", "win"}
TONES = {"plain", "playful", "roast"}
TRIGGERS = {
    "activity_done", "activity_fits", "activity_none", "activity_short", "break_chosen",
    "checkin_done", "count_estimated", "count_valid", "feed_time_valid", "goal_changed",
    "goal_met", "paused", "rank_available", "rank_off", "rank_sparse", "rank_stale",
    "return_after_gap", "session_end", "session_end_count_valid", "session_end_time_only",
    "threshold", "time_only",
}


def parse_source() -> list[dict]:
    entries = []
    for number, line in enumerate(SOURCE.read_text(encoding="utf-8").splitlines(), 1):
        cells = [cell.strip() for cell in line.split("|")[1:-1]]
        if len(cells) != 8 or not IDENTIFIER.fullmatch(cells[0]):
            continue
        identifier, locale, surface, trigger, tone, age, status, copy = cells
        if locale not in LOCALES or not identifier.startswith(locale + "-"):
            raise ValueError(f"Locale/identifier mismatch at source line {number}")
        if surface not in SURFACES or tone not in TONES or trigger not in TRIGGERS:
            raise ValueError(f"Unknown authored field at source line {number}")
        if status not in {"draft", "draft_research_only"}:
            raise ValueError("This importer cannot authorize production copy")
        placeholders = sorted(set(PLACEHOLDER.findall(copy)))
        if set(placeholders) - ALLOWED_PLACEHOLDERS:
            raise ValueError(f"Unknown placeholder at source line {number}")
        if "{" in PLACEHOLDER.sub("", copy) or "}" in PLACEHOLDER.sub("", copy):
            raise ValueError(f"Malformed placeholder at source line {number}")
        entry = {
            "id": identifier,
            "locale": locale,
            "surface": surface,
            "trigger": trigger,
            "tone": tone,
            "minimum_age": int(age),
            "review_status": status,
            "text": copy,
            "placeholders": placeholders,
            "max_rendered_lines": 2,
            "approval": None,
            "source_line": number,
        }
        if tone == "roast" and entry["minimum_age"] < 18:
            raise ValueError(f"Invalid roast age at source line {number}")
        if surface == "city" and tone == "roast" and status != "draft_research_only":
            raise ValueError(f"City roast must remain research-only at source line {number}")
        entries.append(entry)
    if len(entries) != 225 or len({entry["id"] for entry in entries}) != 225:
        raise ValueError("Expected exactly 225 unique authored rows")
    for locale in LOCALES:
        expected = 100 if locale == "en-001" else 25
        if sum(entry["locale"] == locale for entry in entries) != expected:
            raise ValueError(f"Incomplete locale {locale}")
    return entries


def encoded(value: object) -> str:
    return json.dumps(value, ensure_ascii=False, indent=2) + "\n"


def kotlin_string(value: str) -> str:
    # JSON string escaping is valid Kotlin here after escaping interpolation dollars.
    return json.dumps(value, ensure_ascii=False).replace("$", "\\$")


def outputs() -> dict[Path, str]:
    entries = parse_source()
    source_hash = hashlib.sha256(SOURCE.read_bytes()).hexdigest()
    generated: dict[Path, str] = {}
    for locale in LOCALES:
        generated[ASSETS / f"{locale}.json"] = encoded({
            "schema_version": "1.0.0",
            "pack_version": "2026.12.01-draft",
            "locale": locale,
            "source_document": "PULSEBAR-MASTER-002",
            "source_sha256": source_hash,
            "production_approved": False,
            "entries": [entry for entry in entries if entry["locale"] == locale],
        })
    generated[ASSETS / "provenance.json"] = encoded({
        "source_path": "docs/research/SOURCE_BRIEF.md",
        "source_document": "PULSEBAR-MASTER-002",
        "source_sha256": source_hash,
        "research_cutoff_as_supplied": "2026-12-01",
        "importer": "scripts/import_research_copy.py",
        "schema_version": "1.0.0",
        "entry_count": len(entries),
        "locale_counts": {locale: sum(entry["locale"] == locale for entry in entries) for locale in LOCALES},
        "status_counts": {status: sum(entry["review_status"] == status for entry in entries) for status in ("draft", "draft_research_only")},
        "approval": None,
        "notes": [
            "The consolidated supplied report is the source; original PDFs were not independently supplied.",
            "Text, identifiers, age floors, triggers, and draft status are preserved exactly.",
            "Import validation does not establish language authenticity, safety, efficacy, or legal approval.",
            "Runtime selection uses a compiled typed catalog generated from these same rows; JSON is retained for review and localization.",
            "Only explicitly requested, labeled recap-copy previews may use eligible draft playful rows.",
        ],
    })
    lines = [
        "// Generated by scripts/import_research_copy.py. Do not edit; all rows retain source review status.",
        "// Source SHA-256: " + source_hash,
        "package com.moth.app.copy",
        "",
        "object ResearchCopyCatalog {",
        "    val entries: List<CopyEntry> = listOf(",
    ]
    for entry in entries:
        placeholders = "setOf(" + ", ".join(kotlin_string(value) for value in entry["placeholders"]) + ")" if entry["placeholders"] else "emptySet()"
        fields = [kotlin_string(entry["id"]), kotlin_string(entry["locale"]),
                  "CopySurface." + entry["surface"].upper(), "CopyTrigger." + entry["trigger"].upper(),
                  "CopyTone." + entry["tone"].upper(), str(entry["minimum_age"]),
                  "CopyReviewStatus." + entry["review_status"].upper(), kotlin_string(entry["text"]), placeholders]
        lines.append("        CopyEntry(" + ", ".join(fields) + "),")
    lines += ["    )", "}", ""]
    generated[GENERATED] = "\n".join(lines)
    return generated


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Verify exact generated output without changing files")
    arguments = parser.parse_args()
    stale = []
    for path, content in outputs().items():
        if arguments.check:
            if not path.exists() or path.read_text(encoding="utf-8") != content:
                stale.append(str(path.relative_to(ROOT)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
    if stale:
        print("Copy catalog differs from archived source: " + ", ".join(stale))
        return 1
    print("225 source rows / 6 locale packs / draft gates preserved" + (" (verified)" if arguments.check else " (generated)"))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
