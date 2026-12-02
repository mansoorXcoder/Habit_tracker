package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppLogoConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.AppearanceMode
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.ui.components.HabitFlowLogoBadge
import com.example.ui.components.HabitOutlinedTextField
import com.example.ui.components.LogsManagementSettingsCard
import com.example.ui.theme.AccentError
import com.example.ui.theme.AccentErrorBg
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class SettingsDetailPage(val title: String) {
    MANAGE_PROFILE("Manage Profile"),
    SECURITY_BACKUP("Password & Security"),
    NOTIFICATIONS("Notifications"),
    DATA_AND_LOGS("Data & Logs"),
    APPEARANCE("Appearance"),
    BACKGROUND_CUSTOMIZATION("Background Customization"),
    APP_LOGO("App Logo"),
    STREAKS_AND_HEARTS("Streaks & Hearts"),
    ABOUT("About HabitFlow")
}

@Composable
internal fun ManageProfileDetailContent(
    userName: String,
    userProfile: UserProfileEntity,
    onUpdateUserName: (String) -> Unit
) {
    var draftName by remember(userName) { mutableStateOf(userName) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_profile_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MonoWhite),
        border = BorderStroke(1.dp, MonoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Display Name",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Used in your Home greeting and morning motivation alerts.",
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MonoGrayMedium
            )
            Spacer(modifier = Modifier.height(12.dp))

            HabitOutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                label = "Your Name",
                placeholder = "Enter display name",
                singleLine = true,
                testTagName = "edit_display_name_input"
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (draftName.isNotBlank()) {
                        onUpdateUserName(draftName.trim())
                    }
                },
                enabled = draftName.isNotBlank() && draftName.trim() != userName,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_profile_name_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Save Display Name", color = MonoWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            if (userProfile.userEmail.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = MonoBorder)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Backup Profile Email", fontSize = 12.sp, color = MonoGrayMedium)
                    Text(userProfile.userEmail, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
                }
            }
        }
    }
}

