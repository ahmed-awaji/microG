package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.MasGuideBottomBar
import com.example.ui.components.MasGuideTopHeader
import com.example.ui.screens.AccessibilityPromptDialog
import com.example.ui.screens.ActivationTutorialDialog
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CheckScreen
import com.example.ui.screens.DeveloperScreen
import com.example.ui.screens.DeviceScreen
import com.example.ui.screens.PointActionDialog
import com.example.ui.screens.SetupMethodDialog
import com.example.ui.screens.StepsScreen
import com.example.ui.screens.WalkthroughOverlayDialog
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.stringsFor
import com.example.ui.theme.MasGuideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MasGuideApp()
        }
    }
}

@Composable
fun MasGuideApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { stringsFor(uiState.language) }
    val layoutDirection = if (uiState.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-scan automatically when returning from Settings, AppGallery, or GBox
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.rescanDevice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MasGuideTheme(themeMode = uiState.themeMode) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isAssistantScreenOpen) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                    ) { innerPadding ->
                        AssistantScreen(
                            language = uiState.language,
                            strings = strings,
                            assistantState = assistantState,
                            onBackToCheck = viewModel::closeAssistantScreen,
                            onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                            onStartAssistant = viewModel::onStartAssistantClicked,
                            onStopAssistant = viewModel::onStopAssistantClicked,
                            onWatchTutorial = viewModel::openActivationTutorial,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                } else {
                    Scaffold(
                        topBar = {
                            MasGuideTopHeader(
                                strings = strings,
                                themeMode = uiState.themeMode,
                                onWhatsNewClick = viewModel::openWhatsNew,
                                onGuideClick = viewModel::startWalkthrough,
                                onThemeClick = viewModel::cycleThemeMode,
                                onLanguageClick = viewModel::toggleLanguage
                            )
                        },
                        bottomBar = {
                            MasGuideBottomBar(
                                selectedTab = uiState.selectedTab,
                                strings = strings,
                                onTabSelected = viewModel::selectTab
                            )
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                    ) { innerPadding ->
                        val contentModifier = Modifier.padding(innerPadding)
                        when (uiState.selectedTab) {
                            MainTab.CHECK -> CheckScreen(
                                uiState = uiState,
                                strings = strings,
                                onCheckUpdates = viewModel::checkForUpdates,
                                onToggleNotifyUpdates = viewModel::toggleNotifyUpdates,
                                onStartAssistant = viewModel::openSetupMethodDialog,
                                onRescanDevice = viewModel::rescanDevice,
                                onPointClick = viewModel::openPointAction,
                                onShareApk = viewModel::shareAppApk,
                                modifier = contentModifier
                            )
                            MainTab.STEPS -> StepsScreen(
                                steps = viewModel.getManualSteps(),
                                language = uiState.language,
                                onExecuteAction = viewModel::executeManualStepAction,
                                modifier = contentModifier
                            )
                            MainTab.APPS -> AppsScreen(
                                corePackages = uiState.corePackages,
                                googleApps = uiState.googleApps,
                                language = uiState.language,
                                strings = strings,
                                onOpenAppGallery = viewModel::openPackageInAppGallery,
                                onOpenPermissions = viewModel::openPackagePermissions,
                                onLaunchApp = viewModel::launchPackage,
                                modifier = contentModifier
                            )
                            MainTab.DEVICE -> DeviceScreen(
                                diagnostics = uiState.deviceDiagnostics,
                                language = uiState.language,
                                onOpenBatterySettings = viewModel::openBatterySettings,
                                onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                onRescan = viewModel::rescanDevice,
                                modifier = contentModifier
                            )
                            MainTab.DEVELOPER -> DeveloperScreen(
                                language = uiState.language,
                                installedVersion = uiState.installedVersion,
                                assistantState = assistantState,
                                onReplayGuide = viewModel::startWalkthrough,
                                onShareApk = viewModel::shareAppApk,
                                modifier = contentModifier
                            )
                        }
                    }
                }

                // Dialogs & Overlays
                if (uiState.showSetupMethodDialog) {
                    SetupMethodDialog(
                        strings = strings,
                        onSelectAuto = {
                            viewModel.selectSetupMethodAndOpenAssistant(com.example.model.SetupMethod.AUTO_APPGALLERY)
                        },
                        onSelectOffline = {
                            viewModel.selectSetupMethodAndOpenAssistant(com.example.model.SetupMethod.OFFLINE_PACKAGES)
                        },
                        onDismiss = viewModel::dismissSetupMethodDialog
                    )
                }

                if (uiState.showAccessibilityPromptDialog) {
                    AccessibilityPromptDialog(
                        strings = strings,
                        onOpenSettings = viewModel::openAccessibilitySettings,
                        onWatchGuide = viewModel::openActivationTutorial,
                        onDismiss = viewModel::dismissAccessibilityPromptDialog
                    )
                }

                if (uiState.showActivationTutorialDialog) {
                    ActivationTutorialDialog(
                        isArabic = uiState.language == AppLanguage.AR,
                        strings = strings,
                        onOpenSettings = viewModel::openAccessibilitySettings,
                        onDismiss = viewModel::dismissActivationTutorial
                    )
                }

                if (uiState.showWhatsNewDialog) {
                    WhatsNewDialog(
                        isArabic = uiState.language == AppLanguage.AR,
                        version = uiState.installedVersion,
                        strings = strings,
                        onDismiss = viewModel::dismissWhatsNew
                    )
                }

                uiState.selectedPointForAction?.let { point ->
                    PointActionDialog(
                        point = point,
                        isArabic = uiState.language == AppLanguage.AR,
                        strings = strings,
                        googleAccountManuallyVerified = uiState.googleAccountVerified,
                        onOpenAppGallery = viewModel::openPackageInAppGallery,
                        onOpenPermissions = viewModel::openPackagePermissions,
                        onToggleAccountVerified = viewModel::toggleManualAccountVerified,
                        onDismiss = viewModel::dismissPointAction
                    )
                }

                if (uiState.walkthroughActive) {
                    val step = viewModel.walkthroughSteps.getOrNull(uiState.walkthroughStepIndex)
                    if (step != null) {
                        WalkthroughOverlayDialog(
                            step = step,
                            totalSteps = viewModel.walkthroughSteps.size,
                            isArabic = uiState.language == AppLanguage.AR,
                            isAudioPlaying = uiState.isTtsPlaying,
                            strings = strings,
                            onToggleAudio = viewModel::toggleWalkthroughAudio,
                            onPrevious = viewModel::previousWalkthroughStep,
                            onNext = viewModel::nextWalkthroughStep,
                            onSkip = viewModel::finishWalkthrough
                        )
                    }
                }
            }
        }
    }
}
