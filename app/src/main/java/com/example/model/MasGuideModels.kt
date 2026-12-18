package com.example.model

enum class AppLanguage(val code: String, val labelAr: String, val labelEn: String) {
    AR("ar", "العربية", "Arabic"),
    EN("en", "English", "English")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class MainTab {
    CHECK,
    STEPS,
    APPS,
    DEVICE,
    DEVELOPER
}

enum class SetupMethod {
    AUTO_APPGALLERY,
    OFFLINE_PACKAGES
}

data class PackageStatus(
    val id: String,
    val packageName: String,
    val alternatePackageNames: List<String> = emptyList(),
    val displayNameAr: String,
    val displayNameEn: String,
    val isInstalled: Boolean = false,
    val installedPackageName: String? = null,
    val versionName: String? = null,
    val versionCode: Long = 0L,
    val isHwVariant: Boolean = false,
    val grantedPermissionsCount: Int = 0,
    val totalPermissionsCount: Int = 0,
    val isIgnoringBatteryOptimizations: Boolean = false
)

data class ReadinessPoint(
    val number: Int,
    val titleAr: String,
    val titleEn: String,
    val statusTextAr: String,
    val statusTextEn: String,
    val subTextAr: String,
    val subTextEn: String,
    val isComplete: Boolean,
    val targetPackage: String? = null
)

data class GoogleAppStatus(
    val nameAr: String,
    val nameEn: String,
    val packageName: String,
    val isInstalled: Boolean,
    val versionName: String?
)

data class DeviceDiagnostics(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val deviceName: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildDisplay: String,
    val emuiVersion: String,
    val emuiApiLevel: String,
    val isHuaweiDevice: Boolean,
    val isEmuiEnvironment: Boolean,
    val supportedAbis: String,
    val appGalleryInstalled: Boolean,
    val appGalleryVersion: String?,
    val hmsCoreInstalled: Boolean,
    val hmsCoreVersion: String?,
    val googleAccountCount: Int,
    val isAccessibilityEnabled: Boolean,
    val isBatteryOptimizationIgnoredForSelf: Boolean
)

data class WalkthroughStep(
    val index: Int,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val targetSection: String
)

data class AssistantRuntimeState(
    val isServiceEnabled: Boolean = false,
    val isRunning: Boolean = false,
    val selectedMethod: SetupMethod = SetupMethod.AUTO_APPGALLERY,
    val currentStepTitleAr: String = "في انتظار البدء",
    val currentStepTitleEn: String = "Ready to start",
    val progressStep: Int = 0,
    val totalSteps: Int = 5,
    val logs: List<String> = emptyList(),
    val statusMessageAr: String = "",
    val statusMessageEn: String = ""
)

data class UpdateCheckState(
    val isChecking: Boolean = false,
    val lastResultAr: String = "التطبيق محدّث",
    val lastResultEn: String = "App is up to date",
    val notifyOnUpdate: Boolean = false
)

data class ManualStepItem(
    val stepNumber: Int,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val actionLabelAr: String,
    val actionLabelEn: String,
    val isCompleted: Boolean,
    val actionType: ManualStepAction
)

enum class ManualStepAction {
    OPEN_APPGALLERY_MICROG_SERVICES,
    OPEN_APPGALLERY_MICROG_COMPANION,
    OPEN_MICROG_APP_INFO,
    OPEN_APPGALLERY_GBOX,
    LAUNCH_GBOX_OR_PLAY,
    OPEN_ACCOUNT_SETTINGS
}
