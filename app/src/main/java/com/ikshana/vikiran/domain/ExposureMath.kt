package com.ikshana.vikiran.domain

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Exposure estimates used by Vikiran.
 *
 * Outside sources follow the isotropic-antenna approach used by ElectroSmart
 * (Inria, Arnaud Legout, BSD-3-Clause, https://github.com/arnaudlegout/electrosmart)
 * and described in Boussad et al., "Longitudinal study of exposure to radio
 * frequencies at population scale" (the Liao 1977 conversion with antenna gain
 * G = 1). Received power is turned into incident power density by dividing by
 * the effective aperture of an isotropic antenna:
 *
 *     P_watts = 10^((dBm - 30) / 10)
 *     λ       = c / f
 *     A_e     = λ² / (4π)          // G = 1
 *     S       = P_watts / A_e      // W/m²
 *     E       = sqrt(S × 120π)     // V/m
 *
 * This is a far-field estimate. It is not a calibrated measurement.
 *
 * The phone's own emission is not a received-power measurement. Android does
 * not report transmit power, so the app scales the phone's declared SAR:
 *
 *     backoff_dB = 0 at serving signal <= -110 dBm (near full power)
 *     backoff_dB = 20 at serving signal >= -70 dBm (about 1% of full power)
 *     linear in dB between those anchors
 *     fraction   = 10^(-backoff_dB / 10)
 *
 *     duty = 1.0 in a cellular call, 0.4 on mobile data, 0.02 on Wi-Fi or idle
 *     SAR_est = SAR_declared × fraction × duty
 *
 * Head SAR is used when the phone is at the ear. Body SAR is used otherwise.
 * SAR_est is compared with the FCC general-population limit of 1.6 W/kg,
 * averaged over 1 g (47 CFR 2.1093).
 *
 * Outside sources are compared with the FCC general-population maximum
 * permissible exposure for power density, 47 CFR 1.1310(e) Table 1(B).
 * The headline index adds the two percents of those FCC limits. They are
 * not the same physical quantity. The sum is an awareness index, then
 * placed in a zone: Normal under 10%, Moderate from 10% through 50%,
 * High over 50%.
 */
object ExposureMath {
    const val SPEED_OF_LIGHT_M_S = 299_792_458.0

    /** Free-space impedance, 120π ohms. Keeps S and E consistent with A_e. */
    val FREE_SPACE_IMPEDANCE_OHM: Double = 120.0 * PI

    /**
     * FCC general-population SAR limit, 47 CFR 2.1093: 1.6 W/kg averaged over 1 g,
     * for both the head and the body.
     */
    const val FCC_SAR_LIMIT_W_KG = 1.6

    /**
     * Combined percent of the FCC limits. Normal is strictly under this value.
     * 10% is already Moderate.
     */
    const val ZONE_NORMAL_UNDER_PERCENT = 10.0

    /**
     * Top of the Moderate zone, inclusive. Anything above this is High.
     */
    const val ZONE_MODERATE_UNTIL_PERCENT = 50.0

    /** Serving signal at or below this level is treated as full uplink power. */
    const val FULL_POWER_SIGNAL_DBM = -110.0

    /** Serving signal at or above this level is treated as the low-power anchor. */
    const val LOW_POWER_SIGNAL_DBM = -70.0

    /**
     * Uplink backoff, in dB, between the two anchors. 20 dB is a factor of 100,
     * so the strong-signal anchor is 1% of the SAR test power.
     */
    const val MAX_POWER_BACKOFF_DB = 20.0

    const val CALL_DUTY = 1.0
    const val CELLULAR_DATA_DUTY = 0.4
    const val WIFI_DUTY = 0.02
    const val IDLE_DUTY = 0.02

    /** Used when the serving cell is not visible and the phone is not in a call. */
    const val UNKNOWN_SIGNAL_FRACTION = 0.1

    /** A call with no readable serving signal is treated as full power. */
    const val UNKNOWN_CALL_FRACTION = 1.0

    const val GAUGE_MODERATE_PERCENT = 5.0
    const val GAUGE_HIGH_PERCENT = 25.0

