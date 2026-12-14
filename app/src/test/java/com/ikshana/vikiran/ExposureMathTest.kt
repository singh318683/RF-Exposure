package com.ikshana.vikiran

import com.ikshana.vikiran.domain.ActivityRules
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.domain.RadioActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExposureMathTest {
    @Test
    fun dbmToWatts_knownAnchors() {
        assertEquals(1.0, ExposureMath.dbmToWatts(30.0), 1e-12)
        assertEquals(0.001, ExposureMath.dbmToWatts(0.0), 1e-15)
        assertEquals(1e-6, ExposureMath.dbmToWatts(-30.0), 1e-18)
        assertEquals(1e-7, ExposureMath.dbmToWatts(-40.0), 1e-19)
    }

    @Test
    fun plausibleDbm_rejectsNonSignals() {
        assertTrue(ExposureMath.isPlausibleDbm(-50.0))
        assertTrue(ExposureMath.isPlausibleDbm(-140.0))
        assertTrue(ExposureMath.isPlausibleDbm(-0.1))
        assertFalse(ExposureMath.isPlausibleDbm(0.0))
        assertFalse(ExposureMath.isPlausibleDbm(-141.0))
        assertFalse(ExposureMath.isPlausibleDbm(Integer.MAX_VALUE.toDouble()))
    }

    @Test
    fun powerDensity_matchesIsotropicAperture() {
        val density = ExposureMath.powerDensityWattsPerM2(-40.0, 2.4e9)
        assertEquals(8.053616429831392e-5, density, 1e-18)
        val field = ExposureMath.electricFieldVoltsPerMeter(density)
        assertEquals(0.17424528301490985, field, 1e-12)
        val roundTrip = field * field / ExposureMath.FREE_SPACE_IMPEDANCE_OHM
        assertEquals(density, roundTrip, 1e-18)
    }

    @Test
    fun fccPowerDensityLimits_follow47Cfr11310() {
        assertNull(ExposureMath.fccGeneralPopulationPowerDensityWm2(0.1e6))
        assertEquals(1000.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(1e6)!!, 1e-9)
        assertEquals(18.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(10e6)!!, 1e-9)
        assertEquals(2.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(100e6)!!, 1e-12)
        assertEquals(2.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(300e6)!!, 1e-12)
        assertEquals(6.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(900e6)!!, 1e-12)
        assertEquals(10.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(1500e6)!!, 1e-12)
        assertEquals(10.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(1800e6)!!, 0.0)
        assertEquals(10.0, ExposureMath.fccGeneralPopulationPowerDensityWm2(2450e6)!!, 0.0)
        assertEquals(0.2, ExposureMath.fccGeneralPopulationPowerDensityMwPerCm2(100e6)!!, 0.0)
        assertEquals(0.6, ExposureMath.fccGeneralPopulationPowerDensityMwPerCm2(900e6)!!, 1e-12)
        assertNull(ExposureMath.fccGeneralPopulationPowerDensityWm2(200e9))
    }

    @Test
    fun fccEFieldLimits_followTheTableWhereTheColumnExists() {
        assertEquals(614.0, ExposureMath.fccGeneralPopulationEFieldLimitVm(1e6)!!, 0.0)
        assertEquals(82.4, ExposureMath.fccGeneralPopulationEFieldLimitVm(10e6)!!, 1e-12)
        assertEquals(27.5, ExposureMath.fccGeneralPopulationEFieldLimitVm(100e6)!!, 0.0)
        assertNull(ExposureMath.fccGeneralPopulationEFieldLimitVm(900e6))
        assertNull(ExposureMath.fccGeneralPopulationEFieldLimitVm(2450e6))
    }

    @Test
    fun referenceLevelPercent_is100WhenDensityEqualsTheFccLimit() {
        // At 900 MHz the FCC limit is 6 W/m². Received power that produces that
        // density through the isotropic aperture is 17.24097773338753 dBm.
        val percent = ExposureMath.referenceLevelPercent(17.24097773338753, 900e6)
        assertEquals(100.0, percent, 1e-6)
    }

    @Test
    fun outsidePercents_sumAcrossSources() {
        val one = ExposureMath.referenceLevelPercent(-40.0, 2.4e9)
        val two = ExposureMath.referenceLevelPercent(-50.0, 900e6)
        val sum = ExposureMath.outsideReferencePercent(
            listOf(-40.0 to 2.4e9, -50.0 to 900e6, -40.0 to 1e5),
        )
        assertFalse(one.isNaN())
        assertEquals(one + two, sum, 1e-9)
    }

    @Test
    fun transmitPowerFraction_anchorsAndMidpoint() {
        assertEquals(1.0, ExposureMath.transmitPowerFraction(-110.0), 1e-12)
        assertEquals(1.0, ExposureMath.transmitPowerFraction(-120.0), 1e-12)
        assertEquals(0.01, ExposureMath.transmitPowerFraction(-70.0), 1e-12)
        assertEquals(0.01, ExposureMath.transmitPowerFraction(-40.0), 1e-12)
        assertEquals(0.1, ExposureMath.transmitPowerFraction(-90.0), 1e-12)
        assertTrue(
            ExposureMath.transmitPowerFraction(-100.0) > ExposureMath.transmitPowerFraction(-80.0),
        )
    }

    @Test
    fun sarScaling_callDataAndWifi() {
        val call = ExposureMath.estimatedSarWkg(
            headSarWkg = 1.2,
            bodySarWkg = 0.8,
            useHead = true,
            servingSignalDbm = -110.0,
            activity = RadioActivity.IN_CALL,
        )
        assertEquals(1.2, call, 1e-12)
        assertEquals(75.0, ExposureMath.sarPercentOfFcc(call), 1e-12)

        val data = ExposureMath.estimatedSarWkg(
            headSarWkg = 1.2,
            bodySarWkg = 1.2,
            useHead = false,
            servingSignalDbm = -90.0,
            activity = RadioActivity.CELLULAR_DATA,
        )
        assertEquals(0.048, data, 1e-12)
        assertEquals(3.0, ExposureMath.sarPercentOfFcc(data), 1e-12)

        val wifi = ExposureMath.estimatedSarWkg(
            headSarWkg = 1.0,
            bodySarWkg = 1.0,
            useHead = false,
            servingSignalDbm = -70.0,
            activity = RadioActivity.WIFI,
        )
        assertEquals(0.0002, wifi, 1e-15)
        assertEquals(0.0125, ExposureMath.sarPercentOfFcc(wifi), 1e-12)
    }

    @Test
    fun missingServingSignal_isConservativeDuringACall() {
        val call = ExposureMath.estimatedSarWkg(1.0, 1.0, true, null, RadioActivity.IN_CALL)
        val idle = ExposureMath.estimatedSarWkg(1.0, 1.0, false, null, RadioActivity.IDLE)
        assertEquals(1.0, call, 1e-12)
        assertEquals(0.002, idle, 1e-12)
    }

    @Test
    fun combinedPercent_addsTheTwoIndexes() {
        assertEquals(12.5, ExposureMath.combinedPercent(2.5, 10.0), 0.0)
    }

    @Test
    fun zone_thresholds_andPlainSentences() {
        assertEquals(ExposureZone.NORMAL, ExposureMath.exposureZone(9.99))
        assertEquals(ExposureZone.MODERATE, ExposureMath.exposureZone(10.0))
        assertEquals(ExposureZone.MODERATE, ExposureMath.exposureZone(50.0))
        assertEquals(ExposureZone.HIGH, ExposureMath.exposureZone(50.01))
        assertEquals(
            "You're well within FCC safety limits.",
            ExposureMath.plainResult(9.99),
        )
        assertEquals(
            "Higher than a typical day, and still within FCC safety limits.",
            ExposureMath.plainResult(10.0),
        )
        assertEquals(
            "This calculated reading is a large share of the FCC safety limit.",
            ExposureMath.plainResult(50.01),
        )
        assertEquals(
            "This calculated reading is over the FCC safety limit.",
            ExposureMath.plainResult(100.01),
        )
    }

    @Test
    fun lteChannelPower_addsSubcarrierCount() {
        assertEquals(100, ExposureMath.lteResourceBlocks(20_000))
        assertEquals(50, ExposureMath.lteResourceBlocks(10_000))
        assertNull(ExposureMath.lteResourceBlocks(12_000))
        val adjusted = ExposureMath.lteChannelPowerDbm(-80.0, 100)
        assertEquals(-49.20818753952375, adjusted, 1e-9)
        assertTrue(abs(adjusted - (-80.0 + 30.791812460476248)) < 1e-9)
    }

    @Test
    fun activityRules_callWifiAndData() {
        val call = ActivityRules.decide(
            inCall = true,
            canReadCells = true,
            hasServingCell = true,
            onCellularNetwork = true,
            onWifiNetwork = false,
        )
        assertEquals(RadioActivity.IN_CALL, call.activity)
        assertTrue(call.useHeadSar)
        assertNull(call.note)

        val unknownCells = ActivityRules.decide(true, false, false, false, true)
        assertEquals(RadioActivity.IN_CALL, unknownCells.activity)

        val wifiCall = ActivityRules.decide(true, true, false, false, true)
        assertEquals(RadioActivity.WIFI, wifiCall.activity)
        assertTrue(wifiCall.useHeadSar)
        assertTrue(wifiCall.note!!.contains("no cell tower"))

        val data = ActivityRules.decide(false, true, true, true, true)
        assertEquals(RadioActivity.CELLULAR_DATA, data.activity)
        assertFalse(data.useHeadSar)

        val wifi = ActivityRules.decide(false, true, false, false, true)
        assertEquals(RadioActivity.WIFI, wifi.activity)
        assertFalse(wifi.useHeadSar)

        val idle = ActivityRules.decide(false, true, false, false, false)
        assertEquals(RadioActivity.IDLE, idle.activity)
    }

    @Test
    fun eFieldLimit_isNearThePowerDensityWhereBothColumnsExist() {
        val e = ExposureMath.fccGeneralPopulationEFieldLimitVm(100e6)!!
        val s = ExposureMath.fccGeneralPopulationPowerDensityWm2(100e6)!!
        val fromField = e * e / ExposureMath.FREE_SPACE_IMPEDANCE_OHM
        assertEquals(27.5, e, 0.0)
        assertEquals(2.0, s, 0.0)
        assertEquals(s, fromField, 0.02)
    }
}
