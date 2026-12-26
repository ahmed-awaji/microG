package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.AssistantRuntimeState
import com.example.model.CloudUiState
import com.example.model.QuickAppTargetTab
import com.example.model.QuickLink
import com.example.model.QuickLinkType
import com.example.model.ScanSnapshot
import com.example.ui.theme.EmeraldAccent

@Composable
fun DeveloperScreen(
    language: AppLanguage,
    installedVersion: String,
    assistantState: AssistantRuntimeState,
    userEmail: String?,
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    quickLinksState: CloudUiState<List<QuickLink>>?,
    scanHistoryState: CloudUiState<List<ScanSnapshot>>?,
    isSavingCloud: Boolean,
    deviceModel: String,
    emuiVersion: String,
    completedPoints: Int,
    hwVariants: Int,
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
    onReplayGuide: () -> Unit,
    onShareApk: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("developer_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Developer Identity Card (text-only, no photo)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_info_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (isAr) "المطور" else "Developer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = if (isAr) "أحمد عواجي" else "Ahmed Awaji",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "التطبيق" else "Application",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Aw.Gxx • v$installedVersion",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!userEmail.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) "الحساب المتصل" else "Signed in as",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onShareApk,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAr) "إرسال APK" else "Share APK")
                        }
                        if (isSignedIn) {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isAr) "خروج" else "Sign Out")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignIn,
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dev_sign_in_button")
                            ) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isAr) "دخول Google" else "Sign In")
                            }
                        }
                    }
                }
            }
        }

        // Downloadable mobile HTML page extension & home-screen shortcut
        item {
            ExtensionPageCard(language = language)
        }

        // Real Scannable Quick App QR Launch Hub + Cloud Synced Cards & Snapshots
        item {
            QuickAppQrHubCard(
                language = language,
                isSignedIn = isSignedIn,
                isSigningIn = isSigningIn,
                quickLinksState = quickLinksState,
                scanHistoryState = scanHistoryState,
                isSaving = isSavingCloud,
                deviceModel = deviceModel,
                emuiVersion = emuiVersion,
                completedPoints = completedPoints,
                hwVariants = hwVariants,
                onSignInClick = onSignIn,
                onCreateOrEditLink = onCreateOrEditLink,
                onDeleteLink = onDeleteLink,
                onSaveSnapshot = onSaveSnapshot,
                onDeleteSnapshot = onDeleteSnapshot
            )
        }

        // Privacy & Security card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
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
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = EmeraldAccent
                        )
                        Text(
                            text = if (isAr) "الخصوصية والأمان في Aw.Gxx" else "Privacy & Local Security",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (isAr) {
                            "يعمل التطبيق محلياً على جهازك. عند تفعيل مساعد إمكانية الوصول، يقرأ فقط شاشات AppGallery و microG و GBox وإعدادات الأذونات لتسهيل الإعداد. لا يرفع محتوى الشاشة ولا يقرأ صفحات تسجيل الدخول أو كلمات المرور."
                        } else {
                            "Aw.Gxx runs locally on your device. When Accessibility Assistant is enabled, it only inspects AppGallery, microG, GBox, and permission screens. It never uploads screen content or reads login/password fields."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Assistant Log & Guide Replay
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terminal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isAr) "سجل المساعد والأدوات" else "Assistant Log & Tools",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val logs = assistantState.logs
                    if (logs.isEmpty()) {
                        Text(
                            text = if (isAr) "لا توجد عمليات مسجلة بعد." else "No assistant actions recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        logs.takeLast(5).forEach { entry ->
                            Text(
                                text = "• $entry",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onReplayGuide,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isAr) "إعادة عرض الدليل التعريفي (7 خطوات)" else "Replay 7-Step Guide")
                    }
                }
            }
        }
    }
}