    fun dbmToWatts(dbm: Double): Double = 10.0.pow((dbm - 30.0) / 10.0)

    fun isPlausibleDbm(dbm: Double): Boolean = dbm < 0.0 && dbm >= -140.0

    fun wavelengthMeters(frequencyHz: Double): Double {
        require(frequencyHz > 0.0) { "Frequency must be positive." }
        return SPEED_OF_LIGHT_M_S / frequencyHz
    }

    /** Isotropic effective aperture A_e = λ² / (4π), gain G = 1. */
    fun isotropicEffectiveApertureM2(frequencyHz: Double): Double {
        val lambda = wavelengthMeters(frequencyHz)
        return (lambda * lambda) / (4.0 * PI)
    }

    /**
     * Estimated incident power density from received power.
     * S = P_rx / A_e. Far-field, isotropic receiving antenna.
     */
    fun powerDensityWattsPerM2(receivedDbm: Double, frequencyHz: Double): Double {
        val watts = dbmToWatts(receivedDbm)
        return watts / isotropicEffectiveApertureM2(frequencyHz)
    }

    fun electricFieldVoltsPerMeter(powerDensityWm2: Double): Double {
        require(powerDensityWm2 >= 0.0) { "Power density cannot be negative." }
        return sqrt(powerDensityWm2 * FREE_SPACE_IMPEDANCE_OHM)
    }

    /**
     * 47 CFR 1.1310(e) Table 1, limits for general population / uncontrolled
     * exposure. Power density in mW/cm², as published. f is MHz.
     *
     * The two lowest rows are plane-wave equivalent power density. The table's
     * averaging time is 30 minutes. A live glance is not that average.
     * 1 mW/cm² = 10 W/m².
     */
    fun fccGeneralPopulationPowerDensityMwPerCm2(frequencyHz: Double): Double? {
        val mhz = frequencyHz / 1_000_000.0
        return when {
            mhz < 0.3 -> null
            mhz <= 1.34 -> 100.0
            mhz <= 30.0 -> 180.0 / (mhz * mhz)
            mhz <= 300.0 -> 0.2
            mhz <= 1_500.0 -> mhz / 1_500.0
            mhz <= 100_000.0 -> 1.0
            else -> null
        }
    }

    /** Same FCC limit, converted to W/m². */
    fun fccGeneralPopulationPowerDensityWm2(frequencyHz: Double): Double? =
        fccGeneralPopulationPowerDensityMwPerCm2(frequencyHz)?.times(10.0)

    /**
     * India DoT general-public power-density limits for towers and other
     * outside sources. From 1 September 2012 these are one-tenth of the
     * ICNIRP 1998 general-public reference levels.
     *
     * Published table (TEC/TP/EMF/001/03.DEC.2012, repeated in TEC 13019:2021,
     * and confirmed by DoT OM 17-63/2011-CS-III of 27 Feb 2014):
     *   400–2000 MHz: f/2000 W/m², f in MHz
     *   2–300 GHz:    1 W/m²
     * PIB, Ministry of Communications, 31 Aug 2012:
     * https://www.pib.gov.in/newsite/PrintRelease.aspx?relid=87152
     *
     * The printed DoT table starts at 400 MHz. ICNIRP 1998 sets 2 W/m² from
     * 10–400 MHz, so the same one-tenth rule is 0.2 W/m² there.
     *
     * 1 W/m² = 0.1 mW/cm², so the values in mW/cm² are:
     *   10–400 MHz:      0.02
     *   400–2000 MHz:    f/20000
     *   2000–300000 MHz: 0.1
     * 900 MHz is 0.45 W/m² (0.045 mW/cm²). 1800 MHz is 0.9 W/m² (0.09 mW/cm²).
     * At 2000 MHz, f/2000 is already 1 W/m², so the two rows meet.
     */
    fun indiaDotGeneralPopulationPowerDensityMwPerCm2(frequencyHz: Double): Double? {
        val mhz = frequencyHz / 1_000_000.0
        return when {
            mhz < 10.0 -> null
            mhz <= 400.0 -> 0.02
            mhz <= 2_000.0 -> mhz / 20_000.0
            mhz <= 300_000.0 -> 0.1
            else -> null
        }
    }

