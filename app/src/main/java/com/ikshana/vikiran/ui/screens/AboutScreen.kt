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
fun AboutScreen() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.full_title), style = MaterialTheme.typography.headlineSmall)
        Text("Ikshana Solutions", style = MaterialTheme.typography.titleMedium)
        Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Text(stringResource(R.string.honesty), style = MaterialTheme.typography.bodyLarge)
        Text(
            "It does not say anything about health. A dedicated meter is the right tool for a precise reading.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Checks run only while the app is open. Numbers you type stay on this phone. There are no ads, no analytics, and no account. Nothing is uploaded.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Nearby signals are calculated with the simple-antenna method used by ElectroSmart (Inria, Arnaud Legout), BSD 3-Clause. Vikiran reimplements that method and does not include ElectroSmart's code.",
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(onClick = { open(context, ELECTROSMART) }) {
            Text("ElectroSmart on GitHub")
        }
        Text(
            "The limits are the US FCC general-population rules: power density in 47 CFR 1.1310, and 1.6 W/kg over 1 g for the phone (47 CFR 2.1093).",
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(onClick = { open(context, FCC_MPE) }) {
            Text("FCC exposure limits")
        }
        Text(
            "The built-in phone list is a starter set of published ratings. If it does not match your phone, the *#07# screen on the phone is the one to trust. You can save those numbers in Details. You do not have to.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private fun open(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser. The surrounding text still names the source.
    }
}
