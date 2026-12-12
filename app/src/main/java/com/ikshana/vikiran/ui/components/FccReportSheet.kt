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
import com.ikshana.vikiran.domain.DashboardState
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
    val report = buildFccReport(
        dateTime = dateTime,
        zone = state.zone,
        percent = state.combinedPercent,
        sourceLines = state.sources.take(5).map(::sourceReportLine) + phoneReportLine(state.ownPhone.estimatedSarWkg),
        note = note,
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
            Text("Report to the FCC", style = MaterialTheme.typography.headlineSmall)
            Text(
                "If you think a nearby source (like a tower or device) is giving off more than it should, you can file a complaint with the FCC. Note: this app's reading is calculated from your phone's signals and is not a certified measurement, so include it as supporting information.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Report summary", style = MaterialTheme.typography.titleMedium)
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
                label = { Text("Address or place (optional)") },
                minLines = 2,
            )
            Button(
                onClick = {
                    copyReport(context, report)
                    Toast.makeText(context, "Report copied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Copy report") }
            OutlinedButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(send, "Share report"))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Share") }
            Button(
                onClick = {
                    copyReport(context, report)
                    Toast.makeText(context, "Paste your report into the complaint form", Toast.LENGTH_LONG).show()
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FCC_COMPLAINT_URL)))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Open FCC complaint page") }
            TextButton(
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FCC_RF_SAFETY_URL)))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Learn about FCC RF safety") }
        }
    }
}

private fun copyReport(context: android.content.Context, report: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("FCC report", report))
}
