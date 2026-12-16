package com.nuvio.tv.livetv.data

internal object LiteRefreshPolicy {
    const val PLAYLIST_HOURS = 6
    const val GUIDE_HOURS = 12
    const val HISTORY_HOURS = 24
    const val FUTURE_DAYS = 3
    private const val HOUR = 3_600_000L

    fun playlistDue(now: Long, saved: Long, launch: Boolean, failed: Boolean, forced: Boolean): Boolean =
        forced || (launch && !failed && (saved <= 0 || saved > now || now - saved >= PLAYLIST_HOURS * HOUR))

    fun guideDue(now: Long, saved: Long): Boolean =
        saved <= 0 || saved > now || now - saved >= GUIDE_HOURS * HOUR
}
