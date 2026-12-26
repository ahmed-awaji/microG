package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MainTab
import com.example.model.ThemeMode
import com.example.ui.UiStrings
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.HuaweiRed
import com.example.ui.theme.MicroGCyan

@Composable
fun MasGuideTopHeader(
    strings: UiStrings,
    themeMode: ThemeMode,
    onWhatsNewClick: () -> Unit,
    onQuickQrClick: () -> Unit,
    onGuideClick: () -> Unit,
    onThemeClick: () -> Unit,
    onLanguageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.appSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .testTag("whats_new_pill")
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onWhatsNewClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.whatsNew,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderActionTile(
                    icon = Icons.Filled.QrCode2,
                    label = "QR",
                    onClick = onQuickQrClick,
                    testTag = "header_quick_qr_button"
                )
                HeaderActionTile(
                    icon = Icons.Filled.MenuBook,
                    label = strings.guideLabel,
                    onClick = onGuideClick,
                    testTag = "header_guide_button"
                )
                HeaderActionTile(
                    icon = if (themeMode == ThemeMode.DARK) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                    label = strings.themeLabel,
                    onClick = onThemeClick,
                    testTag = "header_theme_button"
                )
                HeaderActionTile(
                    icon = Icons.Filled.Language,
                    label = strings.languageLabel,
                    onClick = onLanguageClick,
                    testTag = "header_language_button"
                )
            }
        }
    }
}

@Composable
private fun HeaderActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun MasGuideBottomBar(
    selectedTab: MainTab,
    strings: UiStrings,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                Triple(MainTab.CHECK, strings.tabCheck, Pair(Icons.Filled.Verified, Icons.Outlined.Verified)),
                Triple(MainTab.STEPS, strings.tabSteps, Pair(Icons.Filled.Checklist, Icons.Outlined.Checklist)),
                Triple(MainTab.APPS, strings.tabApps, Pair(Icons.Filled.Apps, Icons.Outlined.Apps)),
                Triple(MainTab.DEVICE, strings.tabDevice, Pair(Icons.Filled.Smartphone, Icons.Outlined.Smartphone)),
                Triple(MainTab.DEVELOPER, strings.tabDeveloper, Pair(Icons.Filled.Code, Icons.Outlined.Code))
            )

            items.forEach { (tab, label, icons) ->
                val selected = selectedTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
fun MicroGBadgeIcon(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFE6FBF4),
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(24.dp)) {
                val stroke = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = MicroGCyan,
                    startAngle = 35f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = stroke
                )
                drawCircle(
                    color = Color(0xFF0EA5E9),
                    radius = 3.dp.toPx(),
                    center = Offset(size.width * 0.72f, size.height * 0.5f)
                )
            }
        }
    }
}

@Composable
fun PlayStoreBadgeIcon(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFEFF6FF),
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val leftTri = Path().apply {
                    moveTo(w * 0.15f, h * 0.1f)
                    lineTo(w * 0.62f, h * 0.5f)
                    lineTo(w * 0.15f, h * 0.9f)
                    close()
                }
                drawPath(leftTri, color = Color(0xFF00C6FF))

                val topTri = Path().apply {
                    moveTo(w * 0.15f, h * 0.1f)
                    lineTo(w * 0.88f, h * 0.5f)
                    lineTo(w * 0.62f, h * 0.5f)
                    close()
                }
                drawPath(topTri, color = Color(0xFF34D399))

                val bottomTri = Path().apply {
                    moveTo(w * 0.15f, h * 0.9f)
                    lineTo(w * 0.62f, h * 0.5f)
                    lineTo(w * 0.88f, h * 0.5f)
                    close()
                }
                drawPath(bottomTri, color = Color(0xFFEF4444))
            }
        }
    }
}

@Composable
fun GoogleAccountBadgeIcon(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFFF7ED),
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Butt)
                drawArc(
                    color = Color(0xFFEA4335),
                    startAngle = 210f,
                    sweepAngle = 110f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = Color(0xFFFBBC05),
                    startAngle = 135f,
                    sweepAngle = 75f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = Color(0xFF34A853),
                    startAngle = 35f,
                    sweepAngle = 100f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = Color(0xFF4285F4),
                    startAngle = -10f,
                    sweepAngle = 45f,
                    useCenter = false,
                    style = stroke
                )
                drawLine(
                    color = Color(0xFF4285F4),
                    start = Offset(size.width * 0.52f, size.height * 0.5f),
                    end = Offset(size.width * 0.9f, size.height * 0.5f),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
    }
}

@Composable
fun HuaweiBadgeIcon(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = HuaweiRed,
        modifier = modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "HUAWEI",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
