package com.ikshana.vikiran

import com.ikshana.vikiran.ui.ReadingFlow
import com.ikshana.vikiran.ui.ReadingPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingFlowTest {
    @Test
    fun getMyReading_movesFromIdleToChecking_andDoesNotShowAResultYet() {
        val checking = ReadingFlow.onStart(ReadingPhase.IDLE)
        assertEquals(ReadingPhase.CHECKING, checking)
        assertEquals(ReadingPhase.IDLE, ReadingFlow.onCheckFinished(ReadingPhase.IDLE))
    }

    @Test
    fun finishedCheck_showsTheResult_andCheckAgainStartsOver() {
        val ready = ReadingFlow.onCheckFinished(ReadingPhase.CHECKING)
        assertEquals(ReadingPhase.READY, ready)
        assertEquals(ReadingPhase.CHECKING, ReadingFlow.onStart(ready))
        assertEquals(ReadingPhase.READY, ReadingFlow.onCheckFinished(ReadingFlow.onStart(ready)))
    }

    @Test
    fun checkWindow_isAFewSeconds() {
        assertEquals(4_000L, ReadingFlow.CHECK_WINDOW_MS)
    }
}
