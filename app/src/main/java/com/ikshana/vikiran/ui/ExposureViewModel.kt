package com.ikshana.vikiran.ui

import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ikshana.vikiran.data.SarLoader
import com.ikshana.vikiran.data.UserSarStore
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureAssembler
import com.ikshana.vikiran.domain.SarInput
import com.ikshana.vikiran.scan.AppPermissions
import com.ikshana.vikiran.scan.LiveExposureMonitor
import com.ikshana.vikiran.scan.PermissionGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val dashboard: DashboardState,
    val missingPermissions: List<PermissionGroup>,
    val permissionRequestAttempted: Boolean,
)

class ExposureViewModel(app: Application) : AndroidViewModel(app) {
    private val catalog = SarLoader.load(app)
    private val store = UserSarStore(app)
    private val monitor = LiveExposureMonitor(app)
    private val asked = MutableStateFlow(false)
    private val permissionTick = MutableStateFlow(0)

    val ui: StateFlow<UiState> = combine(
        monitor.scans,
        store.custom,
        asked,
        permissionTick,
    ) { raw, custom, askedNow, _ ->
        UiState(
            dashboard = ExposureAssembler.assemble(raw, catalog, custom),
            missingPermissions = missingGroups(),
            permissionRequestAttempted = askedNow,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(
            dashboard = ExposureAssembler.assemble(monitor.scans.value, catalog, null),
            missingPermissions = missingGroups(),
            permissionRequestAttempted = false,
        ),
    )

    fun onForeground() {
        permissionTick.value += 1
        monitor.start(viewModelScope)
    }

    fun onBackground() {
        monitor.stop()
    }

    fun onPermissionResult() {
        asked.value = true
        permissionTick.value += 1
    }

    fun permissionsToRequest(): Array<String> =
        missingGroups().flatMap { it.permissions }.distinct().toTypedArray()

    fun saveSar(headText: String, bodyText: String): String? {
        val head = SarInput.parse(headText)
            ?: return "Enter a head SAR greater than 0 and at most ${SarInput.MAX_W_KG.toInt()} W/kg."
        val body = SarInput.parse(bodyText)
            ?: return "Enter a body SAR greater than 0 and at most ${SarInput.MAX_W_KG.toInt()} W/kg."
        viewModelScope.launch { store.save(head, body) }
        return null
    }

    fun clearSar() {
        viewModelScope.launch { store.clear() }
    }

    private fun missingGroups(): List<PermissionGroup> {
        val context = getApplication<Application>()
        return AppPermissions.groups().filter { group ->
            group.permissions.any { permission ->
                ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
            }
        }
    }

    override fun onCleared() {
        monitor.stop()
    }
}
