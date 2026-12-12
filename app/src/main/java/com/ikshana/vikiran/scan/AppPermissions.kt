package com.ikshana.vikiran.scan

import android.Manifest
import android.os.Build

data class PermissionGroup(
    val title: String,
    val reason: String,
    val permissions: List<String>,
)

/**
 * Runtime permissions, with the explanation shown before the system dialog.
 * Install-time permissions (Wi-Fi state, network state, legacy Bluetooth) are
 * not listed here.
 */
object AppPermissions {
    fun groups(sdk: Int = Build.VERSION.SDK_INT): List<PermissionGroup> {
        val groups = mutableListOf<PermissionGroup>()
        groups += PermissionGroup(
            title = "Location",
            reason = "Android will not show nearby Wi-Fi or cell towers without location " +
                "permission. Precise location is required. Vikiran uses it only to see those " +
                "signals. It does not store where you are or send anything off the phone. " +
                "On Android 8 through 11 this same permission also covers Bluetooth.",
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
        if (sdk >= 31) {
            val nearby = mutableListOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
            if (sdk >= 33) {
                nearby += Manifest.permission.NEARBY_WIFI_DEVICES
            }
            groups += PermissionGroup(
                title = "Nearby devices",
                reason = "Used to see nearby Bluetooth devices, and on Android 13 and newer to " +
                    "see Wi-Fi. This runs only while Vikiran is open. Names stay on the phone.",
                permissions = nearby,
            )
        }
        groups += PermissionGroup(
            title = "Phone",
            reason = "Used to see if you are on a call, so your phone's own share can change. " +
                "Vikiran does not read contacts, call history, or your phone number.",
            permissions = listOf(Manifest.permission.READ_PHONE_STATE),
        )
        return groups
    }
}
