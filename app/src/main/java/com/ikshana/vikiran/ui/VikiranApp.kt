package com.ikshana.vikiran.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ikshana.vikiran.R
import com.ikshana.vikiran.scan.AppPermissions
import com.ikshana.vikiran.ui.components.LimitsCard
import com.ikshana.vikiran.ui.components.ZoneGlow
import com.ikshana.vikiran.ui.screens.AboutScreen
import com.ikshana.vikiran.ui.screens.DashboardScreen
import com.ikshana.vikiran.ui.screens.IdleHome
import com.ikshana.vikiran.ui.screens.DetailsScreen
import com.ikshana.vikiran.ui.screens.HowCalculatedScreen
import com.ikshana.vikiran.ui.screens.PermissionsScreen
import com.ikshana.vikiran.ui.screens.WelcomeScreens

private object Routes {
    const val HOME = "home"
    const val DETAILS = "details"
    const val HOW = "how"
    const val ABOUT = "about"
    const val PERMISSIONS = "permissions"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VikiranApp(vm: ExposureViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: Routes.HOME
    val atHome = route == Routes.HOME
    var showLimits by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val uriHandler = LocalUriHandler.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { vm.onPermissionResult() }
    val onGetReading = {
        val needed = vm.permissionsToRequest()
        if (needed.isNotEmpty()) {
            vm.armCheckAfterPermissions()
            permissionLauncher.launch(needed)
        } else {
            vm.startCheck()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.onForeground()
                Lifecycle.Event.ON_STOP -> vm.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(Modifier.fillMaxSize()) {
    if (!ui.welcomeKnown) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return@Box
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (route) {
                            Routes.DETAILS -> stringResource(R.string.details)
                            Routes.HOW -> stringResource(R.string.how_calculated)
                            Routes.ABOUT -> stringResource(R.string.about)
                            Routes.PERMISSIONS -> stringResource(R.string.permissions)
                            else -> stringResource(R.string.full_title)
                        },
                        maxLines = 2,
                    )
                },
                navigationIcon = {
                    if (!atHome) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    LanguageSwitch()
                    if (atHome && ui.welcomeKnown && !ui.showWelcome) {
                        IconButton(onClick = { showLimits = true }) {
                            Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.limits_title))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                Box(Modifier.fillMaxSize()) {
                    ZoneGlow(
                        zone = ui.dashboard.zone,
                        visible = ui.readingPhase == ReadingPhase.READY,
                    )
                    if (ui.readingPhase == ReadingPhase.IDLE) {
                        IdleHome(onGetReading = onGetReading, standard = ui.dashboard.standard)
                    } else {
                        ScrollPage {
                            DashboardScreen(
                                state = ui.dashboard,
                                phase = ui.readingPhase,
                                onGetReading = onGetReading,
                                onDetails = { nav.navigate(Routes.DETAILS) },
                                onStandard = vm::setStandard,
                            )
                        }
                    }
                }
            }
            composable(Routes.DETAILS) {
                ScrollPage {
                    DetailsScreen(
                        state = ui.dashboard,
                        onSavePhone = vm::saveSar,
                        onClearPhone = vm::clearSar,
                        onHow = { nav.navigate(Routes.HOW) },
                        onAbout = { nav.navigate(Routes.ABOUT) },
                        onPermissions = { nav.navigate(Routes.PERMISSIONS) },
                        onStandard = vm::setStandard,
                    )
                }
            }
            composable(Routes.HOW) { ScrollPage { HowCalculatedScreen(ui.dashboard.standard) } }
            composable(Routes.ABOUT) { ScrollPage { AboutScreen(ui.dashboard.standard) } }
            composable(Routes.PERMISSIONS) {
                ScrollPage {
                    PermissionsScreen(
                        missing = ui.missingPermissions,
                        allGroups = AppPermissions.groups(),
                        requestAttempted = ui.permissionRequestAttempted,
                        permissionsToRequest = vm::permissionsToRequest,
                        onResult = vm::onPermissionResult,
                    )
                }
            }
        }
    }
        if (showLimits) {
            ModalBottomSheet(onDismissRequest = { showLimits = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                ) {
                    LimitsCard(
                        percent = ui.dashboard.combinedPercent.takeIf { ui.readingPhase == ReadingPhase.READY },
                        standard = ui.dashboard.standard,
                    )
                    TextButton(
                        onClick = {
                            showLimits = false
                            vm.showWelcomeAgain()
                        },
                    ) { Text(stringResource(R.string.what_is_this)) }
                    TextButton(onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) }) {
                        Text(stringResource(R.string.privacy_policy))
                    }
                }
            }
        }
        if (ui.showWelcome) {
            WelcomeScreens(standard = ui.dashboard.standard, onFinished = vm::finishWelcome)
        }
    }
}

@Composable
private fun ScrollPage(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(horizontal = 20.dp, vertical = 12.dp)),
    ) {
        content()
    }
}
