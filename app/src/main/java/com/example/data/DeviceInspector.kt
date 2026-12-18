package com.example.data

import android.accessibilityservice.AccessibilityServiceInfo
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.FileProvider
import com.example.accessibility.MasGuideAccessibilityService
import com.example.model.DeviceDiagnostics
import com.example.model.GoogleAppStatus
import com.example.model.PackageStatus
import java.io.File

object KnownPackages {
    const val HUAWEI_APPGALLERY = "com.huawei.appmarket"
    const val HMS_CORE = "com.huawei.hwid"

    val MICROG_SERVICES_CANDIDATES = listOf(
        "com.mgoogle.android.gms",
        "com.google.android.gms",
        "com.huawei.hms.microg"
    )

    val MICROG_COMPANION_CANDIDATES = listOf(
        "com.mgoogle.android.gsf",
        "com.google.android.gsf",
        "org.microg.gms.droidguard"
    )

    val GBOX_CANDIDATES = listOf(
        "com.gbox.android"
    )

    val PLAY_STORE_CANDIDATES = listOf(
        "com.android.vending"
    )

    val GOOGLE_APPS = listOf(
        Triple("متجر قوقل بلاي", "Google Play Store", "com.android.vending"),
        Triple("يوتيوب", "YouTube", "com.google.android.youtube"),
        Triple("جيميل", "Gmail", "com.google.android.gm"),
        Triple("خرائط قوقل", "Google Maps", "com.google.android.apps.maps"),
        Triple("متصفح كروم", "Google Chrome", "com.android.chrome"),
        Triple("قوقل درايف", "Google Drive", "com.google.android.apps.docs"),
        Triple("صور قوقل", "Google Photos", "com.google.android.apps.photos")
    )
}

