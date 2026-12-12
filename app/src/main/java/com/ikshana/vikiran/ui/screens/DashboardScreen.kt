package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.ui.ReadingPhase
import com.ikshana.vikiran.ui.components.PulsingReadingButton
import com.ikshana.vikiran.ui.components.RadarScan
import com.ikshana.vikiran.ui.components.ResultReveal
import com.ikshana.vikiran.ui.components.zoneColor

@Composable
fun DashboardScreen(
    state: DashboardState,
    phase: ReadingPhase,
    onGetReading: () -> Unit,
    onDetails: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (phase) {
            ReadingPhase.IDLE -> {
                WhatIsThisCard()
                Disclaimer()
                PulsingReadingButton(onClick = onGetReading)
            }
            ReadingPhase.CHECKING -> {
                RadarScan(state)
                Text(
                    text = stringResource(R.string.checking),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Disclaimer()
                WhatIsThisCard()
            }
            ReadingPhase.READY -> {
                ResultReveal(
                    state = state,
                    message = ExposureMath.plainResult(state.combinedPercent),
                    onDetails = onDetails,
                    onAgain = onGetReading,
                )
                Disclaimer()
                WhatIsThisCard()
            }
        }
    }
}

@Composable
private fun WhatIsThisCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.what_is_this),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.what_is_this_body),
                style = MaterialTheme.typography.bodyLarge,
            )
            ZoneLine(ExposureZone.NORMAL, R.string.zone_normal_line)
            ZoneLine(ExposureZone.MODERATE, R.string.zone_moderate_line)
            ZoneLine(ExposureZone.HIGH, R.string.zone_high_line)
        }
    }
}

@Composable
private fun ZoneLine(zone: ExposureZone, text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyLarge,
        color = zoneColor(zone),
    )
}

@Composable
private fun Disclaimer() {
    Text(
        text = stringResource(R.string.honesty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
