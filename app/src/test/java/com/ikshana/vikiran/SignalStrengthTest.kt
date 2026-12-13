package com.ikshana.vikiran

import com.ikshana.vikiran.domain.SignalStrength
import com.ikshana.vikiran.domain.SourceCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class SignalStrengthTest {
    @Test
    fun wifiLevels() {
        assertEquals(SignalStrength.STRONG, SignalStrength.of(SourceCategory.WIFI, "RSSI", -60.0))
        assertEquals(SignalStrength.MEDIUM, SignalStrength.of(SourceCategory.WIFI, "RSSI", -75.0))
        assertEquals(SignalStrength.WEAK, SignalStrength.of(SourceCategory.WIFI, "RSSI", -76.0))
    }

    @Test
    fun rsrpUsesLowerLevelsThanRssi() {
        assertEquals(SignalStrength.STRONG, SignalStrength.of(SourceCategory.CELLULAR, "RSRP", -88.0))
        assertEquals(SignalStrength.MEDIUM, SignalStrength.of(SourceCategory.CELLULAR, "RSSI", -88.0))
        assertEquals(SignalStrength.WEAK, SignalStrength.of(SourceCategory.CELLULAR, "SS-RSRP", -110.0))
    }
}