    fun indiaDotGeneralPopulationPowerDensityWm2(frequencyHz: Double): Double? =
        indiaDotGeneralPopulationPowerDensityMwPerCm2(frequencyHz)?.times(10.0)

    fun powerDensityLimitWm2(frequencyHz: Double, standard: ExposureStandard): Double? = when (standard) {
        ExposureStandard.FCC -> fccGeneralPopulationPowerDensityWm2(frequencyHz)
        ExposureStandard.INDIA_DOT -> indiaDotGeneralPopulationPowerDensityWm2(frequencyHz)
    }

    fun powerDensityLimitMwPerCm2(frequencyHz: Double, standard: ExposureStandard): Double? = when (standard) {
        ExposureStandard.FCC -> fccGeneralPopulationPowerDensityMwPerCm2(frequencyHz)
        ExposureStandard.INDIA_DOT -> indiaDotGeneralPopulationPowerDensityMwPerCm2(frequencyHz)
    }

    fun densityPercentOfLimit(
        densityWm2: Double,
        frequencyHz: Double,
        standard: ExposureStandard = ExposureStandard.FCC,
    ): Double {
        val limit = powerDensityLimitWm2(frequencyHz, standard) ?: return Double.NaN
        return densityWm2 / limit * 100.0
    }

    /**
     * Electric-field column of the same FCC table, V/m.
     * The column is blank from 300 MHz up; power density is the limit there.
     */
    fun fccGeneralPopulationEFieldLimitVm(frequencyHz: Double): Double? {
        val mhz = frequencyHz / 1_000_000.0
        return when {
            mhz < 0.3 -> null
            mhz <= 1.34 -> 614.0
            mhz <= 30.0 -> 824.0 / mhz
            mhz <= 300.0 -> 27.5
            else -> null
        }
    }

    /**
     * One source as a percent of the FCC general-population power-density limit.
     */
    fun referenceLevelPercent(receivedDbm: Double, frequencyHz: Double): Double {
        val limit = fccGeneralPopulationPowerDensityWm2(frequencyHz)
            ?: return Double.NaN
        val density = powerDensityWattsPerM2(receivedDbm, frequencyHz)
        return (density / limit) * 100.0
    }

    /**
     * Sum of per-source percents of the FCC limit. Sources with no applicable
     * power-density limit are skipped.
     */
    fun outsideReferencePercent(sources: List<Pair<Double, Double>>): Double {
        return sources.sumOf { (dbm, hz) ->
            val percent = referenceLevelPercent(dbm, hz)
            if (percent.isNaN()) 0.0 else percent
        }
    }

    /**
     * Fraction of the SAR-test (maximum) transmit power inferred from the
     * serving-cell downlink level. Strong downlink means the phone can turn
     * its transmitter down. This is a two-anchor stand-in for 3GPP uplink
     * power control, not a reading of the power amplifier.
     */
    fun transmitPowerFraction(servingSignalDbm: Double): Double {
        val span = LOW_POWER_SIGNAL_DBM - FULL_POWER_SIGNAL_DBM
        val backoff = ((servingSignalDbm - FULL_POWER_SIGNAL_DBM) / span) * MAX_POWER_BACKOFF_DB
        val clamped = backoff.coerceIn(0.0, MAX_POWER_BACKOFF_DB)
        return 10.0.pow(-clamped / 10.0)
    }

    fun dutyCycle(activity: RadioActivity): Double = when (activity) {
        RadioActivity.IN_CALL -> CALL_DUTY
        RadioActivity.CELLULAR_DATA -> CELLULAR_DATA_DUTY
        RadioActivity.WIFI -> WIFI_DUTY
        RadioActivity.IDLE -> IDLE_DUTY
    }

    fun assumedTransmitFraction(activity: RadioActivity): Double = when (activity) {
        RadioActivity.IN_CALL -> UNKNOWN_CALL_FRACTION
        else -> UNKNOWN_SIGNAL_FRACTION
    }

