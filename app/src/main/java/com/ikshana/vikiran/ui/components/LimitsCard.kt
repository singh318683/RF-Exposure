package com.ikshana.vikiran.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.ui.LimitRow
import com.ikshana.vikiran.ui.highlightedLimitRows

@Composable
fun LimitsCard(percent: Double?, standard: ExposureStandard) {
    var open by rememberSaveable { mutableStateOf(true) }
    val highlighted = percent?.let(::highlightedLimitRows).orEmpty()
    val under = ExposureMath.ZONE_NORMAL_UNDER_PERCENT.toInt()
    val through = ExposureMath.ZONE_MODERATE_UNTIL_PERCENT.toInt()
    val india = standard == ExposureStandard.INDIA_DOT
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.padding(bottom = if (open) 12.dp else 0.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { open = !open }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.limits_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.collapse else R.string.expand),
                )
            }
            if (open) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(if (india) R.string.limits_intro_india else R.string.limits_intro_fcc),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    MeaningRow(
                        title = stringResource(R.string.limit_normal_title, under),
                        body = stringResource(R.string.limit_normal_body),
                        highlighted = LimitRow.NORMAL in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.NORMAL,
                    )
                    MeaningRow(
                        title = stringResource(R.string.limit_moderate_title, under, through),
                        body = stringResource(R.string.limit_moderate_body),
                        highlighted = LimitRow.MODERATE in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.MODERATE,
                    )
                    MeaningRow(
                        title = stringResource(R.string.limit_high_title, through),
                        body = stringResource(R.string.limit_high_body),
                        highlighted = LimitRow.HIGH in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.HIGH,
                    )
                    MeaningRow(
                        title = stringResource(R.string.limit_over_title),
                        body = stringResource(if (india) R.string.limit_over_india else R.string.limit_over_fcc),
                        highlighted = LimitRow.OVER_LIMIT in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.HIGH,
                    )
                }
            }
        }
    }
}

@Composable
private fun MeaningRow(
    title: String,
    body: String,
    highlighted: Boolean,
    zone: com.ikshana.vikiran.domain.ExposureZone,
) {
    val tint = zoneColor(zone)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (highlighted) tint else MaterialTheme.colorScheme.onSurface,
        )
        Text(text = body, style = MaterialTheme.typography.bodyMedium)
    }
}
