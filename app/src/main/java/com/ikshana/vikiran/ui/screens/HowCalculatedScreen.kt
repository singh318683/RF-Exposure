package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.ExposureMath
import com.ikshana.vikiran.domain.ExposureStandard

@Composable
fun HowCalculatedScreen(standard: ExposureStandard) {
    val normal = ExposureMath.ZONE_NORMAL_UNDER_PERCENT.toInt()
    val moderate = ExposureMath.ZONE_MODERATE_UNTIL_PERCENT.toInt()
    val limit = ExposureMath.FCC_SAR_LIMIT_W_KG
    val india = standard == ExposureStandard.INDIA_DOT
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(
            title = stringResource(R.string.how_word_title),
            body = stringResource(R.string.how_word_body, normal, moderate),
        )
        Section(
            title = stringResource(R.string.how_added_title),
            body = stringResource(if (india) R.string.how_added_india else R.string.how_added_fcc),
        )
        Section(
            title = stringResource(R.string.how_signals_title),
            body = stringResource(R.string.how_signals_body),
        )
        Formula(
            """
            P (watts) = 10 ^ ((dBm − 30) / 10)
            λ = c / f
            A_e = λ² / (4π)
            S = P / A_e
            """.trimIndent(),
        )
        if (india) {
            Section(
                title = stringResource(R.string.how_outside_india_title),
                body = stringResource(R.string.how_outside_india_body),
            )
            Formula(
                """
                10–400 MHz         0.02 mW/cm²
                400–2,000 MHz      f / 20,000 mW/cm²
                2,000–300,000 MHz  0.1 mW/cm²

                outside % = sum of (S / S_limit × 100)
                """.trimIndent(),
            )
        } else {
            Section(
                title = stringResource(R.string.how_outside_fcc_title),
                body = stringResource(R.string.how_outside_fcc_body),
            )
            Formula(
                """
                0.3–1.34 MHz       100 mW/cm²
                1.34–30 MHz        180 / f² mW/cm²
                30–300 MHz         0.2 mW/cm²
                300–1,500 MHz      f / 1,500 mW/cm²
                1,500–100,000 MHz  1.0 mW/cm²

                outside % = sum of (S / S_limit × 100)
                """.trimIndent(),
            )
        }
        Section(
            title = stringResource(R.string.how_phone_title),
            body = stringResource(
                R.string.how_phone_body,
                ExposureMath.FULL_POWER_SIGNAL_DBM.toInt(),
                ExposureMath.LOW_POWER_SIGNAL_DBM.toInt(),
                ExposureMath.MAX_POWER_BACKOFF_DB.toInt(),
                ExposureMath.CELLULAR_DATA_DUTY.toString(),
                ExposureMath.WIFI_DUTY.toString(),
            ),
        )
        Formula(
            """
            fraction = 10 ^ (−backoff / 10)
            calculated phone value = published rating × fraction × duty
            phone % = calculated phone value / $limit × 100
            """.trimIndent(),
        )
        Section(
            title = stringResource(R.string.how_missing_title),
            body = stringResource(R.string.how_missing_body, limit.toString()),
        )
    }
}

@Composable
private fun Section(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Formula(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(12.dp),
    )
}
