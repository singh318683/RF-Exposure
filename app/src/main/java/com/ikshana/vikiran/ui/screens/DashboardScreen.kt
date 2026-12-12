package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.ui.components.zoneColor
import com.ikshana.vikiran.ui.format.zoneLabel

@Composable
fun DashboardScreen(
    state: DashboardState,
    permissionsMissing: Boolean,
    onDetails: () -> Unit,
    onPermissions: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = zoneLabel(state.zone),
            style = MaterialTheme.typography.displayLarge,
            color = zoneColor(state.zone),
            textAlign = TextAlign.Center,
        )
        Text(
            text = ExposureMath.plainResult(state.combinedPercent),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.honesty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onDetails, modifier = Modifier.padding(top = 12.dp)) {
            Text("See details")
        }
        if (permissionsMissing) {
            TextButton(onClick = onPermissions) {
                Text("Add nearby Wi-Fi and cell towers")
            }
        }
    }
}
