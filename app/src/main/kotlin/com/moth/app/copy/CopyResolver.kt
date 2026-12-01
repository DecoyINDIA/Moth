package com.moth.app.copy

import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

enum class CopySurface { LIVE, RECAP, CITY, EQUIVALENT, WIN }
enum class CopyTone { PLAIN, PLAYFUL, ROAST }
enum class CopyReviewStatus { DRAFT, DRAFT_RESEARCH_ONLY, APPROVED }
enum class CopyTrigger {
    ACTIVITY_DONE, ACTIVITY_FITS, ACTIVITY_NONE, ACTIVITY_SHORT, BREAK_CHOSEN, CHECKIN_DONE,
    COUNT_ESTIMATED, COUNT_VALID, FEED_TIME_VALID, GOAL_CHANGED, GOAL_MET, PAUSED,
    RANK_AVAILABLE, RANK_OFF, RANK_SPARSE, RANK_STALE, RETURN_AFTER_GAP,
    SESSION_END, SESSION_END_COUNT_VALID, SESSION_END_TIME_ONLY, THRESHOLD, TIME_ONLY,
}

/** Approval metadata is an engineering gate, never legal or cultural certification. */
data class CopyApproval(val reviewReference: String, val reviewedAt: String, val minimumAge: Int)

data class CopyEntry(
    val id: String,
    val locale: String,
    val surface: CopySurface,
    val trigger: CopyTrigger,
    val tone: CopyTone,
    val minimumAge: Int,
    val reviewStatus: CopyReviewStatus,
    val text: String,
    val placeholders: Set<String> = emptySet(),
    val approval: CopyApproval? = null,
)

data class CopyBand(val lower: Int, val upper: Int)

/** Only caller-verified factual values belong here; no feed content is accepted. */
data class CopyFacts(
    val count: Int? = null,
    val minutes: Int? = null,
    val city: String? = null,
    val band: CopyBand? = null,
    val activity: String? = null,
    val units: Int? = null,
    val manualTimeKnown: Boolean = false,
    val appTimeVerified: Boolean = false,
    val feedTimeVerified: Boolean = false,
    val countVerified: Boolean = false,
    val estimateValidated: Boolean = false,
    val comparisonEligible: Boolean = false,
    val comparisonFresh: Boolean = false,
    val selectedActivity: Boolean = false,
    val goalMet: Boolean = false,
)

data class RuntimeCopyRequest(
    val locale: String,
    val surface: CopySurface,
    val trigger: CopyTrigger,
    val tone: CopyTone = CopyTone.PLAIN,
    val ageFloor: Int? = null,
    val humorOptIn: Boolean = false,
    val userInitiated: Boolean = false,
    val facts: CopyFacts = CopyFacts(),
)

/** Preview is a separate operation: only an explicit recap-copy request can use draft prose. */
data class PreviewCopyRequest(
    val locale: String,
    val ageFloor: Int?,
    val tone: CopyTone,
    val explicitlyRequested: Boolean,
)

data class CopyResolution(
    val text: String,
    val sourceId: String? = null,
    val locale: String = "en-001",
    val draftPreview: Boolean = false,
) {
    val usedFallback: Boolean get() = sourceId == null
}

class CopyResolver(private val entries: List<CopyEntry>) {
    /** Current bundled entries are all drafts, so normal runtime always uses neutral UI copy. */
    fun runtime(request: RuntimeCopyRequest, neutralFallback: String): CopyResolution {
        val fallback = CopyResolution(neutralFallback)
        val age = request.ageFloor ?: return fallback
        if (age !in 13..130 || request.tone == CopyTone.ROAST) return fallback
        if (!triggerBelongsToSurface(request.surface, request.trigger) || !factsPermit(request)) return fallback
        if (request.tone != CopyTone.PLAIN && (!request.humorOptIn || !request.userInitiated)) return fallback
        // Comparison and per-count/per-time copy remain neutral, even after ordinary copy review.
        if (request.surface == CopySurface.CITY && request.tone != CopyTone.PLAIN) return fallback
        if (request.surface == CopySurface.LIVE && request.trigger != CopyTrigger.THRESHOLD && request.tone != CopyTone.PLAIN) return fallback
        val candidates = entries.asSequence().filter { entry ->
            entry.surface == request.surface && entry.trigger == request.trigger && validEntry(entry) &&
                approvedFor(entry, age) && entry.tone != CopyTone.ROAST
        }
        val selected = candidates.filter { it.locale == request.locale && it.tone == request.tone }.sortedBy { it.id }.firstOrNull()
            ?: candidates.filter { it.locale == "en-001" && it.tone == CopyTone.PLAIN }.sortedBy { it.id }.firstOrNull()
            ?: return fallback
        val rendered = render(selected, request.facts, request.locale) ?: return fallback
        return CopyResolution(rendered, selected.id, selected.locale)
    }

