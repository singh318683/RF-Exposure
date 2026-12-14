package com.ikshana.vikiran.ui

import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone

enum class LimitRow {
    NORMAL,
    MODERATE,
    HIGH,
    OVER_LIMIT,
}

/** Rows to emphasize. Over 100% stays in High and also marks the extra line. */
fun highlightedLimitRows(percent: Double): Set<LimitRow> {
    val rows = when (ExposureMath.exposureZone(percent)) {
        ExposureZone.NORMAL -> setOf(LimitRow.NORMAL)
        ExposureZone.MODERATE -> setOf(LimitRow.MODERATE)
        ExposureZone.HIGH -> setOf(LimitRow.HIGH)
    }
    return if (percent > 100.0) rows + LimitRow.OVER_LIMIT else rows
}