class DeviceInspector(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun inspectCorePackages(): List<PackageStatus> {
        val microGServices = inspectCandidateGroup(
            id = "microg_services",
            candidates = KnownPackages.MICROG_SERVICES_CANDIDATES,
            displayNameAr = "خدمات المايكرو جي",
            displayNameEn = "microG Services"
        )
        val microGCompanion = inspectCandidateGroup(
            id = "microg_companion",
            candidates = KnownPackages.MICROG_COMPANION_CANDIDATES,
            displayNameAr = "مرافق المايكرو جي",
            displayNameEn = "microG Companion"
        )
        val gbox = inspectCandidateGroup(
            id = "gbox",
            candidates = KnownPackages.GBOX_CANDIDATES,
            displayNameAr = "جي بوكس (GBox)",
            displayNameEn = "GBox"
        )
        val playStore = inspectCandidateGroup(
            id = "play_store",
            candidates = KnownPackages.PLAY_STORE_CANDIDATES,
            displayNameAr = "متجر قوقل",
            displayNameEn = "Google Play Store"
        )
        return listOf(microGServices, microGCompanion, gbox, playStore)
    }

    fun inspectGoogleApps(): List<GoogleAppStatus> {
        return KnownPackages.GOOGLE_APPS.map { (nameAr, nameEn, pkg) ->
            val info = getPackageInfoOrNull(pkg)
            GoogleAppStatus(
                nameAr = nameAr,
                nameEn = nameEn,
                packageName = pkg,
                isInstalled = info != null,
                versionName = info?.versionName
            )
        }
    }

    fun inspectDeviceDiagnostics(): DeviceDiagnostics {
        val emuiVersion = readSystemProperty("ro.build.version.emui")
        val emuiApiLevel = readSystemProperty("ro.build.hw_emui_api_level")
        val harmonyVersion = readSystemProperty("hw_sc.build.platform.version")
        val resolvedEmui = when {
            emuiVersion.isNotBlank() -> emuiVersion
            harmonyVersion.isNotBlank() -> "HarmonyOS / EMUI $harmonyVersion"
            else -> "Android ${Build.VERSION.RELEASE}"
        }

        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val isHuawei = manufacturer.equals("HUAWEI", ignoreCase = true) ||
            brand.equals("HUAWEI", ignoreCase = true) ||
            emuiVersion.isNotBlank()

        val appGalleryInfo = getPackageInfoOrNull(KnownPackages.HUAWEI_APPGALLERY)
        val hmsInfo = getPackageInfoOrNull(KnownPackages.HMS_CORE)

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "N/A"
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } else {
            true
        }

        return DeviceDiagnostics(
            manufacturer = manufacturer.ifBlank { "Unknown" },
            model = Build.MODEL.orEmpty().ifBlank { "Unknown" },
            brand = brand.ifBlank { "Unknown" },
            deviceName = Build.DEVICE.orEmpty().ifBlank { "Unknown" },
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = securityPatch,
            buildDisplay = Build.DISPLAY.orEmpty(),
            emuiVersion = resolvedEmui,
            emuiApiLevel = emuiApiLevel.ifBlank { "-" },
            isHuaweiDevice = isHuawei,
            isEmuiEnvironment = emuiVersion.isNotBlank() || isHuawei,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            appGalleryInstalled = appGalleryInfo != null,
            appGalleryVersion = appGalleryInfo?.versionName,
            hmsCoreInstalled = hmsInfo != null,
            hmsCoreVersion = hmsInfo?.versionName,
            googleAccountCount = countGoogleAccounts(),
            isAccessibilityEnabled = isAccessibilityServiceEnabled(),
            isBatteryOptimizationIgnoredForSelf = ignoringBattery
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val expectedComponent = ComponentName(context, MasGuideAccessibilityService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        if (enabledServices.any {
                it.resolveInfo?.serviceInfo?.let { si ->
                    si.packageName == expectedComponent.packageName &&
                        si.name == expectedComponent.className
                } == true
            }
        ) {
            return true
        }
        val enabledSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledSetting.contains(expectedComponent.flattenToString()) ||
            enabledSetting.contains(expectedComponent.flattenToShortString())
    }

    private fun countGoogleAccounts(): Int {
        return try {
            val am = AccountManager.get(context)
            am.getAccountsByType("com.google").size
        } catch (_: SecurityException) {
            0
        } catch (_: Exception) {
            0
        }
    }

    private fun inspectCandidateGroup(
        id: String,
        candidates: List<String>,
        displayNameAr: String,
        displayNameEn: String
    ): PackageStatus {
        for (pkg in candidates) {
            val info = getPackageInfoWithPermissionsOrNull(pkg)
            if (info != null) {
                val versionName = info.versionName.orEmpty()
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
                val requested = info.requestedPermissions ?: emptyArray()
                val flags = info.requestedPermissionsFlags ?: IntArray(0)
                var granted = 0
                for (i in requested.indices) {
                    if (i < flags.size &&
                        (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                    ) {
                        granted++
                    }
                }
                val isHw = versionName.contains("-hw", ignoreCase = true) ||
                    pkg.startsWith("com.mgoogle") ||
                    pkg.contains("huawei", ignoreCase = true)
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    powerManager?.isIgnoringBatteryOptimizations(pkg) ?: false
                } else {
                    true
                }

                return PackageStatus(
                    id = id,
                    packageName = candidates.first(),
                    alternatePackageNames = candidates,
                    displayNameAr = displayNameAr,
                    displayNameEn = displayNameEn,
                    isInstalled = true,
                    installedPackageName = pkg,
                    versionName = versionName.ifBlank { "1.0" },
                    versionCode = versionCode,
                    isHwVariant = isHw,
                    grantedPermissionsCount = granted,
                    totalPermissionsCount = requested.size,
                    isIgnoringBatteryOptimizations = ignoringBattery
                )
            }
        }
        return PackageStatus(
            id = id,
            packageName = candidates.first(),
            alternatePackageNames = candidates,
            displayNameAr = displayNameAr,
            displayNameEn = displayNameEn,
            isInstalled = false
        )
    }

    private fun getPackageInfoOrNull(packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun getPackageInfoWithPermissionsOrNull(packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String).orEmpty().trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun openAccessibilitySettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfoSettings(packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openBatteryOptimizationSettings(): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAddGoogleAccountSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SYNC_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openAppGallerySearch(query: String): Boolean {
        val searchUris = listOf(
            Uri.parse("appmarket://search?q=${Uri.encode(query)}"),
            Uri.parse("market://search?q=${Uri.encode(query)}"),
            Uri.parse("https://appgallery.huawei.com/search/${Uri.encode(query)}")
        )
        for (uri in searchUris) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (uri.scheme == "appmarket" && getPackageInfoOrNull(KnownPackages.HUAWEI_APPGALLERY) != null) {
                    intent.setPackage(KnownPackages.HUAWEI_APPGALLERY)
                }
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Try next fallback
            }
        }
        return false
    }

    fun launchInstalledApp(packageName: String): Boolean {
        return try {
            val intent = pm.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareApk(chooserTitle: String): Boolean {
        return try {
            val sourceApk = File(context.applicationInfo.sourceDir)
            val cacheSubDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
            val destApk = File(cacheSubDir, "Aw.Gxx.apk")
            sourceApk.copyTo(destApk, overwrite = true)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destApk
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
