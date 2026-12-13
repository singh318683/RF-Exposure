package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.ikshana.vikiran.ui.ReadingPhase
import com.ikshana.vikiran.ui.resultMessageRes
import com.ikshana.vikiran.ui.components.IdleRadar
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
    onStandard: (com.ikshana.vikiran.domain.ExposureStandard) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (phase) {
            ReadingPhase.IDLE -> IdleHome(onGetReading = onGetReading, standard = state.standard)
            ReadingPhase.CHECKING -> {
                RadarScan(state)
                Text(
                    text = stringResource(R.string.checking),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Disclaimer(state.standard)
            }
            ReadingPhase.READY -> {
                ResultReveal(
                    state = state,
                    message = stringResource(resultMessageRes(state)),
                    onDetails = onDetails,
                    onAgain = onGetReading,
                    onStandard = onStandard,
                )
                LimitsCard(percent = state.combinedPercent, standard = state.standard)
                Disclaimer(state.standard)
            }
        }
    }
}

@Composable
fun IdleHome(
    onGetReading: () -> Unit,
    standard: com.ikshana.vikiran.domain.ExposureStandard,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val viewport = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(viewport)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.weight(0.45f))
                    IdleRadar(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp, max = 250.dp),
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.tap_to_check),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    PulsingReadingButton(onClick = onGetReading)
                    Spacer(Modifier.weight(0.7f))
                }
                Disclaimer(standard)
            }
        }
    }
}

@Composable
private fun Disclaimer(standard: com.ikshana.vikiran.domain.ExposureStandard) {
    val india = standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT
    Text(
        text = stringResource(if (india) R.string.honesty_india else R.string.honesty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
