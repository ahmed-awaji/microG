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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Smartphone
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
import com.example.model.DeviceDiagnostics
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent

@Composable
fun DeviceScreen(
    diagnostics: DeviceDiagnostics?,
    language: AppLanguage,
    onOpenBatterySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("device_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (diagnostics != null) {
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Smartphone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${diagnostics.manufacturer} ${diagnostics.model}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = diagnostics.emuiVersion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (diagnostics.isHuaweiDevice) {
                                EmeraldAccent.copy(alpha = 0.12f)
                            } else {
                                AmberAccent.copy(alpha = 0.12f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (diagnostics.isHuaweiDevice) Icons.Filled.CheckCircle else Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = if (diagnostics.isHuaweiDevice) EmeraldAccent else AmberAccent
                                )
                                Text(
                                    text = if (diagnostics.isHuaweiDevice) {
                                        if (isAr) "تم التعرف على بيئة هواوي / EMUI بنجاح" else "Huawei / EMUI device detected"
                                    } else {
                                        if (isAr) "جهاز Android قياسي — يمكنك فحص التوافق والخطوات" else "Standard Android device — diagnostics active"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HorizontalDivider()

                        DiagnosticRow(
                            label = if (isAr) "إصدار أندرويد" else "Android Version",
                            value = "${diagnostics.androidVersion} (API ${diagnostics.sdkInt})"
                        )
                        DiagnosticRow(
                            label = if (isAr) "إصدار EMUI" else "EMUI Version",
                            value = "${diagnostics.emuiVersion} (Level ${diagnostics.emuiApiLevel})"
                        )
                        DiagnosticRow(
                            label = if (isAr) "التصحيح الأمني" else "Security Patch",
                            value = diagnostics.securityPatch
                        )
                        DiagnosticRow(
                            label = if (isAr) "المعمارية (ABI)" else "Architecture",
                            value = diagnostics.supportedAbis
                        )
                        DiagnosticRow(
                            label = "Huawei AppGallery",
                            value = if (diagnostics.appGalleryInstalled) {
                                "v${diagnostics.appGalleryVersion ?: "OK"}"
                            } else {
                                if (isAr) "غير مثبت" else "Not installed"
                            }
                        )
                        DiagnosticRow(
                            label = "HMS Core",
                            value = if (diagnostics.hmsCoreInstalled) {
                                "v${diagnostics.hmsCoreVersion ?: "OK"}"
                            } else {
                                if (isAr) "غير مثبت" else "Not installed"
                            }
                        )
                        DiagnosticRow(
                            label = if (isAr) "حسابات قوقل المسجلة" else "Google Accounts",
                            value = "${diagnostics.googleAccountCount}"
                        )
                        DiagnosticRow(
                            label = if (isAr) "خدمة إمكانية الوصول" else "Accessibility Service",
                            value = if (diagnostics.isAccessibilityEnabled) {
                                if (isAr) "مفعل" else "Enabled"
                            } else {
                                if (isAr) "غير مفعل" else "Disabled"
                            }
                        )
                    }
                }
            }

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
                                imageVector = Icons.Filled.BatteryChargingFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isAr) "استقرار microG في EMUI (مثل Pura 90 Max)" else "EMUI Background Stability",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "لضمان عدم توقف الإشعارات أو خدمات الخلفية في أجهزة هواوي بنظام EMUI، استثنِ خدمات المايكرو جي و GBox من تحسين البطارية واضبط التشغيل التلقائي من مدير الهاتف."
                            } else {
                                "To prevent notification delays on EMUI, exempt microG Services and GBox from Battery Optimization and enable Manual Launch in Huawei Optimizer."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenBatterySettings,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(if (isAr) "إعدادات البطارية" else "Battery Settings")
                            }
                            Button(
                                onClick = onOpenAccessibilitySettings,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(if (isAr) "إمكانية الوصول" else "Accessibility")
                            }
                        }
                        OutlinedButton(
                            onClick = onRescan,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(if (isAr) "تحديث قراءات الجهاز" else "Refresh Diagnostics")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
