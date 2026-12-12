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
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.ui.LimitRow
import com.ikshana.vikiran.ui.highlightedLimitRows

@Composable
fun LimitsCard(percent: Double) {
    var open by rememberSaveable { mutableStateOf(true) }
    val highlighted = highlightedLimitRows(percent)
    val under = ExposureMath.ZONE_NORMAL_UNDER_PERCENT.toInt()
    val through = ExposureMath.ZONE_MODERATE_UNTIL_PERCENT.toInt()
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
                    text = "What do the limits mean?",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (open) "Collapse" else "Expand",
                )
            }
            if (open) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "The FCC limit is the most radio-wave energy the US safety regulator allows for the public. The only proven effect of radio waves on the body is slight warming of tissue, like a tiny bit of heat. The FCC limit is set about 50 times below the level where that warming starts.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    MeaningRow(
                        title = "Normal (under $under% of the limit)",
                        body = "Nothing to do.",
                        highlighted = LimitRow.NORMAL in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.NORMAL,
                    )
                    MeaningRow(
                        title = "Moderate ($under–$through%)",
                        body = "Still safe. Usually from a weak signal making your phone work harder, or being close to a router. Tip: use speaker or earphones for long calls.",
                        highlighted = LimitRow.MODERATE in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.MODERATE,
                    )
                    MeaningRow(
                        title = "High (over $through%)",
                        body = "Still under the limit, but closer than usual. Tips: use speaker or earphones, keep the phone away from your body, and move to a better signal.",
                        highlighted = LimitRow.HIGH in highlighted,
                        zone = com.ikshana.vikiran.domain.ExposureZone.HIGH,
                    )
                    MeaningRow(
                        title = "Over 100%",
                        body = "Above the FCC limit. Because of the large safety margin this is not an immediate danger, but it's best to reduce exposure: move away from the source, use speaker, and keep the phone off your body.",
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