    fun estimatedSarWkg(
        headSarWkg: Double,
        bodySarWkg: Double,
        useHead: Boolean,
        servingSignalDbm: Double?,
        activity: RadioActivity,
    ): Double {
        val declared = if (useHead) headSarWkg else bodySarWkg
        val fraction = servingSignalDbm?.let(::transmitPowerFraction)
            ?: assumedTransmitFraction(activity)
        return declared * fraction * dutyCycle(activity)
    }

    fun sarPercentOfFcc(estimatedSarWkg: Double): Double =
        estimatedSarWkg / FCC_SAR_LIMIT_W_KG * 100.0

    fun combinedPercent(outsidePercent: Double, ownPhonePercent: Double): Double =
        outsidePercent + ownPhonePercent

    /**
     * Normal: under [ZONE_NORMAL_UNDER_PERCENT].
     * Moderate: from that value through [ZONE_MODERATE_UNTIL_PERCENT], inclusive.
     * High: above that.
     */
    fun exposureZone(combinedPercent: Double): ExposureZone = when {
        combinedPercent < ZONE_NORMAL_UNDER_PERCENT -> ExposureZone.NORMAL
        combinedPercent <= ZONE_MODERATE_UNTIL_PERCENT -> ExposureZone.MODERATE
        else -> ExposureZone.HIGH
    }

    /** One sentence for the main screen. No units. */
    fun plainResult(combinedPercent: Double): String {
        if (combinedPercent > 100.0) return "This calculated reading is over the FCC safety limit."
        return when (exposureZone(combinedPercent)) {
            ExposureZone.NORMAL -> "You're well within FCC safety limits."
            ExposureZone.MODERATE -> "Higher than a typical day, and still within FCC safety limits."
            ExposureZone.HIGH -> "This calculated reading is a large share of the FCC safety limit."
        }
    }

    /**
     * LTE received channel power from RSRP when the channel bandwidth is known.
     * RSRP is the power of one resource element. Twelve subcarriers per resource
     * block, so the useful-signal estimate is:
     *
     *     channel_dBm = RSRP + 10 log10(12 × N_RB)
     *
     * This ignores noise and interference that a true RSSI would include, and
     * it is only applied when Android did not provide RSSI.
     */
    fun lteChannelPowerDbm(rsrpDbm: Double, resourceBlocks: Int): Double {
        require(resourceBlocks > 0)
        return rsrpDbm + 10.0 * log10(12.0 * resourceBlocks)
    }

    fun lteResourceBlocks(bandwidthKhz: Int): Int? = when (bandwidthKhz) {
        1_400 -> 6
        3_000 -> 15
        5_000 -> 25
        10_000 -> 50
        15_000 -> 75
        20_000 -> 100
        else -> null
    }
}

enum class RadioActivity {
    IN_CALL,
    CELLULAR_DATA,
    WIFI,
    IDLE,
}

enum class ExposureZone {
    NORMAL,
    MODERATE,
    HIGH,
}

/**
 * How the phone is being used, turned into the SAR term of the formula.
 * Kept separate from Android so the rules can be unit tested.
 */
object ActivityRules {
    fun decide(
        inCall: Boolean,
        canReadCells: Boolean,
        hasServingCell: Boolean,
        onCellularNetwork: Boolean,
        onWifiNetwork: Boolean,
    ): ActivityDecision {
        if (inCall && (hasServingCell || !canReadCells)) {
            return ActivityDecision(
                activity = RadioActivity.IN_CALL,
                useHeadSar = true,
                note = null,
            )
        }
        if (inCall && canReadCells && !hasServingCell) {
            return ActivityDecision(
                activity = RadioActivity.WIFI,
                useHeadSar = true,
                note = "A call is active, but no cell tower is visible. The phone's own radio is not turned up for this.",
            )
        }
        if (onCellularNetwork) {
            return ActivityDecision(RadioActivity.CELLULAR_DATA, useHeadSar = false, note = null)
        }
        if (onWifiNetwork) {
            return ActivityDecision(RadioActivity.WIFI, useHeadSar = false, note = null)
        }
        return ActivityDecision(RadioActivity.IDLE, useHeadSar = false, note = null)
    }
}

data class ActivityDecision(
    val activity: RadioActivity,
    val useHeadSar: Boolean,
    val note: String?,
)
