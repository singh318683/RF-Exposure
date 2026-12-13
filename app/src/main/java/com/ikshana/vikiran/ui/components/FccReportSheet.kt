package com.ikshana.vikiran.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.ui.DOT_EMF_PORTAL_URL
import com.ikshana.vikiran.ui.DOT_NORMS_URL
import com.ikshana.vikiran.ui.FCC_COMPLAINT_URL
import com.ikshana.vikiran.ui.FCC_RF_SAFETY_URL
import com.ikshana.vikiran.ui.buildFccReport
import com.ikshana.vikiran.ui.phoneReportLine
import com.ikshana.vikiran.ui.sourceReportLine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FccReportSheet(state: DashboardState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by rememberSaveable { mutableStateOf("") }
    val dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        .format(Date(state.updatedAtMillis))
    val india = state.standard == ExposureStandard.INDIA_DOT
    val report = buildFccReport(
        dateTime = dateTime,
        zone = state.zone,
        percent = state.combinedPercent,
        sourceLines = state.sources.take(5).map { sourceReportLine(it, state.standard) } +
            phoneReportLine(state.ownPhone.estimatedSarWkg, state.standard),
        note = note,
        standard = state.standard,
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (india) R.string.report_sheet_dot else R.string.report_sheet_fcc),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                stringResource(if (india) R.string.report_explain_dot else R.string.report_explain_fcc),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(R.string.report_summary), style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Text(
                    text = report,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.address_optional)) },
                minLines = 2,
            )
            Button(
                onClick = {
                    copyReport(context, report)
                    Toast.makeText(context, context.getString(R.string.report_copied), Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.copy_report)) }
            OutlinedButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_report)))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.share)) }
            Button(
                onClick = {
                    copyReport(context, report)
                    val hint = if (india) R.string.paste_hint_dot else R.string.paste_hint
                    Toast.makeText(context, context.getString(hint), Toast.LENGTH_LONG).show()
                    val url = if (india) DOT_EMF_PORTAL_URL else FCC_COMPLAINT_URL
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (india) R.string.open_tarang else R.string.open_fcc)) }
            TextButton(
                onClick = {
                    val url = if (india) DOT_NORMS_URL else FCC_RF_SAFETY_URL
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (india) R.string.learn_dot else R.string.learn_fcc)) }
        }
    }
}

private fun copyReport(context: android.content.Context, report: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("FCC report", report))
}
