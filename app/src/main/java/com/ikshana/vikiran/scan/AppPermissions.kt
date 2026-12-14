package com.ikshana.vikiran.scan

import android.Manifest
import android.os.Build
import androidx.annotation.StringRes
import com.ikshana.vikiran.R

data class PermissionGroup(
    @StringRes val titleRes: Int,
    @StringRes val reasonRes: Int,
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
            titleRes = R.string.perm_location,
            reasonRes = R.string.perm_location_reason,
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
                titleRes = R.string.perm_nearby,
                reasonRes = R.string.perm_nearby_reason,
                permissions = nearby,
            )
        }
        groups += PermissionGroup(
            titleRes = R.string.perm_phone,
            reasonRes = R.string.perm_phone_reason,
            permissions = listOf(Manifest.permission.READ_PHONE_STATE),
        )
        return groups
    }
}
