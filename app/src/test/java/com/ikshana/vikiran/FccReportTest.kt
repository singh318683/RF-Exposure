package com.ikshana.vikiran

import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.ui.FCC_REPORT_FOOTER
import com.ikshana.vikiran.ui.buildFccReport
import com.ikshana.vikiran.ui.phoneReportLine
import com.ikshana.vikiran.ui.sourceReportLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FccReportTest {
    @Test
    fun towerLine_usesMilliwattsAgainstTheFccLimitForThatBand() {
        val line = sourceReportLine(
            RfSource(
                id = "lte",
                name = "Cell tower",
                category = SourceCategory.CELLULAR,
                technology = "LTE",
                band = "LTE band 1900 MHz",
                frequencyHz = 1_900_000_000.0,
                frequencyAssumed = false,
                signalDbm = -50.0,
                signalKind = "RSSI",
                powerDensityWm2 = 0.2,
                electricFieldVm = null,
                referencePercent = 2.0,
                registered = true,
                detail = null,
            ),
        )
        assertEquals(
            "Mobile tower, LTE band 1900 MHz: 0.02 mW/cm² vs FCC limit 1.00 mW/cm²",
            line,
        )
    }

    @Test
    fun phoneLine_usesWattsPerKilogramAgainst16() {
        assertEquals("Your phone: 0.04 W/kg vs FCC limit 1.6 W/kg", phoneReportLine(0.04))
    }

    @Test
    fun report_includesTimeZonePercentSourcesAndFooter_withoutALocation() {
        val text = buildFccReport(
            dateTime = "2026-12-12 21:00",
            zone = ExposureZone.MODERATE,
            percent = 12.0,
            sourceLines = listOf(
                "Mobile tower, LTE band 1900 MHz: 0.02 mW/cm² vs FCC limit 1.00 mW/cm²",
                phoneReportLine(0.04),
            ),
            note = "12 Tower Road",
        )
        assertTrue(text.contains("Date and time: 2026-12-12 21:00"))
        assertTrue(text.contains("Zone: Moderate (12% of the FCC limit)"))
        assertTrue(text.contains("Mobile tower, LTE band 1900 MHz: 0.02 mW/cm² vs FCC limit 1.00 mW/cm²"))
        assertTrue(text.contains("Your phone: 0.04 W/kg vs FCC limit 1.6 W/kg"))
        assertTrue(text.contains("Place: 12 Tower Road"))
        assertTrue(text.contains(FCC_REPORT_FOOTER))
        assertFalse(text.contains("latitude", ignoreCase = true))
        assertFalse(text.contains("longitude", ignoreCase = true))
        assertFalse(text.contains("gps", ignoreCase = true))
    }

    @Test
    fun blankNote_isLeftOut() {
        val text = buildFccReport(
            dateTime = "2026-12-12 21:00",
            zone = ExposureZone.HIGH,
            percent = 140.0,
            sourceLines = emptyList(),
            note = "   ",
        )
        assertTrue(text.contains("Zone: High (140% of the FCC limit)"))
        assertTrue(text.contains("None listed."))
        assertFalse(text.contains("Place:"))
    }
}
