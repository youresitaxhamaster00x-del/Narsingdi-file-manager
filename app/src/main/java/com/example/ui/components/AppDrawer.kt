package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.storage.FormatUtils
import com.example.i18n.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.StorageStats
import com.example.ui.Routes
import com.example.ui.theme.CrimsonDeepHeader
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonVibrant

@Composable
fun AppNavigationDrawerContent(
    currentRoute: String,
    storageStats: StorageStats,
    isDarkTheme: Boolean,
    language: AppLanguage,
    onNavigate: (String) -> Unit,
    onOpenInternalStorage: () -> Unit,
    onOpenRecentFiles: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val strings = LocalAppStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = storageStats.usedFraction,
        animationSpec = tween(600),
        label = "drawer_storage"
    )

    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        // Premium Red Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(CrimsonDeepHeader, CrimsonPrimary, CrimsonVibrant)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = strings.appTitle,
                                tint = CrimsonPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${FormatUtils.formatFileSize(storageStats.usedBytes)} ${strings.usedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Text(
                        text = "${FormatUtils.formatFileSize(storageStats.freeBytes)} ${strings.freeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            DrawerItem(
                icon = Icons.Rounded.Home,
                label = strings.home,
                selected = currentRoute == Routes.HOME,
                tag = "drawer_home",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.HOME)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.PhoneAndroid,
                label = strings.internalStorage,
                selected = false,
                tag = "drawer_internal",
                onClick = {
                    onCloseDrawer()
                    onOpenInternalStorage()
                }
            )
            DrawerItem(
                icon = Icons.Rounded.History,
                label = strings.recentFiles,
                selected = false,
                tag = "drawer_recent",
                onClick = {
                    onCloseDrawer()
                    onOpenRecentFiles()
                }
            )
            DrawerItem(
                icon = Icons.Rounded.Analytics,
                label = strings.storageAnalyzer,
                selected = currentRoute == Routes.ANALYZER,
                tag = "drawer_analyzer",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.ANALYZER)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.CleaningServices,
                label = strings.safeCleaner,
                selected = currentRoute == Routes.CLEANER,
                tag = "drawer_cleaner",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.CLEANER)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.DeleteOutline,
                label = strings.recycleBin,
                selected = currentRoute == Routes.RECYCLE_BIN,
                tag = "drawer_recycle",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.RECYCLE_BIN)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.EditNote,
                label = strings.notes,
                selected = currentRoute == Routes.NOTES,
                tag = "drawer_notes",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.NOTES)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            DrawerItem(
                icon = Icons.Rounded.Settings,
                label = strings.settings,
                selected = currentRoute == Routes.SETTINGS,
                tag = "drawer_settings",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.SETTINGS)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.PrivacyTip,
                label = strings.privacyPolicy,
                selected = currentRoute == Routes.PRIVACY_POLICY,
                tag = "drawer_privacy",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.PRIVACY_POLICY)
                }
            )
            DrawerItem(
                icon = Icons.Rounded.Info,
                label = strings.appInfo,
                selected = currentRoute == Routes.APP_INFO,
                tag = "drawer_info",
                onClick = {
                    onCloseDrawer()
                    onNavigate(Routes.APP_INFO)
                }
            )
        }

        // Bottom quick controls for Dark Mode & Language
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleDarkTheme() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = strings.themeDark,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isDarkTheme) strings.themeDark else strings.themeLight,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleDarkTheme() },
                        modifier = Modifier.testTag("drawer_theme_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleLanguage() }
                        .padding(vertical = 8.dp)
                        .testTag("drawer_language_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = strings.languageSetting,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (language == AppLanguage.BENGALI) strings.bengali else strings.english,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = { Icon(imageVector = icon, contentDescription = label) },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}
