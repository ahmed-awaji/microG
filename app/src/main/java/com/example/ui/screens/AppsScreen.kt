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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.model.GoogleAppStatus
import com.example.model.PackageStatus
import com.example.ui.UiStrings
import com.example.ui.components.MicroGBadgeIcon
import com.example.ui.components.PlayStoreBadgeIcon
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent

@Composable
fun AppsScreen(
    corePackages: List<PackageStatus>,
    googleApps: List<GoogleAppStatus>,
    language: AppLanguage,
    strings: UiStrings,
    onOpenAppGallery: (String) -> Unit,
    onOpenPermissions: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.AR

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("apps_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isAr) "تطبيقات النظام الأساسية" else "Core Ecosystem Packages",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        items(corePackages, key = { it.id }) { pkg ->
            CorePackageCard(
                pkg = pkg,
                isAr = isAr,
                strings = strings,
                onOpenAppGallery = onOpenAppGallery,
                onOpenPermissions = onOpenPermissions,
                onLaunchApp = onLaunchApp
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isAr) "تطبيقات قوقل الشائعة" else "Popular Google Apps",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        items(googleApps, key = { it.packageName }) { app ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) app.nameAr else app.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (app.isInstalled) {
                                "${if (isAr) "الإصدار" else "Version"}: ${app.versionName ?: "-"}"
                            } else {
                                strings.notInstalled
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (app.isInstalled) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (app.isInstalled) {
                        OutlinedButton(
                            onClick = { onLaunchApp(app.packageName) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.launchApp)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (isAr) "عبر Play/GBox" else "Via Play/GBox",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CorePackageCard(
    pkg: PackageStatus,
    isAr: Boolean,
    strings: UiStrings,
    onOpenAppGallery: (String) -> Unit,
    onOpenPermissions: (String) -> Unit,
    onLaunchApp: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (pkg.isInstalled) EmeraldAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("core_package_${pkg.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pkg.id.contains("microg")) MicroGBadgeIcon() else PlayStoreBadgeIcon()
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isAr) pkg.displayNameAr else pkg.displayNameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (pkg.isHwVariant) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "HW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (pkg.isInstalled) Icons.Filled.CheckCircle else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (pkg.isInstalled) EmeraldAccent else RoseAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (pkg.isInstalled) {
                                "${strings.ready} • v${pkg.versionName}"
                            } else {
                                strings.notInstalled
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pkg.isInstalled) EmeraldAccent else RoseAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (pkg.isInstalled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isAr) {
                            "الأذونات الممنوحة: ${pkg.grantedPermissionsCount} / ${pkg.totalPermissionsCount}"
                        } else {
                            "Granted permissions: ${pkg.grantedPermissionsCount} / ${pkg.totalPermissionsCount}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenPermissions(pkg.installedPackageName ?: pkg.packageName) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.openPermissions)
                    }
                    if (pkg.id == "gbox" || pkg.id == "play_store") {
                        Button(
                            onClick = { onLaunchApp(pkg.installedPackageName ?: pkg.packageName) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(strings.launchApp)
                        }
                    }
                }
            } else {
                val query = when (pkg.id) {
                    "microg_services" -> "microG Service"
                    "microg_companion" -> "microG Companion"
                    else -> "GBox"
                }
                Button(
                    onClick = { onOpenAppGallery(query) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.openInAppGallery)
                }
            }
        }
    }
}
