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
import androidx.compose.ui.res.stringResource
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.RfSource
import com.ikshana.vikiran.domain.SignalStrength
import com.ikshana.vikiran.ui.format.formatDbm
import com.ikshana.vikiran.ui.format.formatMilliwattsPerSquareCm
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.format.wattsPerSquareMeterToMilliwattsPerSquareCm

@Composable
fun SourceRow(
    source: RfSource,
    standard: com.ikshana.vikiran.domain.ExposureStandard,
    technical: Boolean,
    modifier: Modifier = Modifier,
) {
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
                    text = stringResource(strengthRes(SignalStrength.of(source.category, source.signalKind, source.signalDbm))),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = shareOfLimit(source.referencePercent),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!technical) return@Column
            Text(
                text = formatDbm(source.signalDbm),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = buildString {
                    append(source.technology)
                    append(" · ")
                    append(source.band)
                    if (source.registered) append(" · ${stringResource(R.string.serving)}")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val density = source.powerDensityWm2
            val percent = source.referencePercent
            val frequencyHz = source.frequencyHz
            val limit = frequencyHz?.let { ExposureMath.powerDensityLimitMwPerCm2(it, standard) }
            val authority = if (standard == ExposureStandard.INDIA_DOT) {
                stringResource(R.string.authority_india)
            } else {
                stringResource(R.string.authority_fcc)
            }
            Text(
                text = if (density != null && percent != null && limit != null) {
                    stringResource(
                        R.string.outside_comparison,
                        formatMilliwattsPerSquareCm(wattsPerSquareMeterToMilliwattsPerSquareCm(density)),
                        formatMilliwattsPerSquareCm(limit),
                        authority,
                        formatPlainPercent(percent),
                        source.band,
                    )
                } else {
                    stringResource(R.string.no_limit_for_frequency, source.band, authority)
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

private fun strengthRes(strength: SignalStrength): Int = when (strength) {
    SignalStrength.STRONG -> R.string.strength_strong
    SignalStrength.MEDIUM -> R.string.strength_medium
    SignalStrength.WEAK -> R.string.strength_weak
}

@Composable
private fun shareOfLimit(percent: Double?): String = when {
    percent == null -> stringResource(R.string.share_no_limit)
    percent < 0.01 -> stringResource(R.string.share_tiny)
    else -> stringResource(R.string.share_of_limit, formatPlainPercent(percent))
}
