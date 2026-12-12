package com.ikshana.vikiran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.ui.format.fccOutsideLimitMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatDbm
import com.ikshana.vikiran.ui.format.formatOutsideFccComparison

@Composable
fun SourceRow(source: RfSource, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatDbm(source.signalDbm),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = buildString {
                    append(source.technology)
                    append(" · ")
                    append(source.band)
                    if (source.registered) append(" · Serving")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val density = source.powerDensityWm2
            val percent = source.referencePercent
            val frequencyHz = source.frequencyHz
            val limit = frequencyHz?.let { fccOutsideLimitMilliwattsPerSquareCm(it) }
            Text(
                text = if (density != null && percent != null && limit != null) {
                    formatOutsideFccComparison(density, limit, percent, source.band)
                } else {
                    "${source.band}. No FCC limit for this frequency."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = source.signalKind,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            source.detail?.let { detail ->
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
