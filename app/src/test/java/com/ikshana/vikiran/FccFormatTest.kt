package com.ikshana.vikiran

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.ui.format.formatFccSafeLimitLine
import com.ikshana.vikiran.ui.format.formatMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatOutsideFccComparison
import com.ikshana.vikiran.ui.format.formatPhoneFccComparison
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.format.wattsPerSquareMeterToMilliwattsPerSquareCm
import org.junit.Assert.assertEquals
import org.junit.Test

class FccFormatTest {
    @Test
    fun headline_usesWholePercentsOfTheFccSafeLimit() {
        assertEquals("2% of the FCC safe limit", formatFccSafeLimitLine(2.0))
        assertEquals("2% of the FCC safe limit", formatFccSafeLimitLine(2.02))
        assertEquals("2.4% of the FCC safe limit", formatFccSafeLimitLine(2.4))
        assertEquals("0% of the FCC safe limit", formatFccSafeLimitLine(0.0))
        assertEquals("50% of the FCC safe limit", formatFccSafeLimitLine(50.0))
        assertEquals("100% of the FCC safe limit", formatFccSafeLimitLine(100.0))
        assertEquals("0.02% of the FCC safe limit", formatFccSafeLimitLine(0.02))
    }

    @Test
    fun plainPercent_keepsSmallValuesVisible() {
        assertEquals("0%", formatPlainPercent(0.0))
        assertEquals("2%", formatPlainPercent(2.0))
        assertEquals("12.6%", formatPlainPercent(12.56))
        assertEquals("0.20%", formatPlainPercent(0.2))
    }

    @Test
    fun powerDensity_convertsToFccMilliwattsPerSquareCentimeter() {
        assertEquals(1.0, wattsPerSquareMeterToMilliwattsPerSquareCm(10.0), 1e-12)
        assertEquals(0.2, wattsPerSquareMeterToMilliwattsPerSquareCm(2.0), 1e-12)
        assertEquals("1.00 mW/cm²", formatMilliwattsPerSquareCm(1.0))
        assertEquals("0.20 mW/cm²", formatMilliwattsPerSquareCm(0.2))
    }

    @Test
    fun phoneComparison_placesCalculatedSarNextToTheFccLimit() {
        assertEquals(1.6, ExposureMath.FCC_SAR_LIMIT_W_KG, 0.0)
        assertEquals(
            "0.04 W/kg of 1.6 W/kg FCC limit · 2%",
            formatPhoneFccComparison(sarWkg = 0.04, percentOfLimit = 2.0),
        )
    }

    @Test
    fun outsideComparison_placesMilliwattsNextToTheFrequencyLimit() {
        val limit = ExposureMath.fccGeneralPopulationPowerDensityMwPerCm2(2.45e9)!!
        assertEquals(1.0, limit, 0.0)
        assertEquals(
            "0.02 mW/cm² of 1.00 mW/cm² FCC limit · 2% · 2.4 GHz",
            formatOutsideFccComparison(
                powerDensityWattsPerSquareMeter = 0.2,
                limitMilliwattsPerSquareCm = limit,
                percentOfLimit = 2.0,
                band = "2.4 GHz",
            ),
        )
    }
}
