package com.ikshana.vikiran.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.ikshana.vikiran.scan.PermissionGroup

@Composable
fun PermissionsScreen(
    missing: List<PermissionGroup>,
    allGroups: List<PermissionGroup>,
    requestAttempted: Boolean,
    permissionsToRequest: () -> Array<String>,
    onResult: () -> Unit,
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { onResult() }
    val activity = context as? Activity
    val permanentlyDenied = requestAttempted && missing.isNotEmpty() && activity != null &&
        missing.all { group ->
            group.permissions.none { permission ->
                ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Vikiran asks only after you have read why. You can deny any of them. The screen keeps working and shows what it cannot measure.",
            style = MaterialTheme.typography.bodyLarge,
        )
        allGroups.forEach { group ->
            val granted = missing.none { it.title == group.title }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(group.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (granted) "Allowed" else "Not allowed",
                        color = if (granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(group.reason, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (permanentlyDenied) {
            Text(
                "Android will not show the request again. Turn the permissions on in system settings.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (missing.isNotEmpty()) {
            Button(
                onClick = {
                    val needed = permissionsToRequest()
                    if (needed.isNotEmpty()) launcher.launch(needed)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Allow") }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("App settings") }
        } else {
            Text("Everything Vikiran asked for is allowed.", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
