package com.moth.app.measurement

/**
 * Text drawn inside the notification's status bar icon for the unverified tester total. The status bar icon is
 * tiny, so the text is short: the number up to 999, then thousands as "1k" to "99k", then "99k+".
 */
object StatusBadgeText {
    fun of(count: Long): String = when {
        count < 0 -> "0"
        count < 1_000 -> count.toString()
        count < 100_000 -> "${count / 1_000}k"
        else -> "99k+"
    }
}
