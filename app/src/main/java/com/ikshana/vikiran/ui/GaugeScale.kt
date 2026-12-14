package com.ikshana.vikiran.ui

import com.ikshana.vikiran.domain.ExposureMath

/**
 * Maps a combined percent of the FCC limit onto a semicircle where each zone
 * gets an equal third of the arc. This is only how the needle is drawn.
 * The zone word still comes from [ExposureMath.exposureZone].
 *
 * 0 is the left end of Normal. 1 is the right end of High.
 */
fun gaugeFraction(percent: Double): Float {
    val normalEnd = ExposureMath.ZONE_NORMAL_UNDER_PERCENT
    val moderateEnd = ExposureMath.ZONE_MODERATE_UNTIL_PERCENT
    val highSpan = 100.0 - moderateEnd
    val third = 1.0 / 3.0
    val p = if (percent.isNaN()) 0.0 else percent.coerceAtLeast(0.0)
    val along = when {
        p < normalEnd -> (p / normalEnd) * third
        p <= moderateEnd -> third + ((p - normalEnd) / (moderateEnd - normalEnd)) * third
        else -> (2.0 * third) + ((p - moderateEnd) / highSpan).coerceIn(0.0, 1.0) * third
    }
    return along.toFloat().coerceIn(0f, 1f)
}
