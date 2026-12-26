package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class QuickLinkType(val labelAr: String, val labelEn: String) {
    WEB_INSTANT("تطبيق ويب فوري", "Instant Web App"),
    HUAWEI_QUICK("هواوي Quick App", "Huawei Quick App"),
    APP_LINK("رابط تشغيل مباشر", "Direct App Link"),
    DIRECT_APK("رابط تحميل APK مباشر", "Direct APK Link")
}

enum class QuickAppTargetTab(val labelAr: String, val labelEn: String) {
    CHECK("الفحص", "Check"),
    STEPS("الخطوات", "Steps"),
    APPS("التطبيقات", "Apps"),
    DEVICE("الجهاز", "Device"),
    DEVELOPER("المطور", "Developer")
}

sealed class CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>()
    data class Success<T>(val data: T) : CloudUiState<T>()
    data class Error(val message: String) : CloudUiState<Nothing>()
}

@Keep
@IgnoreExtraProperties
data class QuickLink(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetUrl: String = "",
    val linkType: String = QuickLinkType.WEB_INSTANT.name,
    val targetTab: String = QuickAppTargetTab.CHECK.name,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): QuickLinkType =
        enumValues<QuickLinkType>().firstOrNull { it.name == linkType } ?: QuickLinkType.WEB_INSTANT

    fun resolvedTab(): QuickAppTargetTab =
        enumValues<QuickAppTargetTab>().firstOrNull { it.name == targetTab } ?: QuickAppTargetTab.CHECK
}

@Keep
@IgnoreExtraProperties
data class ScanSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceModel: String = "",
    val emuiVersion: String = "",
    val completedPoints: Long = 0L,
    val hwVariants: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object QuickAppDefaults {
    const val HOSTED_WEB_URL = "https://ais-pre-dmy5ucr5wjroov545nu4q5-995056222956.europe-west2.run.app"
    const val HUAWEI_QUICK_URI = "hap://app/com.aistudio.masguide.hwemui/quick?tab=check"
    const val DEEP_LINK_CHECK = "awgxx://quick?tab=check"
    const val DEEP_LINK_STEPS = "awgxx://quick?tab=steps"
    const val DEEP_LINK_DEVICE = "awgxx://quick?tab=device"

    val defaultLaunchCards: List<QuickLink> = listOf(
        QuickLink(
            id = "preset_web_instant",
            title = "Aw.Gxx Quick Web",
            targetUrl = HOSTED_WEB_URL,
            linkType = QuickLinkType.WEB_INSTANT.name,
            targetTab = QuickAppTargetTab.CHECK.name,
            description = "Open immediately in browser — no store download needed"
        ),
        QuickLink(
            id = "preset_huawei_quick",
            title = "Huawei Quick App URI",
            targetUrl = HUAWEI_QUICK_URI,
            linkType = QuickLinkType.HUAWEI_QUICK.name,
            targetTab = QuickAppTargetTab.CHECK.name,
            description = "Direct hap:// launch link for EMUI / Huawei Quick App Center"
        ),
        QuickLink(
            id = "preset_deep_check",
            title = "Instant Check Deep Link",
            targetUrl = DEEP_LINK_CHECK,
            linkType = QuickLinkType.APP_LINK.name,
            targetTab = QuickAppTargetTab.CHECK.name,
            description = "Jump straight to microG & Play Store readiness check"
        ),
        QuickLink(
            id = "preset_deep_steps",
            title = "EMUI Setup Steps Link",
            targetUrl = DEEP_LINK_STEPS,
            linkType = QuickLinkType.APP_LINK.name,
            targetTab = QuickAppTargetTab.STEPS.name,
            description = "Jump straight to the ordered Huawei setup checklist"
        )
    )

    fun isValidTargetUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.length !in 5..500) return false
        return trimmed.startsWith("https://") ||
            trimmed.startsWith("http://") ||
            trimmed.startsWith("awgxx://") ||
            trimmed.startsWith("hap://")
    }
}
