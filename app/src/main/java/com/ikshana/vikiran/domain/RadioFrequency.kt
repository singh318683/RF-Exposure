package com.ikshana.vikiran.domain

/**
 * Channel-number to downlink-frequency conversions from 3GPP specs.
 * Used only to pick the frequency for the aperture estimate and the FCC limit row.
 * When a channel cannot be mapped, callers may use a labelled assumed frequency.
 */
object RadioFrequency {
    const val BLUETOOTH_HZ = 2_440_000_000.0
    const val ASSUMED_GSM_HZ = 900_000_000.0
    const val ASSUMED_WCDMA_HZ = 2_100_000_000.0
    const val ASSUMED_LTE_HZ = 1_800_000_000.0
    const val ASSUMED_NR_HZ = 3_500_000_000.0
    const val ASSUMED_TDSCDMA_HZ = 2_010_000_000.0

    data class Downlink(
        val frequencyHz: Double,
        val bandLabel: String,
    )

    private data class LteBand(
        val band: Int,
        val earfcnMin: Int,
        val earfcnMax: Int,
        val downlinkLowMhz: Double,
    )

    /**
     * Common LTE FDD/TDD bands. F = F_low + 0.1 × (EARFCN − N_offset),
     * 3GPP TS 36.101. Not every band is listed; unknown EARFCNs return null.
     */
    private val lteBands = listOf(
        LteBand(1, 0, 599, 2110.0),
        LteBand(2, 600, 1199, 1930.0),
        LteBand(3, 1200, 1949, 1805.0),
        LteBand(4, 1950, 2399, 2110.0),
        LteBand(5, 2400, 2649, 869.0),
        LteBand(7, 2750, 3449, 2620.0),
        LteBand(8, 3450, 3799, 925.0),
        LteBand(12, 5010, 5179, 729.0),
        LteBand(13, 5180, 5279, 746.0),
        LteBand(14, 5280, 5379, 758.0),
        LteBand(17, 5730, 5849, 734.0),
        LteBand(20, 6150, 6449, 791.0),
        LteBand(25, 8040, 8689, 1930.0),
        LteBand(26, 8690, 9039, 859.0),
        LteBand(28, 9210, 9659, 758.0),
        LteBand(30, 9770, 9869, 2350.0),
        LteBand(38, 37750, 38249, 2570.0),
        LteBand(40, 38650, 39649, 2300.0),
        LteBand(41, 39650, 41589, 2496.0),
        LteBand(42, 41590, 43589, 3400.0),
        LteBand(48, 55240, 56739, 3550.0),
        LteBand(66, 66436, 67335, 2110.0),
        LteBand(71, 68586, 68935, 617.0),
    )

    fun lteDownlink(earfcn: Int): Downlink? {
        val band = lteBands.firstOrNull { earfcn in it.earfcnMin..it.earfcnMax } ?: return null
        val mhz = band.downlinkLowMhz + 0.1 * (earfcn - band.earfcnMin)
        return Downlink(mhz * 1_000_000.0, "LTE band ${band.band}")
    }

    /**
     * NR-ARFCN global raster, 3GPP TS 38.104.
     * F_REF = F_off + ΔF × (N − N_off).
     */
    fun nrDownlink(nrarfcn: Int): Downlink? {
        if (nrarfcn < 0 || nrarfcn > 3_279_165) return null
        val mhz = when {
            nrarfcn <= 599_999 -> 0.005 * nrarfcn
            nrarfcn <= 2_016_666 -> 3_000.0 + 0.015 * (nrarfcn - 600_000)
            else -> 24_250.08 + 0.060 * (nrarfcn - 2_016_667)
        }
        if (mhz <= 0.0) return null
        return Downlink(mhz * 1_000_000.0, nrBandLabel(mhz))
    }

    /** WCDMA downlink. For the usual UARFCN ranges, F_MHz = UARFCN / 5. */
    fun wcdmaDownlink(uarfcn: Int): Downlink? {
        if (uarfcn <= 0) return null
        val mhz = uarfcn / 5.0
        if (mhz !in 700.0..2_700.0) return null
        return Downlink(mhz * 1_000_000.0, "UMTS ${mhz.toInt()} MHz")
    }

    /**
     * GSM downlink from ARFCN. ARFCN 512–810 is DCS 1800 in most of the world
     * and PCS 1900 in North America. The MCC selects that case when it is known.
     * The FCC limit is the same from 1500 MHz up, so 1800 versus 1900 MHz does not change the limit; the aperture
     * changes by about ten percent.
     */
    fun gsmDownlink(arfcn: Int, mcc: Int?): Downlink? {
        val mhz = when (arfcn) {
            in 0..124 -> 935.0 + 0.2 * arfcn
            in 128..251 -> 869.2 + 0.2 * (arfcn - 128)
            in 512..810 -> {
                val offset = 0.2 * (arfcn - 512)
                if (isNorthAmerica(mcc)) 1930.2 + offset else 1805.2 + offset
            }
            in 811..885 -> 1805.2 + 0.2 * (arfcn - 512)
            in 975..1023 -> 925.0 + 0.2 * (arfcn - 975)
            else -> return null
        }
        val name = when {
            mhz < 1_000 -> "GSM 900"
            mhz < 1_850 -> "GSM 1800"
            else -> "GSM 1900"
        }
        return Downlink(mhz * 1_000_000.0, name)
    }

    fun wifiBandLabel(frequencyMhz: Int): String = when (frequencyMhz) {
        in 2_400..2_500 -> "2.4 GHz"
        in 5_000..5_900 -> "5 GHz"
        in 5_925..7_125 -> "6 GHz"
        else -> "${frequencyMhz} MHz"
    }

    private fun nrBandLabel(mhz: Double): String = when {
        mhz < 1_000 -> "5G low band"
        mhz < 3_000 -> "5G mid band"
        mhz < 6_000 -> "5G n77/n78"
        else -> "5G mmWave"
    }

    private fun isNorthAmerica(mcc: Int?): Boolean {
        if (mcc == null) return false
        return mcc == 302 || mcc in 310..316
    }
}
