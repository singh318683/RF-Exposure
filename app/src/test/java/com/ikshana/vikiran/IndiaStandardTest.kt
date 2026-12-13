package com.ikshana.vikiran

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.ExposureStandardRules
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.domain.StandardChoice
import com.ikshana.vikiran.ui.buildFccReport
import com.ikshana.vikiran.ui.phoneReportLine
import com.ikshana.vikiran.ui.sourceReportLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndiaStandardTest {
    @Test
    fun indiaPowerDensity_matchesDotOneTenthOfIcnirp() {
        assertEquals(0.2, ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(100e6)!!, 1e-12)
        assertEquals(0.02, ExposureMath.indiaDotGeneralPopulationPowerDensityMwPerCm2(100e6)!!, 1e-12)
        assertEquals(0.45, ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(900e6)!!, 1e-12)
        assertEquals(0.045, ExposureMath.indiaDotGeneralPopulationPowerDensityMwPerCm2(900e6)!!, 1e-12)
        assertEquals(0.9, ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(1800e6)!!, 1e-12)
        assertEquals(0.09, ExposureMath.indiaDotGeneralPopulationPowerDensityMwPerCm2(1800e6)!!, 1e-12)
        assertEquals(1.0, ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(2000e6)!!, 1e-12)
        assertEquals(1.0, ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(2100e6)!!, 1e-12)
        assertEquals(0.1, ExposureMath.indiaDotGeneralPopulationPowerDensityMwPerCm2(2450e6)!!, 1e-12)
        assertNull(ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(1e6))
        assertNull(ExposureMath.indiaDotGeneralPopulationPowerDensityWm2(400e9))
    }

    @Test
    fun indiaPercent_is100AtThePublishedLimit_andStricterThanFcc() {
        val india = ExposureMath.densityPercentOfLimit(0.45, 900e6, ExposureStandard.INDIA_DOT)
        val fcc = ExposureMath.densityPercentOfLimit(0.45, 900e6, ExposureStandard.FCC)
        assertEquals(100.0, india, 1e-9)
        assertTrue(india > fcc * 5)
    }

    @Test
    fun country_usesNetworkThenSimThenLocale() {
        assertEquals(
            ExposureStandard.INDIA_DOT,
            ExposureStandardRules.fromCountryCodes("in", "us", "US"),
        )
        assertEquals(
            ExposureStandard.INDIA_DOT,
            ExposureStandardRules.fromCountryCodes("", "IN", "US"),
        )
        assertEquals(
            ExposureStandard.INDIA_DOT,
            ExposureStandardRules.fromCountryCodes(null, null, "in"),
        )
        assertEquals(
            ExposureStandard.FCC,
            ExposureStandardRules.fromCountryCodes("us", "in", "IN"),
        )
        assertEquals(
            ExposureStandard.FCC,
            ExposureStandardRules.fromCountryCodes(null, " ", null),
        )
    }

    @Test
    fun explicitChoice_overridesTheCountry() {
        assertEquals(
            ExposureStandard.FCC,
            ExposureStandardRules.resolve(StandardChoice.FCC, "in", "in", "in"),
        )
        assertEquals(
            ExposureStandard.INDIA_DOT,
            ExposureStandardRules.resolve(StandardChoice.INDIA_DOT, "us", "us", "US"),
        )
        assertEquals(
            ExposureStandard.INDIA_DOT,
            ExposureStandardRules.resolve(StandardChoice.AUTO, "in", null, "US"),
        )
    }

    @Test
    fun dotReport_namesTheIndiaLimit() {
        val line = sourceReportLine(tower(), ExposureStandard.INDIA_DOT)
        assertTrue(line.contains("vs India DoT limit"))
        assertTrue(line.contains("0.10 mW/cm²") || line.contains("0.09 mW/cm²"))
        val text = buildFccReport(
            dateTime = "2026-12-13 09:00",
            zone = ExposureZone.HIGH,
            percent = 80.0,
            sourceLines = listOf(line, phoneReportLine(0.8, ExposureStandard.INDIA_DOT)),
            note = "",
            standard = ExposureStandard.INDIA_DOT,
        )
        assertTrue(text.contains("Zone: High (80% of the India DoT limit)"))
        assertTrue(text.contains("Your phone: 0.80 W/kg vs India DoT limit 1.6 W/kg"))
        assertTrue(!text.contains("FCC limit"))
    }

    private fun tower() = RfSource(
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
    )
}
