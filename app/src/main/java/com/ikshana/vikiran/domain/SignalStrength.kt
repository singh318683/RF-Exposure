package com.ikshana.vikiran.domain

/**
 * A plain word for a received level. It describes how strong the signal is,
 * not whether it is safe. The share of the limit answers that.
 */
enum class SignalStrength {
    STRONG,
    MEDIUM,
    WEAK,
    ;

    companion object {
        /**
         * [signalKind] matters for cellular: RSRP is one resource element, so it
         * reads far lower than a whole-channel RSSI for the same signal.
         */
        fun of(category: SourceCategory, signalKind: String?, dbm: Double): SignalStrength {
            val (strong, medium) = when {
                category == SourceCategory.WIFI -> -60.0 to -75.0
                category == SourceCategory.BLUETOOTH -> -60.0 to -80.0
                signalKind == "RSRP" || signalKind == "SS-RSRP" -> -90.0 to -105.0
                else -> -70.0 to -90.0
            }
            return when {
                dbm >= strong -> STRONG
                dbm >= medium -> MEDIUM
                else -> WEAK
            }
        }
    }
}
