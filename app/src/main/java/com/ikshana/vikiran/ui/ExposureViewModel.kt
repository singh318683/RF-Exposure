package com.ikshana.vikiran.ui

import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ikshana.vikiran.data.OnboardingStore
import com.ikshana.vikiran.data.SarLoader
import com.ikshana.vikiran.data.UserSarStore
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureAssembler
import com.ikshana.vikiran.domain.SarInput
import com.ikshana.vikiran.scan.AppPermissions
import com.ikshana.vikiran.scan.LiveExposureMonitor
import com.ikshana.vikiran.scan.PermissionGroup
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val readingPhase: ReadingPhase,
    val welcomeKnown: Boolean,
    val showWelcome: Boolean,
)

class ExposureViewModel(app: Application) : AndroidViewModel(app) {
    private val catalog = SarLoader.load(app)
    private val store = UserSarStore(app)
    private val onboarding = OnboardingStore(app)
    private val monitor = LiveExposureMonitor(app)
    private val asked = MutableStateFlow(false)
    private val permissionTick = MutableStateFlow(0)
    private val readingPhase = MutableStateFlow(ReadingPhase.IDLE)
    private var checkJob: Job? = null
    private var startCheckWhenPermissionDialogReturns = false
    private val welcomeSeen: StateFlow<Boolean?> =
        onboarding.seen.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val replayWelcome = MutableStateFlow(false)

    val ui: StateFlow<UiState> = combine(
        combine(
            monitor.scans,
            store.custom,
            asked,
            permissionTick,
            readingPhase,
        ) { raw, custom, askedNow, _, phase ->
            UiState(
                dashboard = ExposureAssembler.assemble(raw, catalog, custom),
                missingPermissions = missingGroups(),
                permissionRequestAttempted = askedNow,
                readingPhase = phase,
                welcomeKnown = false,
                showWelcome = false,
            )
        },
        welcomeSeen,
        replayWelcome,
    ) { base, seen, replay ->
        base.copy(
            welcomeKnown = seen != null,
            showWelcome = shouldShowWelcome(seen, replay) == true,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(
            dashboard = ExposureAssembler.assemble(monitor.scans.value, catalog, null),
            missingPermissions = missingGroups(),
            permissionRequestAttempted = false,
            readingPhase = ReadingPhase.IDLE,
            welcomeKnown = false,
            showWelcome = false,
        ),
    )

    fun showWelcomeAgain() {
        replayWelcome.value = true
    }

    fun finishWelcome() {
        replayWelcome.value = false
        viewModelScope.launch { onboarding.markSeen() }
    }

    fun onForeground() {
        permissionTick.value += 1
        if (readingPhase.value == ReadingPhase.CHECKING) {
            monitor.start(viewModelScope)
        }
    }

    fun onBackground() {
        monitor.stop()
    }

    /** The permission dialog is about to open. The scan starts when it returns. */
    fun armCheckAfterPermissions() {
        startCheckWhenPermissionDialogReturns = true
    }

    fun onPermissionResult() {
        asked.value = true
        permissionTick.value += 1
        if (startCheckWhenPermissionDialogReturns) {
            startCheckWhenPermissionDialogReturns = false
            startCheck()
        }
    }

    fun startCheck() {
        checkJob?.cancel()
        readingPhase.value = ReadingFlow.onStart(readingPhase.value)
        monitor.stop()
        monitor.start(viewModelScope)
        checkJob = viewModelScope.launch {
            delay(ReadingFlow.CHECK_WINDOW_MS)
            readingPhase.value = ReadingFlow.onCheckFinished(readingPhase.value)
            monitor.stop()
        }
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
