package com.ikshana.vikiran.ui.components

import androidx.compose.ui.graphics.Color
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.ui.theme.HighColor
import com.ikshana.vikiran.ui.theme.ModerateColor
import com.ikshana.vikiran.ui.theme.NormalColor

fun zoneColor(zone: ExposureZone): Color = when (zone) {
    ExposureZone.NORMAL -> NormalColor
    ExposureZone.MODERATE -> ModerateColor
    ExposureZone.HIGH -> HighColor
}