    /** Never calls the runtime path and never accepts rank/count triggers or factual placeholders. */
    fun preview(request: PreviewCopyRequest, neutralFallback: String): CopyResolution {
        val fallback = CopyResolution(neutralFallback)
        val age = request.ageFloor ?: return fallback
        if (!request.explicitlyRequested || request.tone != CopyTone.PLAYFUL || age !in 13..130) return fallback
        val candidates = entries.asSequence().filter { entry ->
            validEntry(entry) && entry.surface == CopySurface.RECAP && entry.trigger == CopyTrigger.SESSION_END &&
                entry.tone == CopyTone.PLAYFUL && entry.minimumAge <= age && entry.placeholders.isEmpty() &&
                (entry.reviewStatus == CopyReviewStatus.DRAFT || approvedFor(entry, age))
        }
        val selected = candidates.filter { it.locale == request.locale }.sortedBy { it.id }.firstOrNull()
            ?: candidates.filter { it.locale == "en-001" }.sortedBy { it.id }.firstOrNull()
            ?: return fallback
        return CopyResolution(selected.text, selected.id, selected.locale, selected.reviewStatus == CopyReviewStatus.DRAFT)
    }

    private fun approvedFor(entry: CopyEntry, age: Int): Boolean {
        val approval = entry.approval ?: return false
        return entry.reviewStatus == CopyReviewStatus.APPROVED && entry.minimumAge in 13..age &&
            approval.minimumAge in entry.minimumAge..age && approval.reviewReference.isNotBlank() &&
            runCatching { LocalDate.parse(approval.reviewedAt) }.isSuccess
    }

    private fun validEntry(entry: CopyEntry): Boolean {
        val used = PLACEHOLDER.findAll(entry.text).map { it.groupValues[1] }.toSet()
        val remaining = PLACEHOLDER.replace(entry.text, "")
        return entry.id.isNotBlank() && entry.locale in LOCALES && entry.text.isNotBlank() && entry.text.length <= 280 &&
            entry.minimumAge in 13..130 && used == entry.placeholders && used.all { it in ALLOWED_PLACEHOLDERS } &&
            '{' !in remaining && '}' !in remaining && entry.text.none { it.isISOControl() } &&
            triggerBelongsToSurface(entry.surface, entry.trigger) &&
            !(entry.surface == CopySurface.CITY && entry.tone == CopyTone.ROAST)
    }

    private fun factsPermit(request: RuntimeCopyRequest): Boolean = with(request.facts) {
        when (request.trigger) {
            CopyTrigger.COUNT_VALID, CopyTrigger.SESSION_END_COUNT_VALID -> countVerified && count != null && count >= 0
            CopyTrigger.COUNT_ESTIMATED -> estimateValidated && count != null && count >= 0
            CopyTrigger.FEED_TIME_VALID -> feedTimeVerified
            CopyTrigger.TIME_ONLY, CopyTrigger.SESSION_END_TIME_ONLY -> appTimeVerified
            CopyTrigger.RANK_AVAILABLE -> comparisonEligible && comparisonFresh && band != null && city != null && validBand(band)
            CopyTrigger.ACTIVITY_FITS -> selectedActivity && activity != null && units != null && units > 0
            CopyTrigger.ACTIVITY_SHORT -> selectedActivity && activity != null && request.userInitiated
            CopyTrigger.GOAL_MET -> goalMet && request.userInitiated
            CopyTrigger.THRESHOLD, CopyTrigger.GOAL_CHANGED, CopyTrigger.ACTIVITY_DONE,
            CopyTrigger.BREAK_CHOSEN, CopyTrigger.CHECKIN_DONE -> request.userInitiated
            else -> true
        }
    }

