package com.ikshana.vikiran.ui

import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.ExposureZone
import java.util.Locale

fun zoneNameRes(zone: ExposureZone): Int = when (zone) {
    ExposureZone.NORMAL -> R.string.zone_normal
    ExposureZone.MODERATE -> R.string.zone_moderate
    ExposureZone.HIGH -> R.string.zone_high
}

fun resultMessageRes(state: DashboardState): Int {
    val india = state.standard == ExposureStandard.INDIA_DOT
    if (state.combinedPercent > 100.0) {
        return if (india) R.string.result_over_india else R.string.result_over_fcc
    }
    return when (state.zone) {
        ExposureZone.NORMAL -> if (india) R.string.result_normal_india else R.string.result_normal_fcc
        ExposureZone.MODERATE -> if (india) R.string.result_moderate_india else R.string.result_moderate_fcc
        ExposureZone.HIGH -> if (india) R.string.result_high_india else R.string.result_high_fcc
    }
}

fun appLanguageIsHindi(): Boolean {
    val chosen = AppCompatDelegate.getApplicationLocales()
    val language = if (chosen.isEmpty) Locale.getDefault().language else chosen[0]?.language
    return language == "hi"
}

fun setAppLanguage(hindi: Boolean) {
    val tag = if (hindi) "hi" else "en"
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
}

@Composable
fun StandardToggle(
    selected: ExposureStandard,
    onSelect: (ExposureStandard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StandardChip(
            label = stringResource(R.string.standard_fcc),
            picked = selected == ExposureStandard.FCC,
            onClick = { onSelect(ExposureStandard.FCC) },
            modifier = Modifier.weight(1f),
        )
        StandardChip(
            label = stringResource(R.string.standard_india),
            picked = selected == ExposureStandard.INDIA_DOT,
            onClick = { onSelect(ExposureStandard.INDIA_DOT) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StandardChip(
    label: String,
    picked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(50),
        color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LanguageSwitch(modifier: Modifier = Modifier) {
    val hindi = appLanguageIsHindi()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        TextButton(onClick = { if (hindi) setAppLanguage(false) }) {
            Text(
                text = stringResource(R.string.language_english),
                color = if (!hindi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        TextButton(onClick = { if (!hindi) setAppLanguage(true) }) {
            Text(
                text = stringResource(R.string.language_hindi),
                color = if (hindi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

fun showToast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
