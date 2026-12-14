package com.ikshana.vikiran

import com.ikshana.vikiran.ui.gaugeFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class GaugeScaleTest {
    @Test
    fun eachZoneOwnsOneThirdOfTheArc() {
        assertEquals(0f, gaugeFraction(0.0), 0.001f)
        assertEquals(1f / 6f, gaugeFraction(5.0), 0.001f)
        assertEquals(1f / 3f, gaugeFraction(10.0), 0.001f)
        assertEquals(0.5f, gaugeFraction(30.0), 0.001f)
        assertEquals(2f / 3f, gaugeFraction(50.0), 0.001f)
        assertEquals(1f, gaugeFraction(100.0), 0.001f)
        assertEquals(1f, gaugeFraction(180.0), 0.001f)
    }
}