@Composable
internal fun SecurityBackupDetailContent(
    userProfile: UserProfileEntity,
    accountEmail: String,
    onAccountEmailChange: (String) -> Unit,
    syncKey: String,
    onSyncKeyChange: (String) -> Unit,
    onSyncAccount: () -> Unit,
    onExportBackupClick: () -> Unit,
    onRestoreBackupClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_backup_recovery_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MonoWhite),
        border = BorderStroke(1.dp, MonoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = MonoBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local Backup & Recovery Passkey",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "AES-256-GCM encrypted on-device backup & portable JSON snapshots",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MonoGrayMedium
                    )
                }
            }

            if (userProfile.lastSyncedAt > 0L) {
                val syncFormatted = SimpleDateFormat("MMM d, h:mm a", Locale.US)
                    .format(Date(userProfile.lastSyncedAt))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Last backed up: $syncFormatted",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoBlack
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            HabitOutlinedTextField(
                value = accountEmail,
                onValueChange = onAccountEmailChange,
                label = "Profile Email",
                placeholder = "you@example.com",
                singleLine = true,
                testTagName = "sync_email_input"
            )

            Spacer(modifier = Modifier.height(10.dp))

            HabitOutlinedTextField(
                value = syncKey,
                onValueChange = onSyncKeyChange,
                label = "Recovery Passkey",
                placeholder = "Enter secret passkey",
                supportingText = if (userProfile.syncKey.isNotBlank()) {
                    "Protected (PBKDF2 hash). Enter to verify or update."
                } else {
                    "Optional. Stored securely as a salted PBKDF2 hash."
                },
                singleLine = true,
                testTagName = "sync_key_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onSyncAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sync_account_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = MonoWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save & Recover Local Backup",
                    color = MonoWhite,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportBackupClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_backup_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(imageVector = Icons.Default.SaveAlt, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export JSON", color = MonoBlack, fontSize = 11.sp, textAlign = TextAlign.Center)
                }

                OutlinedButton(
                    onClick = onRestoreBackupClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_backup_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore JSON", color = MonoBlack, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun NotificationsDetailContent(
    morningEnabled: Boolean,
    onMorningEnabledChange: (Boolean) -> Unit,
    morningTime: String,
    morningMessage: String,
    onMorningMessageChange: (String) -> Unit,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenTimePicker: () -> Unit,
    onSaveReminder: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("morning_settings_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MonoWhite),
        border = BorderStroke(1.dp, MonoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Morning Motivation & Reminder",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Personalized daily morning notification",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MonoGrayMedium
                        )
                    }
                }

                Switch(
                    checked = morningEnabled,
                    onCheckedChange = onMorningEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoWhite,
                        checkedTrackColor = MonoBlack,
                        uncheckedThumbColor = MonoGrayLight,
                        uncheckedTrackColor = MonoBorder
                    ),
                    modifier = Modifier.testTag("morning_reminder_switch")
                )
            }

            if (!hasNotificationPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoSurfaceVariant)
                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "System notifications are turned off. Grant permission to receive daily alerts.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MonoGrayMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onRequestNotificationPermission) {
                        Text("Enable", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MonoBlack)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceVariant)
                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                    .clickable { onOpenTimePicker() }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("morning_time_selector"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Morning Notification Time",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MonoBlack
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = morningTime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Change time",
                        tint = MonoGrayMedium,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            HabitOutlinedTextField(
                value = morningMessage,
                onValueChange = onMorningMessageChange,
                label = "Custom Morning Message",
                placeholder = "Small steps every day build lasting habits",
                singleLine = true,
                testTagName = "morning_message_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveReminder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_morning_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
                ) {
                    Text("Save Reminder", color = MonoWhite, fontSize = 12.sp, textAlign = TextAlign.Center)
                }

                OutlinedButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_morning_notification_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
                ) {
                    Text("Test Alert", color = MonoBlack, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun AppearanceDetailContent(
    themeMode: AppThemeMode,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    appearanceMode: AppearanceMode,
    onUpdateAppearanceMode: (AppearanceMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Light / Dark / System Theme Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_mode_settings_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Color Theme",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Applies consistently across all pages, cards, dialogs, charts, and navigation",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionTile(
                        title = "Light",
                        icon = Icons.Default.LightMode,
                        selected = themeMode == AppThemeMode.LIGHT,
                        onClick = { onUpdateThemeMode(AppThemeMode.LIGHT) },
                        testTagName = "theme_option_light",
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionTile(
                        title = "Dark",
                        icon = Icons.Default.DarkMode,
                        selected = themeMode == AppThemeMode.DARK,
                        onClick = { onUpdateThemeMode(AppThemeMode.DARK) },
                        testTagName = "theme_option_dark",
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionTile(
                        title = "System",
                        icon = Icons.Default.SettingsBrightness,
                        selected = themeMode == AppThemeMode.SYSTEM,
                        onClick = { onUpdateThemeMode(AppThemeMode.SYSTEM) },
                        testTagName = "theme_option_system",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Surface Style Card (Black & White vs System Wallpaper)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("appearance_settings_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Surface Style",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Choose between solid monochrome surfaces or your device's system wallpaper",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                val isBwSelected = appearanceMode == AppearanceMode.BLACK_AND_WHITE
                SurfaceOptionRow(
                    title = "Black & White",
                    subtitle = "Minimal monochrome theme with clean high-contrast surfaces",
                    icon = Icons.Default.Contrast,
                    selected = isBwSelected,
                    onClick = { onUpdateAppearanceMode(AppearanceMode.BLACK_AND_WHITE) },
                    testTagName = "appearance_bw_option"
                )

                Spacer(modifier = Modifier.height(10.dp))

                val isWallpaperSelected = appearanceMode == AppearanceMode.SYSTEM_WALLPAPER
                SurfaceOptionRow(
                    title = "System Wallpaper",
                    subtitle = "Show your device's system wallpaper behind translucent surfaces",
                    icon = Icons.Default.Wallpaper,
                    selected = isWallpaperSelected,
                    onClick = { onUpdateAppearanceMode(AppearanceMode.SYSTEM_WALLPAPER) },
                    testTagName = "appearance_wallpaper_option"
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MonoBlack else MonoSurfaceVariant)
            .border(
                BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MonoBlack else MonoBorder),
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 8.dp)
            .testTag(testTagName),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) MonoWhite else MonoBlack,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MonoWhite else MonoBlack
        )
    }
}

@Composable
private fun SurfaceOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MonoSurfaceVariant else MonoWhite)
            .border(
                BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MonoBlack else MonoBorder),
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(14.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) MonoBlack else MonoSurfaceVariant)
                    .border(BorderStroke(1.dp, if (selected) MonoBlack else MonoBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MonoWhite else MonoBlack,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = MonoBlack,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun DataAndLogsDetailContent(
    logsEnabled: Boolean,
    logLevel: AppLogLevel,
    logEntries: List<AppLogEntry>,
    onToggleLogsEnabled: (Boolean) -> Unit,
    onSelectLogLevel: (AppLogLevel) -> Unit,
    onExportLogsFile: () -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onResetAllDataClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LogsManagementSettingsCard(
            logsEnabled = logsEnabled,
            logLevel = logLevel,
            logEntries = logEntries,
            onToggleLogsEnabled = onToggleLogsEnabled,
            onSelectLogLevel = onSelectLogLevel,
            onExportLogsFile = onExportLogsFile,
            onCopyLogs = onCopyLogs,
            onClearLogs = onClearLogs
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Data Portability & Reset",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBackupClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export Data", color = MonoBlack, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onImportBackupClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import Data", color = MonoBlack, fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MonoSurfaceVariant)
                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(14.dp))
                        .clickable { onResetAllDataClick() }
                        .padding(16.dp)
                        .testTag("reset_all_data_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AccentErrorBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = AccentError,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reset All Data",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentError
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Clear all habits, streaks, and history to a clean slate",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MonoGrayMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AboutHabitFlowDetailContent(
    appLogoConfig: AppLogoConfig,
    heartsEnabled: Boolean,
    streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_habitflow_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HabitFlowLogoBadge(
                    config = appLogoConfig,
                    size = 78.dp,
                    cornerRadius = 20.dp,
                    containerColor = MonoSurfaceVariant,
                    emblemTint = MonoBlack
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "HabitFlow",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoGrayMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (heartsEnabled) {
                        "Small Habits · Big Changes. Build daily momentum with a ${streakThresholdPercent}% streak threshold, optional Hearts recovery lives, visual heatmaps, and encrypted offline backups."
                    } else {
                        "Small Habits · Big Changes. Build daily momentum with a ${streakThresholdPercent}% streak threshold, visual activity heatmaps, and encrypted offline backups."
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MonoGrayMedium,
                    textAlign = TextAlign.Center
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                AboutInfoRow("Application", "HabitFlow")
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = MonoBorder)
                AboutInfoRow("Version", BuildConfig.VERSION_NAME)
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = MonoBorder)
                AboutInfoRow("Build Number", "${BuildConfig.VERSION_CODE}")
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), thickness = 1.dp, color = MonoBorder)
                AboutInfoRow("Data Storage", "On-device Room + Encrypted Backup")
            }
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MonoGrayMedium
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MonoBlack
        )
    }
}
