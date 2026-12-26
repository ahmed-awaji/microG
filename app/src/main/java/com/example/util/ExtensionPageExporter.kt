package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import java.io.File
import java.net.URI

enum class PinShortcutResult {
    REQUESTED,
    UNSUPPORTED,
    FAILED
}

object ExtensionPageExporter {

    private const val ASSET_NAME = "awgxx_extension.html"
    const val EXPORT_FILE_NAME = "Aw.Gxx-Extension.html"
    private const val CACHE_DIR_NAME = "shared_extension"
    private const val SHORTCUT_ID = "awgxx_quick_control_panel"

    fun sanitizeHttpUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 500) return null
        if (trimmed.any { it == '\n' || it == '\r' || it == '\u0000' }) return null
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (parsed.host.isNullOrBlank()) return null
        return trimmed
    }

    private fun escapeHtmlAttr(value: String): String {
        return buildString(value.length + 16) {
            for (ch in value) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
    }

    fun buildHtml(context: Context, apkDownloadUrl: String?): String {
        val template = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val safeUrl = sanitizeHttpUrl(apkDownloadUrl)
        val hiddenAttr = if (safeUrl == null) "hidden" else ""
        val hrefValue = if (safeUrl == null) "#" else escapeHtmlAttr(safeUrl)
        return template
            .replace("{{APK_CARD_HIDDEN}}", hiddenAttr)
            .replace("{{APK_DOWNLOAD_URL}}", hrefValue)
    }

    fun writeToUri(context: Context, destination: Uri, apkDownloadUrl: String?): Boolean {
        return try {
            val htmlBytes = buildHtml(context, apkDownloadUrl).toByteArray(Charsets.UTF_8)
            val stream = context.contentResolver.openOutputStream(destination) ?: return false
            stream.use { it.write(htmlBytes) }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun writeCachedFile(context: Context, apkDownloadUrl: String?): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        val file = File(dir, EXPORT_FILE_NAME)
        file.writeText(buildHtml(context, apkDownloadUrl), Charsets.UTF_8)
        return file
    }

    fun shareExtensionPage(context: Context, apkDownloadUrl: String?): Boolean {
        return try {
            val file = writeCachedFile(context, apkDownloadUrl)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, EXPORT_FILE_NAME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, EXPORT_FILE_NAME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun previewExtensionPage(context: Context, apkDownloadUrl: String?): Boolean {
        return try {
            val file = writeCachedFile(context, apkDownloadUrl)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, EXPORT_FILE_NAME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun pinQuickControlShortcut(context: Context, isArabic: Boolean): PinShortcutResult {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                return PinShortcutResult.UNSUPPORTED
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("awgxx://quick?tab=check")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
                .setShortLabel(if (isArabic) "لوحة Aw.Gxx" else "Aw.Gxx Panel")
                .setLongLabel(if (isArabic) "تحكم وإعداد Aw.Gxx السريع" else "Aw.Gxx Quick Control Panel")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) PinShortcutResult.REQUESTED else PinShortcutResult.UNSUPPORTED
        } catch (_: Exception) {
            PinShortcutResult.FAILED
        }
    }
}
