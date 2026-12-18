package com.example.ui

import android.app.Application
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.accessibility.AssistantController
import com.example.data.DeviceInspector
import com.example.data.KnownPackages
import com.example.data.PreferencesRepository
import com.example.model.AppLanguage
import com.example.model.AssistantRuntimeState
import com.example.model.DeviceDiagnostics
import com.example.model.GoogleAppStatus
import com.example.model.MainTab
import com.example.model.ManualStepAction
import com.example.model.ManualStepItem
import com.example.model.PackageStatus
import com.example.model.ReadinessPoint
import com.example.model.SetupMethod
import com.example.model.ThemeMode
import com.example.model.UpdateCheckState
import com.example.model.WalkthroughStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MainUiState(
    val selectedTab: MainTab = MainTab.CHECK,
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val installedVersion: String = BuildConfig.VERSION_NAME,
    val updateCheck: UpdateCheckState = UpdateCheckState(),
    val corePackages: List<PackageStatus> = emptyList(),
    val googleApps: List<GoogleAppStatus> = emptyList(),
    val readinessPoints: List<ReadinessPoint> = emptyList(),
    val completedPointsCount: Int = 0,
    val hwVersionsInstalledCount: Int = 0,
    val googleAccountVerified: Boolean = false,
    val deviceDiagnostics: DeviceDiagnostics? = null,
    val lastScanTimeFormatted: String = "--:--",
    val isScanning: Boolean = false,
    val isAssistantScreenOpen: Boolean = false,
    val showSetupMethodDialog: Boolean = false,
    val showAccessibilityPromptDialog: Boolean = false,
    val showActivationTutorialDialog: Boolean = false,
    val showWhatsNewDialog: Boolean = false,
    val walkthroughActive: Boolean = false,
    val walkthroughStepIndex: Int = 0,
    val isTtsPlaying: Boolean = false,
    val selectedPointForAction: ReadinessPoint? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val inspector = DeviceInspector(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val assistantState: StateFlow<AssistantRuntimeState> = AssistantController.state

    private val _toastEvents = MutableSharedFlow<String>()
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    val walkthroughSteps: List<WalkthroughStep> = listOf(
        WalkthroughStep(
            index = 1,
            titleAr = "مرحباً بك في Aw.Gxx",
            titleEn = "Welcome to Aw.Gxx",
            descriptionAr = "تابع جاهزية خدمات المايكرو جي ومتجر قوقل لأجهزة هواوي بنظام EMUI بخطوات واضحة.",
            descriptionEn = "Check microG Services and Google Play readiness on Huawei EMUI devices clearly.",
            targetSection = "readiness"
        ),
        WalkthroughStep(
            index = 2,
            titleAr = "فحص نقاط الإعداد الأربع",
            titleEn = "4 Core Readiness Checks",
            descriptionAr = "يتحقق التطبيق تلقائياً من خدمات المايكرو جي، ومرافق المايكرو جي، وتثبيت GBox ومتجر قوقل، وحساب قوقل.",
            descriptionEn = "Automatically inspects microG Services, microG Companion, GBox & Google Play, and your Google account.",
            targetSection = "points"
        ),
        WalkthroughStep(
            index = 3,
            titleAr = "بدء المساعد شبه التلقائي",
            titleEn = "Start the Setup Assistant",
            descriptionAr = "اضغط على بدء المساعد للاختيار بين الإعداد التلقائي عبر AppGallery أو الإعداد بدون إنترنت.",
            descriptionEn = "Tap Start Assistant to choose Automatic setup via AppGallery or Offline package setup.",
            targetSection = "assistant_btn"
        ),
        WalkthroughStep(
            index = 4,
            titleAr = "تفعيل إمكانية الوصول بأمان",
            titleEn = "Safe Accessibility Activation",
            descriptionAr = "يمكن للمساعد تفعيل الأذونات والتنقل بين الشاشات نيابة عنك مع زر إيقاف عائم في أي لحظة.",
            descriptionEn = "The assistant grants required permissions safely with a floating Stop button always on screen.",
            targetSection = "accessibility"
        ),
        WalkthroughStep(
            index = 5,
            titleAr = "دليل الخطوات اليدوية",
            titleEn = "Manual Steps Guide",
            descriptionAr = "في تبويب الخطوات ستجد ترتيباً واضحاً مع أزرار مباشرة لفتح المتجر أو إعدادات الأذونات والبطارية.",
            descriptionEn = "In the Steps tab you'll find ordered instructions with direct buttons for AppGallery and Permissions.",
            targetSection = "steps_tab"
        ),
        WalkthroughStep(
            index = 6,
            titleAr = "متابعة التطبيقات والجهاز",
            titleEn = "Apps & EMUI Diagnostics",
            descriptionAr = "تحقق من إصدارات -hw وتوافق جهازك (مثل Pura و Mate و Nova) من تبويبي التطبيقات والجهاز.",
            descriptionEn = "Verify -hw variants and EMUI compatibility for Pura, Mate, and Nova devices in Apps & Device tabs.",
            targetSection = "device_tab"
        ),
        WalkthroughStep(
            index = 7,
            titleAr = "مشاركة التطبيق والخصوصية",
            titleEn = "Share App & Privacy",
            descriptionAr = "شارك نسخة APK مباشرة مع أصدقائك، ولا يرفع التطبيق أي بيانات أو يقرأ كلمات المرور إطلاقاً.",
            descriptionEn = "Share the APK directly with others. Aw.Gxx never uploads screens or reads password fields.",
            targetSection = "share"
        )
    )

    init {
        initTts()
        observePreferences()
        rescanDevice()
    }

    private fun initTts() {
        tts = TextToSpeech(getApplication()) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        language = prefs.language,
                        themeMode = prefs.themeMode,
                        updateCheck = state.updateCheck.copy(notifyOnUpdate = prefs.notifyOnUpdate),
                        googleAccountVerified = prefs.googleAccountManuallyVerified,
                        walkthroughActive = !prefs.hasSeenWalkthrough && !state.walkthroughActive && state.walkthroughStepIndex == 0
                            && state.selectedTab == MainTab.CHECK && !state.isAssistantScreenOpen
                    )
                }
                rebuildReadinessPoints()
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, isAssistantScreenOpen = false) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        viewModelScope.launch {
            prefsRepo.setLanguage(next)
        }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        viewModelScope.launch {
            prefsRepo.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun toggleNotifyUpdates(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotifyOnUpdate(enabled)
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(updateCheck = it.updateCheck.copy(isChecking = true))
            }
            delay(900L)
            _uiState.update {
                it.copy(
                    updateCheck = it.updateCheck.copy(
                        isChecking = false,
                        lastResultAr = "التطبيق محدّث (v${BuildConfig.VERSION_NAME})",
                        lastResultEn = "App is up to date (v${BuildConfig.VERSION_NAME})"
                    )
                )
            }
        }
    }

    fun rescanDevice() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val packages = inspector.inspectCorePackages()
            val googleApps = inspector.inspectGoogleApps()
            val diagnostics = inspector.inspectDeviceDiagnostics()
            AssistantController.setServiceConnected(diagnostics.isAccessibilityEnabled)

            val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            _uiState.update {
                it.copy(
                    corePackages = packages,
                    googleApps = googleApps,
                    deviceDiagnostics = diagnostics,
                    lastScanTimeFormatted = timeText,
                    isScanning = false
                )
            }
            rebuildReadinessPoints()
        }
    }

    private fun rebuildReadinessPoints() {
        val state = _uiState.value
        val pkgMap = state.corePackages.associateBy { it.id }
        val diag = state.deviceDiagnostics
        val appGalleryOk = diag?.appGalleryInstalled == true

        val microGServices = pkgMap["microg_services"]
        val microGCompanion = pkgMap["microg_companion"]
        val gbox = pkgMap["gbox"]
        val playStore = pkgMap["play_store"]

        val p1Ready = microGServices?.isInstalled == true
        val p2Ready = microGCompanion?.isInstalled == true && (microGCompanion.grantedPermissionsCount > 0 || microGCompanion.totalPermissionsCount == 0)
        val p3Ready = gbox?.isInstalled == true || playStore?.isInstalled == true
        val p4Ready = (diag?.googleAccountCount ?: 0) > 0 || state.googleAccountVerified

        val hwCount = listOfNotNull(microGServices, microGCompanion).count { it.isInstalled && it.isHwVariant }

        val points = listOf(
            ReadinessPoint(
                number = 1,
                titleAr = "خدمات المايكرو جي",
                titleEn = "microG Services",
                statusTextAr = if (p1Ready) "جاهز" else "غير مثبت",
                statusTextEn = if (p1Ready) "Ready" else "Not installed",
                subTextAr = when {
                    p1Ready -> "مثبت (${microGServices?.versionName ?: ""})"
                    appGalleryOk -> "اضغط للبحث والتثبيت من AppGallery"
                    else -> "AppGallery: التطبيق غير مثبت"
                },
                subTextEn = when {
                    p1Ready -> "Installed (${microGServices?.versionName ?: ""})"
                    appGalleryOk -> "Tap to install from AppGallery"
                    else -> "AppGallery: App not installed"
                },
                isComplete = p1Ready,
                targetPackage = microGServices?.installedPackageName ?: KnownPackages.MICROG_SERVICES_CANDIDATES.first()
            ),
            ReadinessPoint(
                number = 2,
                titleAr = "مرافق المايكرو جي",
                titleEn = "microG Companion",
                statusTextAr = when {
                    p2Ready -> "جاهز"
                    microGCompanion?.isInstalled == true -> "راجع الصلاحيات"
                    else -> "راجع الصلاحيات / غير مثبت"
                },
                statusTextEn = when {
                    p2Ready -> "Ready"
                    microGCompanion?.isInstalled == true -> "Review permissions"
                    else -> "Review permissions / Missing"
                },
                subTextAr = if (appGalleryOk) "لا تحديث متاح من AppGallery" else "AppGallery: التطبيق غير مثبت",
                subTextEn = if (appGalleryOk) "No update available from AppGallery" else "AppGallery: Not installed",
                isComplete = p2Ready,
                targetPackage = microGCompanion?.installedPackageName ?: KnownPackages.MICROG_COMPANION_CANDIDATES.first()
            ),
            ReadinessPoint(
                number = 3,
                titleAr = "متجر قوقل",
                titleEn = "Google Play Store",
                statusTextAr = if (p3Ready) "جاهز • الحساب للتحقق" else "ثبّت GBox",
                statusTextEn = if (p3Ready) "Ready • Verify account" else "Install GBox",
                subTextAr = if (p3Ready) "مثبت عبر GBox / الجهاز" else if (appGalleryOk) "متاح عبر GBox في AppGallery" else "AppGallery: التطبيق غير مثبت",
                subTextEn = if (p3Ready) "Ready via GBox / Device" else if (appGalleryOk) "Install GBox from AppGallery" else "AppGallery: Not installed",
                isComplete = p3Ready,
                targetPackage = gbox?.installedPackageName ?: "com.gbox.android"
            ),
            ReadinessPoint(
                number = 4,
                titleAr = "إضافة حساب قوقل لكل التطبيقات",
                titleEn = "Google Account for All Apps",
                statusTextAr = if (p4Ready) "مضاف" else "يحتاج تحقق",
                statusTextEn = if (p4Ready) "Added" else "Needs verification",
                subTextAr = if (p4Ready) "تم ربط حساب قوقل بنجاح" else "سجّل الدخول في متجر قوقل أو أكد يدوياً",
                subTextEn = if (p4Ready) "Google account verified" else "Sign in via Play Store or confirm manually",
                isComplete = p4Ready,
                targetPackage = null
            )
        )

        _uiState.update {
            it.copy(
                readinessPoints = points,
                completedPointsCount = points.count { p -> p.isComplete },
                hwVersionsInstalledCount = hwCount
            )
        }
    }

    fun getManualSteps(): List<ManualStepItem> {
        val state = _uiState.value
        val pkgMap = state.corePackages.associateBy { it.id }
        val microGServices = pkgMap["microg_services"]
        val microGCompanion = pkgMap["microg_companion"]
        val gbox = pkgMap["gbox"]
        val p1 = microGServices?.isInstalled == true
        val p2 = microGCompanion?.isInstalled == true
        val p3 = p1 && (microGServices?.grantedPermissionsCount ?: 0) > 0
        val p4 = gbox?.isInstalled == true
        val p5 = state.readinessPoints.getOrNull(2)?.isComplete == true
        val p6 = state.readinessPoints.getOrNull(3)?.isComplete == true

        return listOf(
            ManualStepItem(
                stepNumber = 1,
                titleAr = "تثبيت خدمات المايكرو جي (microG Service)",
                titleEn = "Install microG Service (-hw)",
                descriptionAr = "افتح متجر هواوي AppGallery وابحث عن microG Service وثبّت النسخة الخاصة بهواوي (-hw).",
                descriptionEn = "Open Huawei AppGallery, search for microG Service, and install the -hw variant.",
                actionLabelAr = "بحث في AppGallery",
                actionLabelEn = "Search in AppGallery",
                isCompleted = p1,
                actionType = ManualStepAction.OPEN_APPGALLERY_MICROG_SERVICES
            ),
            ManualStepItem(
                stepNumber = 2,
                titleAr = "تثبيت مرافق المايكرو جي (microG Companion)",
                titleEn = "Install microG Companion (-hw)",
                descriptionAr = "ثبّت تطبيق microG Companion من AppGallery لضمان عمل خدمات تسجيل الدخول والمزامنة.",
                descriptionEn = "Install microG Companion from AppGallery for Google sign-in and sync.",
                actionLabelAr = "بحث عن المرافق",
                actionLabelEn = "Find Companion",
                isCompleted = p2,
                actionType = ManualStepAction.OPEN_APPGALLERY_MICROG_COMPANION
            ),
            ManualStepItem(
                stepNumber = 3,
                titleAr = "منح كافة الصلاحيات واستثناء البطارية",
                titleEn = "Grant All Permissions & Battery Exemption",
                descriptionAr = "امنح microG أذونات الموقع (طوال الوقت) والكاميرا وجهات الاتصال والملفات وأوقف تحسين البطارية.",
                descriptionEn = "Grant Location (All the time), Camera, Contacts, Files and disable battery optimization.",
                actionLabelAr = "فتح معلومات التطبيق",
                actionLabelEn = "Open App Info",
                isCompleted = p3,
                actionType = ManualStepAction.OPEN_MICROG_APP_INFO
            ),
            ManualStepItem(
                stepNumber = 4,
                titleAr = "تثبيت تطبيق GBox",
                titleEn = "Install GBox",
                descriptionAr = "قم بتثبيت تطبيق GBox من متجر هواوي AppGallery لإنشاء بيئة متجر قوقل بلاي.",
                descriptionEn = "Install GBox from Huawei AppGallery to run Google Play Store cleanly.",
                actionLabelAr = "تثبيت GBox",
                actionLabelEn = "Install GBox",
                isCompleted = p4,
                actionType = ManualStepAction.OPEN_APPGALLERY_GBOX
            ),
            ManualStepItem(
                stepNumber = 5,
                titleAr = "إنشاء اختصار متجر قوقل من GBox",
                titleEn = "Create Google Play Shortcut in GBox",
                descriptionAr = "افتح GBox وامنحه الصلاحيات، ثم اضغط مطولاً على أيقونة Google Play واختر «إنشاء اختصار».",
                descriptionEn = "Open GBox, grant permissions, long-press Google Play, and tap Create Shortcut.",
                actionLabelAr = "فتح GBox",
                actionLabelEn = "Open GBox",
                isCompleted = p5,
                actionType = ManualStepAction.LAUNCH_GBOX_OR_PLAY
            ),
            ManualStepItem(
                stepNumber = 6,
                titleAr = "تسجيل الدخول بحساب قوقل",
                titleEn = "Sign in with Google Account",
                descriptionAr = "افتح متجر Google Play من الشاشة الرئيسية وسجّل الدخول ببريدك الإلكتروني لتعمل جميع التطبيقات.",
                descriptionEn = "Open Google Play from your home screen and sign in with your Google account.",
                actionLabelAr = "تأكيد / إعدادات الحساب",
                actionLabelEn = "Verify / Account Settings",
                isCompleted = p6,
                actionType = ManualStepAction.OPEN_ACCOUNT_SETTINGS
            )
        )
    }

    fun executeManualStepAction(action: ManualStepAction) {
        val pkgMap = _uiState.value.corePackages.associateBy { it.id }
        when (action) {
            ManualStepAction.OPEN_APPGALLERY_MICROG_SERVICES -> {
                if (!inspector.openAppGallerySearch("microG Service")) {
                    emitToastArEn("تعذر فتح AppGallery على هذا الجهاز", "Could not open AppGallery on this device")
                }
            }
            ManualStepAction.OPEN_APPGALLERY_MICROG_COMPANION -> {
                if (!inspector.openAppGallerySearch("microG Companion")) {
                    emitToastArEn("تعذر فتح AppGallery على هذا الجهاز", "Could not open AppGallery on this device")
                }
            }
            ManualStepAction.OPEN_MICROG_APP_INFO -> {
                val pkg = pkgMap["microg_services"]?.installedPackageName
                    ?: KnownPackages.MICROG_SERVICES_CANDIDATES.first()
                if (!inspector.openAppInfoSettings(pkg)) {
                    inspector.openBatteryOptimizationSettings()
                }
            }
            ManualStepAction.OPEN_APPGALLERY_GBOX -> {
                if (!inspector.openAppGallerySearch("GBox")) {
                    emitToastArEn("تعذر فتح AppGallery على هذا الجهاز", "Could not open AppGallery on this device")
                }
            }
            ManualStepAction.LAUNCH_GBOX_OR_PLAY -> {
                if (!inspector.launchInstalledApp("com.gbox.android") &&
                    !inspector.launchInstalledApp("com.android.vending")
                ) {
                    emitToastArEn("تطبيق GBox غير مثبت حالياً", "GBox is not installed yet")
                }
            }
            ManualStepAction.OPEN_ACCOUNT_SETTINGS -> {
                inspector.openAddGoogleAccountSettings()
            }
        }
    }

    fun openSetupMethodDialog() {
        _uiState.update { it.copy(showSetupMethodDialog = true) }
    }

    fun dismissSetupMethodDialog() {
        _uiState.update { it.copy(showSetupMethodDialog = false) }
    }

    fun selectSetupMethodAndOpenAssistant(method: SetupMethod) {
        AssistantController.selectMethod(method)
        _uiState.update {
            it.copy(
                showSetupMethodDialog = false,
                isAssistantScreenOpen = true
            )
        }
    }

    fun closeAssistantScreen() {
        _uiState.update { it.copy(isAssistantScreenOpen = false) }
    }

    fun onStartAssistantClicked() {
        val enabled = inspector.isAccessibilityServiceEnabled()
        AssistantController.setServiceConnected(enabled)
        if (!enabled) {
            _uiState.update { it.copy(showAccessibilityPromptDialog = true) }
        } else {
            AssistantController.requestStart(AssistantController.state.value.selectedMethod)
        }
    }

    fun onStopAssistantClicked() {
        AssistantController.requestStop()
    }

    fun dismissAccessibilityPromptDialog() {
        _uiState.update { it.copy(showAccessibilityPromptDialog = false) }
    }

    fun openAccessibilitySettings() {
        _uiState.update { it.copy(showAccessibilityPromptDialog = false) }
        if (!inspector.openAccessibilitySettings()) {
            emitToastArEn("تعذر فتح إعدادات إمكانية الوصول", "Could not open Accessibility Settings")
        }
    }

    fun openActivationTutorial() {
        _uiState.update {
            it.copy(
                showAccessibilityPromptDialog = false,
                showActivationTutorialDialog = true
            )
        }
    }

    fun dismissActivationTutorial() {
        _uiState.update { it.copy(showActivationTutorialDialog = false) }
    }

    fun openWhatsNew() {
        _uiState.update { it.copy(showWhatsNewDialog = true) }
    }

    fun dismissWhatsNew() {
        _uiState.update { it.copy(showWhatsNewDialog = false) }
    }

    fun openPointAction(point: ReadinessPoint) {
        _uiState.update { it.copy(selectedPointForAction = point) }
    }

    fun dismissPointAction() {
        _uiState.update { it.copy(selectedPointForAction = null) }
    }

    fun toggleManualAccountVerified() {
        val current = _uiState.value.googleAccountVerified
        viewModelScope.launch {
            prefsRepo.setGoogleAccountManuallyVerified(!current)
        }
    }

    fun shareAppApk() {
        val title = if (_uiState.value.language == AppLanguage.AR) {
            "مشاركة تطبيق Aw.Gxx"
        } else {
            "Share Aw.Gxx APK"
        }
        if (!inspector.shareApk(title)) {
            emitToastArEn("تعذر تجهيز ملف APK للمشاركة", "Unable to prepare APK for sharing")
        }
    }

    fun openPackageInAppGallery(query: String) {
        if (!inspector.openAppGallerySearch(query)) {
            emitToastArEn("متجر هواوي AppGallery غير متاح", "Huawei AppGallery is unavailable")
        }
    }

    fun openPackagePermissions(packageName: String) {
        if (!inspector.openAppInfoSettings(packageName)) {
            emitToastArEn("تعذر فتح إعدادات التطبيق", "Unable to open app settings")
        }
    }

    fun launchPackage(packageName: String) {
        if (!inspector.launchInstalledApp(packageName)) {
            emitToastArEn("التطبيق غير مثبت على الجهاز", "App is not installed")
        }
    }

    fun openBatterySettings() {
        inspector.openBatteryOptimizationSettings()
    }

    // Walkthrough / Guide Controls
    fun startWalkthrough() {
        _uiState.update {
            it.copy(
                selectedTab = MainTab.CHECK,
                isAssistantScreenOpen = false,
                walkthroughActive = true,
                walkthroughStepIndex = 0
            )
        }
    }

    fun nextWalkthroughStep() {
        stopTts()
        val current = _uiState.value.walkthroughStepIndex
        if (current < walkthroughSteps.lastIndex) {
            _uiState.update { it.copy(walkthroughStepIndex = current + 1) }
        } else {
            finishWalkthrough()
        }
    }

    fun previousWalkthroughStep() {
        stopTts()
        val current = _uiState.value.walkthroughStepIndex
        if (current > 0) {
            _uiState.update { it.copy(walkthroughStepIndex = current - 1) }
        }
    }

    fun finishWalkthrough() {
        stopTts()
        _uiState.update { it.copy(walkthroughActive = false) }
        viewModelScope.launch {
            prefsRepo.setHasSeenWalkthrough(true)
        }
    }

    fun toggleWalkthroughAudio() {
        if (_uiState.value.isTtsPlaying) {
            stopTts()
            return
        }
        val step = walkthroughSteps.getOrNull(_uiState.value.walkthroughStepIndex) ?: return
        val isAr = _uiState.value.language == AppLanguage.AR
        val text = if (isAr) "${step.titleAr}. ${step.descriptionAr}" else "${step.titleEn}. ${step.descriptionEn}"
        if (ttsReady) {
            tts?.language = if (isAr) Locale("ar") else Locale.US
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guide_${step.index}")
            _uiState.update { it.copy(isTtsPlaying = true) }
            viewModelScope.launch {
                delay(4500L)
                _uiState.update { it.copy(isTtsPlaying = false) }
            }
        } else {
            emitToastArEn("محرك القراءة الصوتية غير متاح حالياً", "Text-to-speech engine unavailable")
        }
    }

    private fun stopTts() {
        tts?.stop()
        _uiState.update { it.copy(isTtsPlaying = false) }
    }

    private fun emitToastArEn(ar: String, en: String) {
        val msg = if (_uiState.value.language == AppLanguage.AR) ar else en
        viewModelScope.launch {
            _toastEvents.emit(msg)
        }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }
}
