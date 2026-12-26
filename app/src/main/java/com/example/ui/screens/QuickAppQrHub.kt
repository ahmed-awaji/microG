package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppLanguage
import com.example.model.CloudUiState
import com.example.model.QuickAppDefaults
import com.example.model.QuickAppTargetTab
import com.example.model.QuickLink
import com.example.model.QuickLinkType
import com.example.model.ScanSnapshot
import com.example.ui.theme.EmeraldAccent
import com.example.util.QrCodeEncoder

@Composable
fun RealQrCodeImage(
    content: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    sizePx: Int = 720
) {
    val bitmap = remember(content, sizePx) {
        QrCodeEncoder.renderBitmap(content = content, sizePx = sizePx).asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        filterQuality = FilterQuality.None,
        modifier = modifier
    )
}

@Composable
fun QuickAppQrHubCard(
    language: AppLanguage,
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    quickLinksState: CloudUiState<List<QuickLink>>?,
    scanHistoryState: CloudUiState<List<ScanSnapshot>>?,
    isSaving: Boolean,
    deviceModel: String,
    emuiVersion: String,
    completedPoints: Int,
    hwVariants: Int,
    onSignInClick: () -> Unit,
    onCreateOrEditLink: (
        existingId: String?,
        title: String,
        targetUrl: String,
        linkType: QuickLinkType,
        targetTab: QuickAppTargetTab,
        description: String?,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteLink: (String) -> Unit,
    onSaveSnapshot: (String, String, Int, Int) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR
    val context = LocalContext.current

    val cloudLinks = (quickLinksState as? CloudUiState.Success)?.data.orEmpty()
    val allCards = remember(cloudLinks) {
        QuickAppDefaults.defaultLaunchCards + cloudLinks
    }
    var selectedCardId by remember { mutableStateOf(QuickAppDefaults.defaultLaunchCards.first().id) }
    val activeCard = allCards.firstOrNull { it.id == selectedCardId } ?: allCards.first()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<QuickLink?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Primary Real Scannable QR Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_app_qr_hub_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isAr) "التطبيق السريع (QR بدون متجر)" else "Quick App (No Store Download)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = if (isAr) {
                        "امسح الرمز بكاميرا أي هاتف لفتح Aw.Gxx فوراً كـ تطبيق ويب سريع أو رابط مباشر بدون البحث في المتجر."
                    } else {
                        "Scan this real QR code from any phone camera to launch Aw.Gxx instantly as a web quick app or deep link without store downloads."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Preset & saved selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allCards.forEach { card ->
                        FilterChip(
                            selected = card.id == activeCard.id,
                            onClick = { selectedCardId = card.id },
                            label = {
                                Text(
                                    text = card.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                // Scannable QR Box
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    RealQrCodeImage(
                        content = activeCard.targetUrl,
                        contentDescription = activeCard.title,
                        sizePx = 720,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(200.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val type = activeCard.resolvedType()
                    Text(
                        text = if (isAr) type.labelAr else type.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = activeCard.targetUrl,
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
                            copyToClipboard(context, activeCard.title, activeCard.targetUrl)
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
                            .testTag("qr_copy_link_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAr) "نسخ" else "Copy")
                    }
                    Button(
                        onClick = {
                            QrCodeEncoder.shareQrPng(context, activeCard.title, activeCard.targetUrl)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("qr_share_png_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAr) "مشاركة QR" else "Share QR")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(activeCard.targetUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }.isSuccess
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    if (isAr) "لا يوجد تطبيق يدعم هذا الرابط على الجهاز" else "No handler for this URI on device",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAr) "تشغيل سريع" else "Test Launch")
                    }

                    Button(
                        onClick = {
                            if (isSignedIn) {
                                editingLink = null
                                showEditorDialog = true
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isAr) "سجّل الدخول بحساب Google لحفظ بطاقات QR المخصصة" else "Sign in with Google to save custom QR cards",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onSignInClick()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_custom_qr_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAr) "QR مخصص" else "New QR")
                    }
                }
            }
        }

        // Cloud Saved Quick Links Management
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "روابط QR المحفوظة سحابياً" else "Cloud Saved QR Cards",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                when {
                    !isSignedIn || quickLinksState == null -> {
                        Text(
                            text = if (isAr) {
                                "تسجيل الدخول اختياري تماماً. يمكنك استخدام جميع رموز QR السريعة ومشاركتها بدون حساب، أو تسجيل الدخول بحساب Google لمزامنة روابطك المخصصة سحابياً."
                            } else {
                                "Google Sign-In is optional. Use and share all preset Quick App QR codes without an account, or sign in to sync custom QR cards."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("optional_google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAr) "تسجيل الدخول بحساب Google (اختياري)" else "Sign in with Google (Optional)")
                            }
                        }
                    }
                    quickLinksState is CloudUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    }
                    quickLinksState is CloudUiState.Error -> {
                        Text(
                            text = quickLinksState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    quickLinksState is CloudUiState.Success -> {
                        if (quickLinksState.data.isEmpty()) {
                            Text(
                                text = if (isAr) {
                                    "لا توجد روابط مخصصة بعد. اضغط «QR مخصص» لحفظ رابط تطبيق ويب أو رابط APK مباشر."
                                } else {
                                    "No custom QR cards yet. Tap New QR to save a Quick App web URL or direct APK download link."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            quickLinksState.data.forEach { link ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedCardId = link.id }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = link.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = link.targetUrl,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingLink = link
                                                showEditorDialog = true
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = if (isAr) "تعديل" else "Edit",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteLink(link.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = if (isAr) "حذف" else "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cloud Saved EMUI Readiness Snapshots
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "سجل فحوصات EMUI السحابي" else "Cloud EMUI Scan History",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = {
                            if (isSignedIn) {
                                onSaveSnapshot(deviceModel, emuiVersion, completedPoints, hwVariants)
                            } else {
                                onSignInClick()
                            }
                        },
                        enabled = !isSaving && !isSigningIn,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_scan_snapshot_button")
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.Filled.Save else Icons.Filled.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isSignedIn) {
                                if (isAr) "حفظ الفحص" else "Save Check"
                            } else {
                                if (isAr) "دخول للحفظ" else "Sign in"
                            }
                        )
                    }
                }

                when {
                    !isSignedIn || scanHistoryState == null -> {
                        Text(
                            text = if (isAr) {
                                "يعمل فحص الجهاز محلياً بالكامل. سجّل الدخول اختيارياً لحفظ سجل الفحوصات سحابياً."
                            } else {
                                "Device checks run completely locally. Sign in optionally to back up scan history."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    scanHistoryState is CloudUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    scanHistoryState is CloudUiState.Error -> {
                        Text(
                            text = scanHistoryState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    scanHistoryState is CloudUiState.Success -> {
                        if (scanHistoryState.data.isEmpty()) {
                            Text(
                                text = if (isAr) "لم تحفظ أي لقطة فحص بعد." else "No saved EMUI checks yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            scanHistoryState.data.take(5).forEach { snap ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = snap.deviceModel,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${snap.emuiVersion} • ${snap.completedPoints}/4 • HW ${snap.hwVariants}/2",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (snap.completedPoints == 4L) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = if (isAr) "حذف" else "Delete",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        QuickLinkEditorDialog(
            initial = editingLink,
            isArabic = isAr,
            isSaving = isSaving,
            onDismiss = { showEditorDialog = false },
            onSave = { title, url, type, tab, desc ->
                onCreateOrEditLink(editingLink?.id, title, url, type, tab, desc) {
                    showEditorDialog = false
                }
            }
        )
    }
}

@Composable
fun QuickAppQrModalDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    val context = LocalContext.current
    var selectedUrl by remember { mutableStateOf(QuickAppDefaults.HOSTED_WEB_URL) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_qr_modal_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "تشغيل Aw.Gxx السريع (QR)" else "Aw.Gxx Quick App QR",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = if (isAr) "إغلاق" else "Close")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedUrl == QuickAppDefaults.HOSTED_WEB_URL,
                        onClick = { selectedUrl = QuickAppDefaults.HOSTED_WEB_URL },
                        label = { Text(if (isAr) "ويب فوري" else "Instant Web") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = selectedUrl == QuickAppDefaults.HUAWEI_QUICK_URI,
                        onClick = { selectedUrl = QuickAppDefaults.HUAWEI_QUICK_URI },
                        label = { Text("Huawei hap://") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = selectedUrl == QuickAppDefaults.DEEP_LINK_CHECK,
                        onClick = { selectedUrl = QuickAppDefaults.DEEP_LINK_CHECK },
                        label = { Text("awgxx://") },
                        modifier = Modifier.height(48.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    RealQrCodeImage(
                        content = selectedUrl,
                        contentDescription = "Aw.Gxx Quick App QR",
                        modifier = Modifier
                            .padding(12.dp)
                            .size(210.dp)
                    )
                }

                Text(
                    text = selectedUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isAr) {
                        "يعمل فوراً بدون تنزيل من المتجر عند مسح رمز «ويب فوري» من كاميرا أي جهاز."
                    } else {
                        "No store download needed — scan Instant Web from any phone camera to open immediately."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, "Aw.Gxx Quick App", selectedUrl)
                            Toast.makeText(
                                context,
                                if (isAr) "تم نسخ الرابط" else "Copied link",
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
                            QrCodeEncoder.shareQrPng(context, "Aw.Gxx Quick App", selectedUrl)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1.2f)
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

@Composable
private fun QuickLinkEditorDialog(
    initial: QuickLink?,
    isArabic: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, QuickLinkType, QuickAppTargetTab, String?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var targetUrl by remember { mutableStateOf(initial?.targetUrl ?: "https://") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var linkType by remember { mutableStateOf(initial?.resolvedType() ?: QuickLinkType.WEB_INSTANT) }
    var targetTab by remember { mutableStateOf(initial?.resolvedTab() ?: QuickAppTargetTab.CHECK) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) {
                        if (isArabic) "إضافة بطاقة QR سريعة" else "New Quick App QR Card"
                    } else {
                        if (isArabic) "تعديل بطاقة QR" else "Edit QR Card"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text(if (isArabic) "العنوان" else "Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it.take(500) },
                    label = { Text(if (isArabic) "الرابط (https:// أو awgxx:// أو hap://)" else "URL (https://, awgxx://, hap://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(160) },
                    label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickLinkType.entries.forEach { t ->
                        FilterChip(
                            selected = linkType == t,
                            onClick = { linkType = t },
                            label = { Text(if (isArabic) t.labelAr else t.labelEn) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickAppTargetTab.entries.forEach { tab ->
                        FilterChip(
                            selected = targetTab == tab,
                            onClick = { targetTab = tab },
                            label = { Text(if (isArabic) tab.labelAr else tab.labelEn) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(if (isArabic) "إلغاء" else "Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (title.trim().isEmpty()) {
                                errorText = if (isArabic) "أدخل عنواناً للبطاقة" else "Title is required"
                                return@Button
                            }
                            if (!QuickAppDefaults.isValidTargetUrl(targetUrl)) {
                                errorText = if (isArabic) {
                                    "يجب أن يبدأ الرابط بـ https:// أو http:// أو awgxx:// أو hap://"
                                } else {
                                    "URL must start with https://, http://, awgxx://, or hap://"
                                }
                                return@Button
                            }
                            errorText = null
                            onSave(title, targetUrl, linkType, targetTab, description.ifBlank { null })
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (isArabic) "حفظ" else "Save")
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
