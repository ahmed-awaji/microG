package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppLanguage
import com.example.util.ExtensionPageExporter
import com.example.util.PinShortcutResult
import com.example.util.QrCodeEncoder

@Composable
fun ExtensionPageCard(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR
    val context = LocalContext.current

    var apkUrlInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var qrPreviewUrl by remember { mutableStateOf<String?>(null) }

    val validatedUrl = remember(apkUrlInput) {
        if (apkUrlInput.isBlank()) null else ExtensionPageExporter.sanitizeHttpUrl(apkUrlInput)
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = ExtensionPageExporter.writeToUri(
            context = context,
            destination = uri,
            apkDownloadUrl = validatedUrl
        )
        Toast.makeText(
            context,
            if (ok) {
                if (isAr) "تم حفظ Aw.Gxx-Extension.html على جهازك" else "Saved Aw.Gxx-Extension.html to device"
            } else {
                if (isAr) "تعذر حفظ الملف" else "Could not save file"
            },
            Toast.LENGTH_SHORT
        ).show()
    }

    fun ensureValidOrClearError(): Boolean {
        if (apkUrlInput.isBlank()) {
            urlError = null
            return true
        }
        val safe = ExtensionPageExporter.sanitizeHttpUrl(apkUrlInput)
        return if (safe != null) {
            urlError = null
            true
        } else {
            urlError = if (isAr) {
                "أدخل رابطاً صحيحاً يبدأ بـ https:// أو http://"
            } else {
                "Enter a valid https:// or http:// URL"
            }
            false
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("extension_page_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isAr) "صفحة الإكستنشن للموبايل (.html)" else "Mobile Page Extension (.html)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (isAr) {
                    "نزّل صفحة Aw.Gxx-Extension.html على جهازك أو شاركها لفتح اختصارات الإعداد و AppGallery وتطبيق Aw.Gxx مباشرةً. للتحكم الكامل ومساعد إمكانية الوصول، يعمل الفحص والأتمتة داخل تطبيق Aw.Gxx لأن المتصفحات تمنع صفحات الويب من تعديل إعدادات النظام."
                } else {
                    "Download or share Aw.Gxx-Extension.html to launch setup shortcuts, AppGallery, and Aw.Gxx directly. Full system inspection and Accessibility automation run inside the Aw.Gxx app due to browser security limits."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = apkUrlInput,
                onValueChange = {
                    apkUrlInput = it.take(500)
                    if (urlError != null) urlError = null
                },
                label = {
                    Text(
                        if (isAr) "رابط تنزيل APK مباشر (اختياري)" else "Direct APK download URL (optional)"
                    )
                },
                placeholder = { Text("https://.../Aw.Gxx.apk") },
                isError = urlError != null,
                supportingText = urlError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extension_apk_url_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (ensureValidOrClearError()) {
                            createDocumentLauncher.launch(ExtensionPageExporter.EXPORT_FILE_NAME)
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("extension_save_html_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isAr) "حفظ .html" else "Save .html")
                }

                OutlinedButton(
                    onClick = {
                        if (ensureValidOrClearError()) {
                            val ok = ExtensionPageExporter.shareExtensionPage(context, validatedUrl)
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    if (isAr) "تعذرت مشاركة الملف" else "Could not share file",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("extension_share_html_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isAr) "مشاركة" else "Share")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (ensureValidOrClearError()) {
                            val ok = ExtensionPageExporter.previewExtensionPage(context, validatedUrl)
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    if (isAr) "لا يوجد متصفح متاح لفتح الصفحة" else "No browser available to open page",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("extension_preview_html_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isAr) "معاينة" else "Preview")
                }

                OutlinedButton(
                    onClick = {
                        val result = ExtensionPageExporter.pinQuickControlShortcut(context, isAr)
                        val message = when (result) {
                            PinShortcutResult.REQUESTED ->
                                if (isAr) "تم إرسال طلب إضافة الاختصار للشاشة الرئيسية" else "Home screen shortcut requested"
                            PinShortcutResult.UNSUPPORTED ->
                                if (isAr) "مشغل الواجهة الحالي لا يدعم تثبيت الاختصار تلقائياً" else "Current launcher does not support pinned shortcuts"
                            PinShortcutResult.FAILED ->
                                if (isAr) "تعذر إنشاء الاختصار" else "Could not create shortcut"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("extension_pin_shortcut_button")
                ) {
                    Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isAr) "اختصار الشاشة" else "Pin Shortcut")
                }
            }

            if (apkUrlInput.isNotBlank()) {
                Button(
                    onClick = {
                        if (ensureValidOrClearError() && validatedUrl != null) {
                            qrPreviewUrl = validatedUrl
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("extension_apk_qr_button")
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isAr) "إنشاء QR لتنزيل APK (بدون تسجيل دخول)" else "Generate APK Download QR (Offline)"
                    )
                }
            }
        }
    }

    qrPreviewUrl?.let { targetUrl ->
        Dialog(onDismissRequest = { qrPreviewUrl = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "QR تنزيل Aw.Gxx" else "Aw.Gxx Download QR",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { qrPreviewUrl = null }) {
                            Icon(Icons.Filled.Close, contentDescription = if (isAr) "إغلاق" else "Close")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        RealQrCodeImage(
                            content = targetUrl,
                            contentDescription = "Aw.Gxx APK Download QR",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(210.dp)
                        )
                    }

                    Text(
                        text = targetUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Aw.Gxx APK URL", targetUrl))
                                Toast.makeText(
                                    context,
                                    if (isAr) "تم نسخ الرابط" else "Link copied",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                        Button(
                            onClick = {
                                QrCodeEncoder.shareQrPng(context, "Aw.Gxx APK Download", targetUrl)
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAr) "مشاركة QR" else "Share QR")
                        }
                    }
                }
            }
        }
    }
}
