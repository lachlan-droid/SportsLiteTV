package com.nuvio.tv.livetv.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRefreshPolicyTest {
    private val now = 100_000_000L
    private val sixHours = 21_600_000L

    @Test fun playlistAgeIsCheckedOnlyAtLaunch() {
        assertFalse(LiteRefreshPolicy.playlistDue(now, now - sixHours + 1, true, false, false))
        assertTrue(LiteRefreshPolicy.playlistDue(now, now - sixHours, true, false, false))
        assertFalse(LiteRefreshPolicy.playlistDue(now, 0, false, false, false))
        assertTrue(LiteRefreshPolicy.playlistDue(now, 0, true, false, false))
    }

    @Test fun onlyManualRetryClearsAFailure() {
        assertFalse(LiteRefreshPolicy.playlistDue(now, 0, true, true, false))
        assertTrue(LiteRefreshPolicy.playlistDue(now, now, false, true, true))
        assertTrue(LiteRefreshPolicy.playlistDue(now, now, false, false, true))
    }

    @Test fun guideHasAnIndependentTwelveHourClock() {
        assertFalse(LiteRefreshPolicy.guideDue(now, now - sixHours * 2 + 1))
        assertTrue(LiteRefreshPolicy.guideDue(now, now - sixHours * 2))
        assertTrue(LiteRefreshPolicy.guideDue(now, now + 1))
    }

    @Test fun queuePreservesLaunchAndExplicitRequests() {
        val startup = GuideRefreshRequest(automatic = true, launchCheck = true)
        val retry = GuideRefreshRequest(forceIds = setOf("x"))
        val merged = startup.merge(retry)
        assertTrue(merged.launchCheck && "x" in merged.forceIds)
        assertFalse(merged.automatic)
        assertFalse(retry.merge(GuideRefreshRequest(forceEpg = true)).launchCheck)
    }
}
