package com.moth.app.measurement

import com.moth.app.R

/**
 * Apps the local capture build's unverified tester tally watches, with their display names. Only the
 * capture build counts; this list carries no approval and is not used by real measurement or comparison.
 * The tally rule is a full-screen vertical pager rule, so in these apps it counts reels and short videos.
 * Ordinary list feeds (for example the Threads or X home timeline) report several items per scroll and
 * are not counted.
 */
object TesterApps {
    const val INSTAGRAM = "com.instagram.android"
    const val YOUTUBE = "com.google.android.youtube"
    const val FACEBOOK = "com.facebook.katana"
    const val THREADS = "com.instagram.barcelona"
    const val X = "com.twitter.android"

    private val labels = linkedMapOf(
        INSTAGRAM to R.string.app_instagram,
        YOUTUBE to R.string.app_youtube,
        FACEBOOK to R.string.app_facebook,
        THREADS to R.string.app_threads,
        X to R.string.app_x,
    )

    val watched: Set<String> get() = labels.keys

    /** The display name's string resource, or null for an app that is not watched. */
    fun label(packageName: String): Int? = labels[packageName]
}
