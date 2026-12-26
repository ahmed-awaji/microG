package com.example

import android.content.Intent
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.QuickAppRepository
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.model.SetupMethod
import com.example.ui.MainViewModel
import com.example.ui.QuickAppViewModel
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
import com.example.ui.screens.QuickAppQrModalDialog
import com.example.ui.screens.SetupMethodDialog
import com.example.ui.screens.StepsScreen
import com.example.ui.screens.WalkthroughOverlayDialog
import com.example.ui.screens.WhatsNewDialog
import com.example.ui.signOut
import com.example.ui.stringsFor
import com.example.ui.theme.MasGuideTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private var deepLinkTab by mutableStateOf<MainTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkTab = parseDeepLinkTab(intent)
        enableEdgeToEdge()
        setContent {
            AppContent(
                initialDeepLinkTab = deepLinkTab,
                onDeepLinkConsumed = { deepLinkTab = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkTab = parseDeepLinkTab(intent)
    }

    private fun parseDeepLinkTab(intent: Intent?): MainTab? {
        val uri = intent?.data ?: return null
        val tabParam = uri.getQueryParameter("tab")?.lowercase() ?: return null
        return when (tabParam) {
            "check" -> MainTab.CHECK
            "steps" -> MainTab.STEPS
            "apps" -> MainTab.APPS
            "device" -> MainTab.DEVICE
            "developer", "quick", "qr" -> MainTab.DEVELOPER
            else -> null
        }
    }
}

@Composable
fun AppContent(
    initialDeepLinkTab: MainTab? = null,
    onDeepLinkConsumed: () -> Unit = {},
    mainViewModel: MainViewModel = viewModel()
) {
    val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val layoutDirection = if (mainUiState.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MasGuideTheme(themeMode = mainUiState.themeMode) {
            val user = currentUser
            if (user == null) {
                MasGuideApp(
                    viewModel = mainViewModel,
                    quickAppViewModel = null,
                    userEmail = null,
                    initialDeepLinkTab = initialDeepLinkTab,
                    onDeepLinkConsumed = onDeepLinkConsumed
                )
            } else {
                val uid = user.uid
                key(uid) {
                    val context = LocalContext.current
                    val quickAppViewModel: QuickAppViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            addInitializer(QuickAppViewModel::class) {
                                QuickAppViewModel(QuickAppRepository(context.applicationContext))
                            }
                        }
                    )
                    MasGuideApp(
                        viewModel = mainViewModel,
                        quickAppViewModel = quickAppViewModel,
                        userEmail = user.email,
                        initialDeepLinkTab = initialDeepLinkTab,
                        onDeepLinkConsumed = onDeepLinkConsumed
                    )
                }
            }
        }
    }
}

@Composable
fun MasGuideApp(
    viewModel: MainViewModel,
    quickAppViewModel: QuickAppViewModel?,
    userEmail: String?,
    initialDeepLinkTab: MainTab? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
    val quickLinksState = quickAppViewModel?.quickLinksState?.collectAsStateWithLifecycle()?.value
    val scanHistoryState = quickAppViewModel?.scanHistoryState?.collectAsStateWithLifecycle()?.value
    val isSavingCloud = quickAppViewModel?.isSaving?.collectAsStateWithLifecycle()?.value ?: false
    val cloudMessage = quickAppViewModel?.actionMessage?.collectAsStateWithLifecycle()?.value

    val strings = remember(uiState.language) { stringsFor(uiState.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showQuickQrModal by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(initialDeepLinkTab) {
        if (initialDeepLinkTab != null) {
            viewModel.selectTab(initialDeepLinkTab)
            onDeepLinkConsumed()
        }
    }

    LaunchedEffect(cloudMessage) {
        val code = cloudMessage ?: return@LaunchedEffect
        val isAr = uiState.language == AppLanguage.AR
        val friendly = when (code) {
            "QR_SAVED" -> if (isAr) "تم حفظ بطاقة QR سحابياً" else "QR card saved to cloud"
            "QR_UPDATED" -> if (isAr) "تم تحديث بطاقة QR" else "QR card updated"
            "QR_DELETED" -> if (isAr) "تم حذف بطاقة QR" else "QR card deleted"
            "SNAPSHOT_SAVED" -> if (isAr) "تم حفظ نتيجة فحص EMUI" else "EMUI check saved"
            else -> code
        }
        Toast.makeText(context, friendly, Toast.LENGTH_SHORT).show()
        quickAppViewModel?.clearMessage()
    }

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
                        onQuickQrClick = { showQuickQrModal = true },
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
                    MainTab.DEVELOPER -> {
                        val diag = uiState.deviceDiagnostics
                        DeveloperScreen(
                            language = uiState.language,
                            installedVersion = uiState.installedVersion,
                            assistantState = assistantState,
                            userEmail = userEmail,
                            isSignedIn = quickAppViewModel != null,
                            isSigningIn = isSigningIn,
                            quickLinksState = quickLinksState,
                            scanHistoryState = scanHistoryState,
                            isSavingCloud = isSavingCloud,
                            deviceModel = "${diag?.manufacturer ?: "HUAWEI"} ${diag?.model ?: "Device"}",
                            emuiVersion = diag?.emuiVersion ?: "EMUI",
                            completedPoints = uiState.completedPointsCount,
                            hwVariants = uiState.hwVersionsInstalledCount,
                            onCreateOrEditLink = { existingId, title, targetUrl, linkType, targetTab, description, onDone ->
                                quickAppViewModel?.saveQuickLink(
                                    existingId, title, targetUrl, linkType, targetTab, description, onDone
                                )
                            },
                            onDeleteLink = { id -> quickAppViewModel?.deleteQuickLink(id) },
                            onSaveSnapshot = { model, emui, pts, hw ->
                                quickAppViewModel?.saveScanSnapshot(model, emui, pts, hw)
                            },
                            onDeleteSnapshot = { id -> quickAppViewModel?.deleteScanSnapshot(id) },
                            onReplayGuide = viewModel::startWalkthrough,
                            onShareApk = viewModel::shareAppApk,
                            onSignIn = {
                                if (!isSigningIn) {
                                    isSigningIn = true
                                    com.example.ui.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { isSigningIn = false },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isSigningIn = false }
                                    )
                                }
                            },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }

        // Dialogs & Overlays
        if (showQuickQrModal) {
            QuickAppQrModalDialog(
                language = uiState.language,
                onDismiss = { showQuickQrModal = false }
            )
        }

        if (uiState.showSetupMethodDialog) {
            SetupMethodDialog(
                strings = strings,
                onSelectAuto = {
                    viewModel.selectSetupMethodAndOpenAssistant(SetupMethod.AUTO_APPGALLERY)
                },
                onSelectOffline = {
                    viewModel.selectSetupMethodAndOpenAssistant(SetupMethod.OFFLINE_PACKAGES)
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
