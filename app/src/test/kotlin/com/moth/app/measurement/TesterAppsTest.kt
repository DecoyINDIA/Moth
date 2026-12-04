package com.moth.app.measurement

import com.moth.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TesterAppsTest {
    @Test
    fun watchesTheFiveTesterApps() {
        assertEquals(
            setOf("com.instagram.android", "com.google.android.youtube", "com.facebook.katana",
                "com.instagram.barcelona", "com.twitter.android"),
            TesterApps.watched,
        )
    }

    @Test
    fun labelsEachWatchedAppAndNoOther() {
        assertEquals(R.string.app_facebook, TesterApps.label(TesterApps.FACEBOOK))
        assertEquals(R.string.app_threads, TesterApps.label(TesterApps.THREADS))
        assertEquals(R.string.app_x, TesterApps.label(TesterApps.X))
        assertNull(TesterApps.label("com.example.other"))
    }

    @Test
    fun listFeedScrollsInANewlyWatchedAppAreNotCounted() {
        val tallies = AppTallies(pageHeight = 2000)
        tallies.open(TesterApps.THREADS)
        // A timeline reports several items per scroll: a list, not a full-screen pager.
        assertEquals(false, tallies.scrolled("androidx.recyclerview.widget.RecyclerView", 3, 7, 400, 0))
        assertEquals(0L, tallies.total)
        tallies.open(TesterApps.FACEBOOK)
        assertEquals(true, tallies.scrolled("androidx.viewpager2.widget.ViewPager2", 0, 0))
        assertEquals(true, tallies.scrolled("androidx.viewpager2.widget.ViewPager2", 1, 1))
        assertEquals(listOf(TesterApps.THREADS to 0L, TesterApps.FACEBOOK to 2L), tallies.counts())
    }

    @Test
    fun restoredCountsAddToTodayAndResetClearsThem() {
        val tallies = AppTallies(pageHeight = 2000)
        tallies.open(TesterApps.INSTAGRAM)
        assertEquals(true, tallies.scrolled("androidx.viewpager2.widget.ViewPager2", 0, 0))
        tallies.restore(TesterApps.INSTAGRAM, 10)
        tallies.restore(TesterApps.X, 2)
        assertEquals(13L, tallies.total)
        // The pager baseline is unchanged: the next page still counts once.
        assertEquals(true, tallies.scrolled("androidx.viewpager2.widget.ViewPager2", 1, 1))
        assertEquals(listOf(TesterApps.INSTAGRAM to 12L, TesterApps.X to 2L), tallies.counts())
        tallies.reset()
        assertEquals(0L, tallies.total)
    }
}
