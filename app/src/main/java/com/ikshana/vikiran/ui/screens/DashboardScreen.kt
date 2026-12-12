package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import com.ikshana.vikiran.ui.ReadingPhase
import com.ikshana.vikiran.ui.components.LimitsCard
import com.ikshana.vikiran.ui.components.PulsingReadingButton
import com.ikshana.vikiran.ui.components.RadarScan
import com.ikshana.vikiran.ui.components.ResultReveal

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
                PulsingReadingButton(onClick = onGetReading)
                Disclaimer()
            }
            ReadingPhase.CHECKING -> {
                RadarScan(state)
                Text(
                    text = stringResource(R.string.checking),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Disclaimer()
            }
            ReadingPhase.READY -> {
                ResultReveal(
                    state = state,
                    message = ExposureMath.plainResult(state.combinedPercent),
                    onDetails = onDetails,
                    onAgain = onGetReading,
                )
                LimitsCard(percent = state.combinedPercent)
                Disclaimer()
            }
        }
    }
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
