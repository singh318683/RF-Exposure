package com.ikshana.vikiran

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.ui.LimitRow
import com.ikshana.vikiran.ui.highlightedLimitRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitMeaningTest {
    @Test
    fun highlightsTheCurrentZone() {
        assertEquals(setOf(LimitRow.NORMAL), highlightedLimitRows(4.0))
        assertEquals(setOf(LimitRow.MODERATE), highlightedLimitRows(20.0))
        assertEquals(setOf(LimitRow.HIGH), highlightedLimitRows(70.0))
    }

    @Test
    fun overOneHundred_staysHighAndAddsTheExtraLine() {
        assertEquals(ExposureZone.HIGH, ExposureMath.exposureZone(140.0))
        val rows = highlightedLimitRows(140.0)
        assertTrue(rows.contains(LimitRow.HIGH))
        assertTrue(rows.contains(LimitRow.OVER_LIMIT))
    }
}
