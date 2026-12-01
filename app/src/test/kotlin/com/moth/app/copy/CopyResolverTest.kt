package com.moth.app.copy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyResolverTest {
    private val fallback = "Choose what you want to do next."
    private val allFacts = CopyFacts(
        count = 3, minutes = 2, city = "Bhubaneswar", band = CopyBand(70, 80),
        activity = "reading", units = 1, manualTimeKnown = true, appTimeVerified = true,
        feedTimeVerified = true, countVerified = true, estimateValidated = true,
        comparisonEligible = true, comparisonFresh = true, selectedActivity = true, goalMet = true,
    )

    // Synthetic approval fixtures exercise code gates only; they approve no real wording.
    private fun approved(
        id: String = "fixture-approved",
        locale: String = "en-001",
        text: String = "Session complete.",
        surface: CopySurface = CopySurface.RECAP,
        trigger: CopyTrigger = CopyTrigger.SESSION_END,
        tone: CopyTone = CopyTone.PLAIN,
        placeholders: Set<String> = emptySet(),
        minimumAge: Int = 13,
    ) = CopyEntry(id, locale, surface, trigger, tone, minimumAge, CopyReviewStatus.APPROVED, text, placeholders, CopyApproval("synthetic-test-evidence", "2026-12-01", minimumAge))

    @Test fun `every bundled research entry is denied in normal runtime even with all contextual gates true`() {
        val resolver = CopyResolver(ResearchCopyCatalog.entries)
        assertEquals(225, ResearchCopyCatalog.entries.size)
        ResearchCopyCatalog.entries.forEach { entry ->
            val result = resolver.runtime(RuntimeCopyRequest(entry.locale, entry.surface, entry.trigger, entry.tone, 18, humorOptIn = true, userInitiated = true, facts = allFacts), fallback)
            assertEquals(entry.id, fallback, result.text)
            assertTrue(entry.id, result.usedFallback)
            assertFalse(result.draftPreview)
        }
    }

    @Test fun `an explicit selected regional playful preview stays a labeled draft`() {
        val resolver = CopyResolver(ResearchCopyCatalog.entries)
        val result = resolver.preview(PreviewCopyRequest("pt-BR", 13, CopyTone.PLAYFUL, true), fallback)
        assertEquals("pt-BR", result.locale)
        assertEquals("pt-BR-006", result.sourceId)
        assertEquals("Acabou o rolê no feed. E agora?", result.text)
        assertTrue(result.draftPreview)
    }

    @Test fun `all six preview packs resolve only eligible recap wording`() {
        val resolver = CopyResolver(ResearchCopyCatalog.entries)
        CopyResolver.LOCALES.forEach { locale ->
            val result = resolver.preview(PreviewCopyRequest(locale, 13, CopyTone.PLAYFUL, true), fallback)
            assertEquals(locale, result.locale)
            val entry = ResearchCopyCatalog.entries.single { it.id == result.sourceId }
            assertEquals(CopySurface.RECAP, entry.surface)
            assertEquals(CopyTrigger.SESSION_END, entry.trigger)
            assertEquals(CopyTone.PLAYFUL, entry.tone)
            assertTrue(entry.placeholders.isEmpty())
        }
    }

    @Test fun `preview requires explicit request known eligible age and selected playful tone`() {
        val resolver = CopyResolver(ResearchCopyCatalog.entries)
        val rejected = listOf(
            PreviewCopyRequest("en-001", 18, CopyTone.PLAYFUL, false),
            PreviewCopyRequest("en-001", null, CopyTone.PLAYFUL, true),
            PreviewCopyRequest("en-001", 12, CopyTone.PLAYFUL, true),
            PreviewCopyRequest("en-001", 18, CopyTone.PLAIN, true),
            PreviewCopyRequest("en-001", 18, CopyTone.ROAST, true),
        )
        rejected.forEach { assertTrue(resolver.preview(it, fallback).usedFallback) }
    }

    @Test fun `missing locale has global preview fallback without an invented regional claim`() {
        val result = CopyResolver(ResearchCopyCatalog.entries).preview(PreviewCopyRequest("zz-XX", 18, CopyTone.PLAYFUL, true), fallback)
        assertEquals("en-001", result.locale)
        assertTrue(result.draftPreview)
    }

    @Test fun `approved status without evidence does not authorize runtime copy`() {
        val entry = approved().copy(approval = null)
        val result = CopyResolver(listOf(entry)).runtime(RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = 18), fallback)
        assertTrue(result.usedFallback)
    }

    @Test fun `invalid approval date and a higher reviewed age floor fail closed`() {
        val request = RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = 13)
        val invalidDate = approved().copy(approval = CopyApproval("fixture", "2026-99-42", 13))
        val adultOnly = approved().copy(approval = CopyApproval("fixture", "2026-12-01", 18))
        assertTrue(CopyResolver(listOf(invalidDate)).runtime(request, fallback).usedFallback)
        assertTrue(CopyResolver(listOf(adultOnly)).runtime(request, fallback).usedFallback)
    }

    @Test fun `unknown or under thirteen age can never enter normal catalog runtime`() {
        val resolver = CopyResolver(listOf(approved()))
        listOf(null, 12).forEach { age ->
            assertTrue(resolver.runtime(RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = age), fallback).usedFallback)
        }
    }

    @Test fun `manual or app time cannot qualify a measured count template`() {
        val entry = approved(text = "{count} exposures · {minutes} min", surface = CopySurface.LIVE, trigger = CopyTrigger.COUNT_VALID, placeholders = setOf("count", "minutes"))
        val resolver = CopyResolver(listOf(entry))
        val request = RuntimeCopyRequest("en-001", CopySurface.LIVE, CopyTrigger.COUNT_VALID, ageFloor = 18)
        assertTrue(resolver.runtime(request.copy(facts = CopyFacts(count = 3, minutes = 2, manualTimeKnown = true)), fallback).usedFallback)
        assertTrue(resolver.runtime(request.copy(facts = CopyFacts(count = 3, minutes = 2, appTimeVerified = true)), fallback).usedFallback)
        assertTrue(resolver.runtime(request.copy(facts = CopyFacts(count = 3, minutes = 2, countVerified = true)), fallback).usedFallback)
        assertEquals("3 exposures · 2 min", resolver.runtime(request.copy(facts = allFacts), fallback).text)
    }

    @Test fun `missing values never become zero or literal placeholders`() {
        val entry = approved(text = "{minutes} min.", placeholders = setOf("minutes"))
        val resolver = CopyResolver(listOf(entry))
        val request = RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = 18)
        assertTrue(resolver.runtime(request, fallback).usedFallback)
        assertTrue(resolver.runtime(request.copy(facts = CopyFacts(minutes = -1, manualTimeKnown = true)), fallback).usedFallback)
        assertEquals("2 min.", resolver.runtime(request.copy(facts = CopyFacts(minutes = 2, manualTimeKnown = true)), fallback).text)
    }

    @Test fun `malformed or undeclared template variables fall back safely`() {
        val request = RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = 18, facts = allFacts)
        val unsafe = listOf(
            approved(text = "{password}", placeholders = setOf("password")),
            approved(text = "{minutes}", placeholders = emptySet()),
            approved(text = "{minutes", placeholders = emptySet()),
        )
        unsafe.forEach { assertTrue(CopyResolver(listOf(it)).runtime(request, fallback).usedFallback) }
    }

    @Test fun `stale or ineligible comparisons never get a factual band sentence`() {
        val entry = approved(text = "{city}: {band} among participants.", surface = CopySurface.CITY, trigger = CopyTrigger.RANK_AVAILABLE, placeholders = setOf("city", "band"))
        val resolver = CopyResolver(listOf(entry))
        val request = RuntimeCopyRequest("en-001", CopySurface.CITY, CopyTrigger.RANK_AVAILABLE, ageFloor = 18, facts = allFacts)
        assertTrue(resolver.runtime(request.copy(facts = allFacts.copy(comparisonFresh = false)), fallback).usedFallback)
        assertTrue(resolver.runtime(request.copy(facts = allFacts.copy(comparisonEligible = false)), fallback).usedFallback)
        assertTrue(resolver.runtime(request.copy(facts = allFacts.copy(band = CopyBand(71, 80))), fallback).usedFallback)
        assertFalse(resolver.runtime(request, fallback).usedFallback)
    }

    @Test fun `city roasts and unsolicited humor remain disabled even with an approval fixture`() {
        val roast = approved(surface = CopySurface.CITY, trigger = CopyTrigger.RANK_AVAILABLE, tone = CopyTone.ROAST, minimumAge = 18)
        val playful = approved(tone = CopyTone.PLAYFUL)
        val resolver = CopyResolver(listOf(roast, playful))
        assertTrue(resolver.runtime(RuntimeCopyRequest("en-001", CopySurface.CITY, CopyTrigger.RANK_AVAILABLE, CopyTone.ROAST, 18, true, true, allFacts), fallback).usedFallback)
        assertTrue(resolver.runtime(RuntimeCopyRequest("en-001", CopySurface.RECAP, CopyTrigger.SESSION_END, CopyTone.PLAYFUL, 18, true, false, allFacts), fallback).usedFallback)
        assertTrue(CopyResolver(listOf(roast)).preview(PreviewCopyRequest("en-001", 18, CopyTone.PLAYFUL, true), fallback).usedFallback)
    }

    @Test fun `fallback never escalates plain tone and labels reject control character injection`() {
        val plain = approved(text = "Neutral fallback.")
        val playful = approved(id = "a-playful", tone = CopyTone.PLAYFUL, text = "Playful fixture.")
        val request = RuntimeCopyRequest("pt-BR", CopySurface.RECAP, CopyTrigger.SESSION_END, ageFloor = 18)
        assertEquals("Neutral fallback.", CopyResolver(listOf(plain, playful)).runtime(request, fallback).text)
        val equivalent = approved(surface = CopySurface.EQUIVALENT, trigger = CopyTrigger.ACTIVITY_FITS, text = "Could fit {activity}.", placeholders = setOf("activity"))
        assertTrue(CopyResolver(listOf(equivalent)).runtime(RuntimeCopyRequest("en-001", CopySurface.EQUIVALENT, CopyTrigger.ACTIVITY_FITS, ageFloor = 18, facts = allFacts.copy(activity = "reading\nprivate")), fallback).usedFallback)
    }
}
