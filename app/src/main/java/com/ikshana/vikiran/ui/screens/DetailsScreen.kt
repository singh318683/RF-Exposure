package com.ikshana.vikiran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.PhoneSarSource
import com.ikshana.vikiran.domain.RadioActivity
import com.ikshana.vikiran.domain.SignalStrength
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.ui.StandardToggle
import com.ikshana.vikiran.ui.components.LimitsCard
import com.ikshana.vikiran.ui.components.SourceRow
import com.ikshana.vikiran.ui.format.formatClock
import com.ikshana.vikiran.ui.format.formatOfficialSar
import com.ikshana.vikiran.ui.format.formatPercent
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.format.formatSar

@Composable
fun DetailsScreen(
    state: DashboardState,
    onSavePhone: (head: String, body: String) -> String?,
    onClearPhone: () -> Unit,
    onHow: () -> Unit,
    onAbout: () -> Unit,
    onPermissions: () -> Unit,
    onStandard: (ExposureStandard) -> Unit,
) {
    val india = state.standard == ExposureStandard.INDIA_DOT
    val authority = stringResource(if (india) R.string.authority_india else R.string.authority_fcc)
    var technical by rememberSaveable { mutableStateOf(false) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.standard_label), style = MaterialTheme.typography.titleMedium)
        StandardToggle(selected = state.standard, onSelect = onStandard)
        Text(
            stringResource(R.string.updated_at, formatClock(state.updatedAtMillis)),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LimitsCard(percent = state.combinedPercent, standard = state.standard)
        SignalGroup(R.string.wifi_nearby, SourceCategory.WIFI, state, state.wifiPercent, authority, technical)
        SignalGroup(R.string.cell_towers, SourceCategory.CELLULAR, state, state.cellularPercent, authority, technical)
        SignalGroup(R.string.bluetooth_nearby, SourceCategory.BLUETOOTH, state, state.bluetoothPercent, authority, technical)
        FriendlyCard(
            title = stringResource(R.string.your_phone),
            body = phoneSummary(state),
        )
        TextButton(onClick = { technical = !technical }) {
            Text(stringResource(if (technical) R.string.hide_technical else R.string.show_technical))
        }
        if (technical) {
            Text(phoneLine(state, authority), style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            stringResource(if (india) R.string.india_limit_sentence else R.string.fcc_limit_sentence),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.messages.forEach { message ->
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { advanced = !advanced }) {
            Text(stringResource(R.string.advanced))
            Icon(
                imageVector = if (advanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = stringResource(if (advanced) R.string.collapse else R.string.expand),
            )
        }
        if (advanced) {
            PhoneNumbers(state, onSavePhone, onClearPhone)
        }
        TextButton(onClick = onHow) { Text(stringResource(R.string.how_calculated)) }
        TextButton(onClick = onPermissions) { Text(stringResource(R.string.permissions)) }
        TextButton(onClick = onAbout) { Text(stringResource(R.string.about)) }
    }
}

/** A category summary that opens to show each of its signals, strongest share first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignalGroup(
    titleRes: Int,
    category: SourceCategory,
    state: DashboardState,
    percent: Double,
    authority: String,
    technical: Boolean,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sources = state.sources.filter { it.category == category }
    Surface(
        onClick = { open = !open },
        enabled = sources.isNotEmpty(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
                Text(
                    categoryLine(state, category, percent, authority),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (sources.isNotEmpty()) {
                Icon(
                    imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.collapse else R.string.expand),
                )
            }
        }
    }
    if (open) {
        sources.forEach { SourceRow(it, state.standard, technical, Modifier.padding(start = 12.dp)) }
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

/** Two plain lines, plus a tip when the phone is likely to be working harder. */
@Composable
private fun phoneSummary(state: DashboardState): String {
    val phone = state.ownPhone
    val most = phone.percentOfLimit > state.outsidePercent
    val lines = mutableListOf(
        stringResource(if (most) R.string.phone_most else R.string.phone_less),
        stringResource(R.string.phone_about_share, formatPlainPercent(phone.percentOfLimit)),
    )
    val weakTower = phone.servingSignalDbm?.let {
        SignalStrength.of(SourceCategory.CELLULAR, phone.servingSignalKind, it) == SignalStrength.WEAK
    } == true
    if (weakTower || phone.activity == RadioActivity.IN_CALL) {
        lines += stringResource(R.string.phone_tip)
    }
    return lines.joinToString("\n")
}

@Composable
private fun categoryLine(
    state: DashboardState,
    category: SourceCategory,
    percent: Double,
    authority: String,
): String {
    val count = state.sources.count { it.category == category }
    if (count == 0) return stringResource(R.string.none_found)
    val noun = stringResource(if (count == 1) R.string.signal_one else R.string.signal_many)
    return stringResource(R.string.signals_together, count, noun, formatPercent(percent), authority)
}

@Composable
private fun phoneLine(state: DashboardState, authority: String): String {
    val phone = state.ownPhone
    val which = stringResource(if (phone.useHeadSar) R.string.uses_head else R.string.uses_body)
    val activity = stringResource(
        when (phone.activity) {
            RadioActivity.IN_CALL -> R.string.on_a_call
            RadioActivity.CELLULAR_DATA -> R.string.using_mobile_data
            RadioActivity.WIFI -> R.string.on_wifi
            RadioActivity.IDLE -> R.string.idle
        },
    )
    val share = stringResource(
        R.string.phone_share,
        formatSar(phone.estimatedSarWkg),
        authority,
        formatPlainPercent(phone.percentOfLimit),
        activity,
    )
    val who = when (phone.sarSource) {
        PhoneSarSource.CATALOG -> stringResource(
            R.string.phone_found,
            phone.marketingName.orEmpty(),
            formatOfficialSar(phone.sarHeadWkg),
            formatOfficialSar(phone.sarBodyWkg),
            phone.sourceLabel,
            which,
        )
        PhoneSarSource.USER -> stringResource(R.string.phone_saved, which)
        PhoneSarSource.FCC_LIMIT_STAND_IN -> stringResource(R.string.phone_missing, authority)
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
        stringResource(if (missing) R.string.enter_rating else R.string.rating_looks_wrong),
        style = MaterialTheme.typography.titleLarge,
    )
    if (missing) {
        Text(
            stringResource(R.string.model_not_found),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Text(
        stringResource(R.string.manual_hint),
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
        label = { Text(stringResource(R.string.head)) },
        suffix = { Text(stringResource(R.string.unit_wkg)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
    OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.body_label)) },
        suffix = { Text(stringResource(R.string.unit_wkg)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button(onClick = { error = onSave(head, body) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.save))
    }
    if (phone.sarSource == PhoneSarSource.USER) {
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.use_builtin))
        }
    }
}