    private fun render(entry: CopyEntry, facts: CopyFacts, locale: String): String? {
        if ("count" in entry.placeholders && !facts.countVerified && !facts.estimateValidated) return null
        if ("activity" in entry.placeholders && !facts.selectedActivity) return null
        if ("minutes" in entry.placeholders) {
            val timeKnown = when (entry.trigger) {
                CopyTrigger.TIME_ONLY, CopyTrigger.SESSION_END_TIME_ONLY -> facts.appTimeVerified
                CopyTrigger.COUNT_VALID, CopyTrigger.COUNT_ESTIMATED, CopyTrigger.FEED_TIME_VALID, CopyTrigger.SESSION_END_COUNT_VALID -> facts.feedTimeVerified
                else -> facts.manualTimeKnown || facts.appTimeVerified || facts.feedTimeVerified
            }
            if (!timeKnown) return null
        }
        val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag(locale))
        fun number(value: Int?, positive: Boolean = false): String? = value?.takeIf { if (positive) it > 0 else it >= 0 }?.let { formatter.format(it) }
        fun label(value: String?): String? = value?.takeIf { it.isNotBlank() && it.length <= 80 && it.none { char -> char.isISOControl() || char in "{}" || char in '\u202A'..'\u202E' || char in '\u2066'..'\u2069' } }?.let { "\u2068$it\u2069" }
        val values = mapOf(
            "count" to number(facts.count), "minutes" to number(facts.minutes), "units" to number(facts.units, positive = true),
            "city" to label(facts.city), "activity" to label(facts.activity),
            "band" to facts.band?.takeIf(::validBand)?.let { "${formatter.format(it.lower)}–${formatter.format(it.upper)}" },
        )
        if (entry.placeholders.any { values[it] == null }) return null
        return PLACEHOLDER.replace(entry.text) { match -> requireNotNull(values[match.groupValues[1]]) }
    }

    private fun validBand(band: CopyBand): Boolean = band.lower in 0..90 && band.upper == band.lower + 10 && band.lower % 10 == 0

    private fun triggerBelongsToSurface(surface: CopySurface, trigger: CopyTrigger): Boolean = trigger in when (surface) {
        CopySurface.LIVE -> setOf(CopyTrigger.COUNT_VALID, CopyTrigger.COUNT_ESTIMATED, CopyTrigger.FEED_TIME_VALID, CopyTrigger.TIME_ONLY, CopyTrigger.THRESHOLD, CopyTrigger.PAUSED)
        CopySurface.RECAP -> setOf(CopyTrigger.SESSION_END, CopyTrigger.SESSION_END_COUNT_VALID, CopyTrigger.SESSION_END_TIME_ONLY)
        CopySurface.CITY -> setOf(CopyTrigger.RANK_AVAILABLE, CopyTrigger.RANK_OFF, CopyTrigger.RANK_SPARSE, CopyTrigger.RANK_STALE)
        CopySurface.EQUIVALENT -> setOf(CopyTrigger.ACTIVITY_FITS, CopyTrigger.ACTIVITY_SHORT, CopyTrigger.ACTIVITY_NONE)
        CopySurface.WIN -> setOf(CopyTrigger.GOAL_MET, CopyTrigger.GOAL_CHANGED, CopyTrigger.BREAK_CHOSEN, CopyTrigger.ACTIVITY_DONE, CopyTrigger.RETURN_AFTER_GAP, CopyTrigger.CHECKIN_DONE)
    }

    companion object {
        val LOCALES: Set<String> = setOf("en-001", "hi-Latn-IN", "pt-BR", "fil-PH", "en-GB", "es-MX")
        private val ALLOWED_PLACEHOLDERS = setOf("count", "minutes", "city", "band", "activity", "units")
        private val PLACEHOLDER = Regex("\\{([a-z_]+)\\}")
    }
}
