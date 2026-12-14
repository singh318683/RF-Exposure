package com.ikshana.vikiran

import com.ikshana.vikiran.ui.shouldShowWelcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeGateTest {
    @Test
    fun firstLaunch_waitsUntilTheFlagIsRead_thenShowsWelcome() {
        assertNull(shouldShowWelcome(seen = null, replay = false))
        assertTrue(shouldShowWelcome(seen = false, replay = false)!!)
    }

    @Test
    fun laterLaunches_skipWelcome_untilInfoIsTapped() {
        assertFalse(shouldShowWelcome(seen = true, replay = false)!!)
        assertTrue(shouldShowWelcome(seen = true, replay = true)!!)
    }
}
