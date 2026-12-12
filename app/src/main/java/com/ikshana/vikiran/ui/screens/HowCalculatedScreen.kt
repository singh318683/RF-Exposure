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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.domain.ExposureMath

@Composable
fun HowCalculatedScreen() {
    val normal = ExposureMath.ZONE_NORMAL_UNDER_PERCENT.toInt()
    val moderate = ExposureMath.ZONE_MODERATE_UNTIL_PERCENT.toInt()
    val limit = ExposureMath.FCC_SAR_LIMIT_W_KG
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(
            title = "The word on the front",
            body = "Normal means under $normal% of the US FCC safety limit. Moderate is from $normal% through $moderate%. High is over $moderate%. The sentence under the word is the calculated reading. It is not a lab-grade meter, and it is not a health reading.",
        )
        Section(
            title = "What gets added",
            body = "Signals around the phone (Wi-Fi, Bluetooth, and cell towers) are one share of the FCC limit for energy arriving from outside. Your phone's own transmissions are a separate share of the FCC limit for a phone. The front screen adds those two shares. They are different kinds of limit, so the total is a guide, not a single laboratory reading.",
        )
        Section(
            title = "Signals around you",
            body = "The phone reports how strong each signal is. Vikiran turns that into a power density by dividing received power by the effective area of a simple antenna. Antenna gain is unknown, so the antenna is treated as equal in every direction. This is the method used by ElectroSmart. It is a far-field calculation and is less reliable very close to a router or a handset.",
        )
        Formula(
            """
            P (watts) = 10 ^ ((dBm − 30) / 10)
            λ = c / f
            A_e = λ² / (4π)
            S = P / A_e
            """.trimIndent(),
        )
        Section(
            title = "The FCC outside limit",
            body = "47 CFR 1.1310, general population, power density. The rules average this over 30 minutes. A live glance is not that average. f is the frequency in MHz. 1 mW/cm² = 10 W/m².",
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
        Section(
            title = "Your phone",
            body = "Android does not say how hard the phone is transmitting. Vikiran starts from the phone's published full-power rating and turns it down when the tower signal is strong. At ${ExposureMath.FULL_POWER_SIGNAL_DBM.toInt()} dBm or weaker the phone is treated as near full power. At ${ExposureMath.LOW_POWER_SIGNAL_DBM.toInt()} dBm or stronger it is treated as ${ExposureMath.MAX_POWER_BACKOFF_DB.toInt()} dB down (1% of full power), with a straight line in between. A call uses the full rating. Mobile data uses ${ExposureMath.CELLULAR_DATA_DUTY}. Wi-Fi or idle uses ${ExposureMath.WIFI_DUTY}, because the cellular radio is mostly quiet. Wi-Fi transmit power itself is not measured.",
        )
        Formula(
            """
            fraction = 10 ^ (−backoff / 10)
            calculated phone value = published rating × fraction × duty
            phone % = calculated phone value / $limit × 100
            """.trimIndent(),
        )
        Section(
            title = "If your model is missing",
            body = "The result still shows. An unrecognized phone uses $limit W/kg, the FCC maximum, so it is not shown as lower than a phone tested at the legal limit. You can type a head and body rating under See details. You never have to, to see a result.",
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
