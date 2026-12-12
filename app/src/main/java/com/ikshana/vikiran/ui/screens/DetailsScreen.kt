package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.PhoneSarSource
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.ui.components.LimitsCard
import com.ikshana.vikiran.ui.components.SourceRow
import com.ikshana.vikiran.ui.format.activityTitle
import com.ikshana.vikiran.ui.format.formatClock
import com.ikshana.vikiran.ui.format.formatPercent
import com.ikshana.vikiran.ui.format.formatPhoneFccComparison
import com.ikshana.vikiran.ui.format.formatOfficialSar
import com.ikshana.vikiran.ui.format.friendlyCategory

@Composable
fun DetailsScreen(
    state: DashboardState,
    onSavePhone: (head: String, body: String) -> String?,
    onClearPhone: () -> Unit,
    onHow: () -> Unit,
    onAbout: () -> Unit,
    onPermissions: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Updated ${formatClock(state.updatedAtMillis)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LimitsCard(percent = state.combinedPercent)
        FriendlyCard(
            title = "Wi-Fi nearby",
            body = categoryLine(state, SourceCategory.WIFI, state.wifiPercent),
        )
        FriendlyCard(
            title = "Cell towers",
            body = categoryLine(state, SourceCategory.CELLULAR, state.cellularPercent),
        )
        FriendlyCard(
            title = "Bluetooth nearby",
            body = categoryLine(state, SourceCategory.BLUETOOTH, state.bluetoothPercent),
        )
        FriendlyCard(
            title = "Your phone",
            body = phoneLine(state),
        )
        state.messages.forEach { message ->
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Numbers", style = MaterialTheme.typography.titleLarge)
        Text(
            "FCC limit = the maximum the US safety regulator allows for the general public.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.sources.isEmpty()) {
            Text("No nearby signals in the latest check.", style = MaterialTheme.typography.bodyLarge)
        } else {
            state.sources.forEach { source ->
                SourceRow(source)
            }
        }
        PhoneNumbers(state, onSavePhone, onClearPhone)
        TextButton(onClick = onHow) { Text("How it's calculated") }
        TextButton(onClick = onPermissions) { Text("Permissions") }
        TextButton(onClick = onAbout) { Text("About") }
    }
}

@Composable
private fun FriendlyCard(title: String, body: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun categoryLine(state: DashboardState, category: SourceCategory, percent: Double): String {
    val count = state.sources.count { it.category == category }
    val name = friendlyCategory(category)
    if (count == 0) return "None found right now."
    val noun = if (count == 1) "signal" else "signals"
    return "$count $noun. Together they are ${formatPercent(percent)} of the FCC limit."
}

private fun phoneLine(state: DashboardState): String {
    val phone = state.ownPhone
    val share = "${formatPhoneFccComparison(phone.estimatedSarWkg, phone.percentOfLimit)} ${activityTitle(phone)}."
    val which = if (phone.useHeadSar) "head" else "body"
    val who = when (phone.sarSource) {
        PhoneSarSource.CATALOG ->
            "Found your phone's official rating automatically. Your phone: ${phone.marketingName} - official SAR ${formatOfficialSar(phone.sarHeadWkg)} (head) / ${formatOfficialSar(phone.sarBodyWkg)} (body), source: ${phone.sourceLabel}. This check uses the $which rating."
        PhoneSarSource.USER -> "Using the numbers you saved. This check uses the $which rating."
        PhoneSarSource.FCC_LIMIT_STAND_IN ->
            "We couldn't find your model yet. This check uses the highest rating the FCC allows until you enter the numbers."
    }
    val extra = phone.activityNote?.let { " $it" }.orEmpty()
    return "$who $share$extra"
}

@Composable
private fun PhoneNumbers(
    state: DashboardState,
    onSave: (head: String, body: String) -> String?,
    onClear: () -> Unit,
) {
    val phone = state.ownPhone
    var head by rememberSaveable(phone.sarSource, phone.sarHeadWkg) {
        mutableStateOf(if (phone.sarSource == PhoneSarSource.USER) phone.sarHeadWkg.toString() else "")
    }
    var body by rememberSaveable(phone.sarSource, phone.sarBodyWkg) {
        mutableStateOf(if (phone.sarSource == PhoneSarSource.USER) phone.sarBodyWkg.toString() else "")
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val missing = phone.sarSource == PhoneSarSource.FCC_LIMIT_STAND_IN
    Text(
        if (missing) "Enter a rating yourself" else "Only if the automatic rating looks wrong",
        style = MaterialTheme.typography.titleLarge,
    )
    if (missing) {
        Text(
            "We couldn't find your model yet.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Text(
        "Optional: dial *#07# and type the head and body numbers shown there, in W/kg.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (phone.marketingName != null) {
        Text(phone.marketingName, style = MaterialTheme.typography.bodyLarge)
    }
    OutlinedTextField(
        value = head,
        onValueChange = { head = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Head") },
        suffix = { Text("W/kg") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
    OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Body") },
        suffix = { Text("W/kg") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(onClick = { error = onSave(head, body) }, modifier = Modifier.fillMaxWidth()) {
        Text("Save")
    }
    if (phone.sarSource == PhoneSarSource.USER) {
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
            Text("Use the built-in rating again")
        }
    }
}
