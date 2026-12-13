package com.ikshana.vikiran.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.BuildConfig
import com.ikshana.vikiran.R

private const val ELECTROSMART = "https://github.com/arnaudlegout/electrosmart"
private const val FCC_MPE = "https://www.ecfr.gov/current/title-47/section-1.1310"

@Composable
fun AboutScreen(standard: com.ikshana.vikiran.domain.ExposureStandard) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.full_title), style = MaterialTheme.typography.headlineSmall)
        val india = standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT
        Text(stringResource(R.string.company), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.version_line, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        Text(
            stringResource(if (india) R.string.honesty_india else R.string.honesty),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(stringResource(R.string.about_health), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = { open(context, com.ikshana.vikiran.ui.PRIVACY_POLICY_URL) }) {
            Text(stringResource(R.string.privacy_policy))
        }
        Text(stringResource(R.string.about_electrosmart), style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = { open(context, ELECTROSMART) }) {
            Text(stringResource(R.string.electrosmart_link))
        }
        Text(
            stringResource(if (india) R.string.about_limits_india else R.string.about_limits_fcc),
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(onClick = { open(context, if (india) com.ikshana.vikiran.ui.DOT_NORMS_URL else FCC_MPE) }) {
            Text(stringResource(if (india) R.string.dot_norms_link else R.string.fcc_limits_link))
        }
        Text(stringResource(R.string.about_lookup), style = MaterialTheme.typography.bodyLarge)
    }
}

private fun open(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser. The surrounding text still names the source.
    }
}
