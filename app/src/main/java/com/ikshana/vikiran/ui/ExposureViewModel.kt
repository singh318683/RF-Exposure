package com.ikshana.vikiran.ui

import android.app.Application
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ikshana.vikiran.R
import com.ikshana.vikiran.data.OnboardingStore
import com.ikshana.vikiran.data.SarLoader
import com.ikshana.vikiran.data.StandardStore
import com.ikshana.vikiran.data.UserSarStore
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureAssembler
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.domain.ExposureStandardRules
import com.ikshana.vikiran.domain.SarInput
import com.ikshana.vikiran.domain.StandardChoice
import java.util.Locale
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
    private val standards = StandardStore(app)
    private val onboarding = OnboardingStore(app)
    private val monitor = LiveExposureMonitor(app)
    private val country = MutableStateFlow(readCountries())
    private val asked = MutableStateFlow(false)
    private val permissionTick = MutableStateFlow(0)
    private val readingPhase = MutableStateFlow(ReadingPhase.IDLE)
    private var checkJob: Job? = null
    private var startCheckWhenPermissionDialogReturns = false
    private val welcomeSeen: StateFlow<Boolean?> =
        onboarding.seen.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val replayWelcome = MutableStateFlow(false)

    private val standardChoice = standards.choice.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StandardChoice.AUTO,
    )
    private val resolvedStandard = combine(standardChoice, country) { choice, codes ->
        ExposureStandardRules.resolve(choice, codes.networkIso, codes.simIso, codes.localeCountry)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ExposureStandardRules.resolve(
            StandardChoice.AUTO,
            country.value.networkIso,
            country.value.simIso,
            country.value.localeCountry,
        ),
    )

    val ui: StateFlow<UiState> = combine(
        combine(
            monitor.scans,
            store.custom,
            asked,
            permissionTick,
            readingPhase,
        ) { raw, custom, askedNow, _, phase ->
            ReadingSlice(raw, custom, askedNow, phase)
        },
        welcomeSeen,
        replayWelcome,
        resolvedStandard,
    ) { slice, seen, replay, standard ->
        UiState(
            dashboard = ExposureAssembler.assemble(slice.raw, catalog, slice.custom, standard),
            missingPermissions = missingGroups(),
            permissionRequestAttempted = slice.asked,
            readingPhase = slice.phase,
            welcomeKnown = seen != null,
            showWelcome = shouldShowWelcome(seen, replay) == true,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(
            dashboard = ExposureAssembler.assemble(
                monitor.scans.value,
                catalog,
                null,
                resolvedStandard.value,
            ),
            missingPermissions = missingGroups(),
            permissionRequestAttempted = false,
            readingPhase = ReadingPhase.IDLE,
            welcomeKnown = false,
            showWelcome = false,
        ),
    )

    fun setStandard(standard: ExposureStandard) {
        viewModelScope.launch {
            standards.setChoice(
                when (standard) {
                    ExposureStandard.FCC -> StandardChoice.FCC
                    ExposureStandard.INDIA_DOT -> StandardChoice.INDIA_DOT
                },
            )
        }
    }

    fun showWelcomeAgain() {
        replayWelcome.value = true
    }

    fun finishWelcome() {
        replayWelcome.value = false
        viewModelScope.launch { onboarding.markSeen() }
    }

    fun onForeground() {
        country.value = readCountries()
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
        val max = SarInput.MAX_W_KG.toInt()
        val head = SarInput.parse(headText)
            ?: return getApplication<Application>().getString(R.string.sar_head_error, max)
        val body = SarInput.parse(bodyText)
            ?: return getApplication<Application>().getString(R.string.sar_body_error, max)
        viewModelScope.launch { store.save(head, body) }
        return null
    }

    fun clearSar() {
        viewModelScope.launch { store.clear() }
    }

    private fun readCountries(): CountryCodes {
        val telephony = getApplication<Application>().getSystemService(TelephonyManager::class.java)
        val network = runCatching { telephony?.networkCountryIso }.getOrNull()
        val sim = runCatching { telephony?.simCountryIso }.getOrNull()
        return CountryCodes(network, sim, Locale.getDefault().country)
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

private data class CountryCodes(
    val networkIso: String?,
    val simIso: String?,
    val localeCountry: String?,
)

private data class ReadingSlice(
    val raw: com.ikshana.vikiran.domain.RawScan,
    val custom: com.ikshana.vikiran.domain.CustomSar?,
    val asked: Boolean,
    val phase: ReadingPhase,
)
