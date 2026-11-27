package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInBackground
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.ui.components.CustomTimePickerDialog
import com.example.ui.components.HabitOutlinedTextField
import com.example.ui.components.HomeBackgroundCustomizationSection
import com.example.ui.components.LogsManagementSettingsCard
import com.example.ui.components.StreaksHeartsSettingsCard
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentHeartBg
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    userName: String,
    userProfile: UserProfileEntity = UserProfileEntity(),
    appearanceMode: AppearanceMode = AppearanceMode.BLACK_AND_WHITE,
    onUpdateAppearanceMode: (AppearanceMode) -> Unit = {},
    homeBackgroundConfig: HomeBackgroundConfig = HomeBackgroundConfig.Default,
    onSelectBuiltInBackground: (BuiltInBackground) -> Unit = {},
    onUploadCustomBackground: (Uri) -> Unit = {},
    onUpdateBackgroundOpacity: (Float) -> Unit = {},
    onUpdateBackgroundGradient: (Float) -> Unit = {},
    onResetHomeBackground: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onUpdateUserName: (String) -> Unit,
    onUpdateMorningSettings: (Boolean, String, String) -> Unit = { _, _, _ -> },
    onSendTestNotification: () -> Unit = {},
    onSyncAccount: (String, String) -> Unit = { _, _ -> },
    onExportBackup: ((String) -> Unit) -> Unit = {},
    onImportBackup: (String) -> Unit = {},
    onNotifyBackupMessage: (String, Boolean) -> Unit = { _, _ -> },
    onResetAllData: () -> Unit,
    currentStreak: Int,
    completionRate: Int,
    totalHabits: Int,
    livesCount: Int = userProfile.livesCount,
    perfectDaysCount: Int = 0,
    heartsEnabled: Boolean = false,
    onSetHeartsEnabled: (Boolean) -> Unit = {},
    logsEnabled: Boolean = true,
    logLevel: AppLogLevel = AppLogLevel.INFO,
    logEntries: List<AppLogEntry> = emptyList(),
    onToggleLogsEnabled: (Boolean) -> Unit = {},
    onSelectLogLevel: (AppLogLevel) -> Unit = {},
    onExportLogsText: () -> String = { "" },
    onClearLogs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var showEditNameDialog by remember { mutableStateOf(false) }
    var tempName by remember(userName) { mutableStateOf(userName) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Morning settings states
    var morningEnabled by remember(userProfile.morningReminderEnabled) {
        mutableStateOf(userProfile.morningReminderEnabled)
    }
    var morningTime by remember(userProfile.morningReminderTime) {
        mutableStateOf(userProfile.morningReminderTime)
    }
    var morningMessage by remember(userProfile.customMorningMessage) {
        mutableStateOf(userProfile.customMorningMessage)
    }
    var showMorningTimePicker by remember { mutableStateOf(false) }

    // Local Backup & Recovery states (never pre-populate hashed syncKey into plaintext field)
    var accountEmail by remember(userProfile.userEmail) { mutableStateOf(userProfile.userEmail) }
    var syncKey by remember { mutableStateOf("") }
    var exportedJsonText by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val payload = exportedJsonText
            if (!payload.isNullOrBlank()) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open file output stream.")
                }.onSuccess {
                    onNotifyBackupMessage("Backup file exported successfully.", false)
                }.onFailure { err ->
                    onNotifyBackupMessage("Failed to save backup file: ${err.localizedMessage ?: "Write error"}", true)
                }
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: error("Unable to read selected file.")
                val trimmed = content.trim()
                require(trimmed.isNotBlank()) { "Selected backup file is empty." }
                val root = try {
                    JSONObject(trimmed)
                } catch (e: Exception) {
                    throw IllegalArgumentException("Selected file is not a valid JSON backup.")
                }
                val hasValidSections = (root.has("habits") && root.optJSONArray("habits") != null) ||
                    (root.has("profile") && root.optJSONObject("profile") != null)
                require(hasValidSections) {
                    "Invalid backup file: missing HabitFlow habits or profile data."
                }
                trimmed
            }.onSuccess { validJson ->
                importJsonInput = validJson
                showImportDialog = false
                if (totalHabits > 0) {
                    pendingImportJson = validJson
                } else {
                    onImportBackup(validJson)
                }
            }.onFailure { err ->
                onNotifyBackupMessage(err.localizedMessage ?: "Invalid backup file.", true)
            }
        }
    }

    val exportLogsFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val payload = onExportLogsText()
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open log file output stream.")
            }.onSuccess {
                onNotifyBackupMessage("Application logs exported successfully.", false)
            }.onFailure { err ->
                onNotifyBackupMessage("Failed to export logs: ${err.localizedMessage ?: "Write error"}", true)
            }
        }
    }

    // Zero-permission Android Photo Picker for custom Home background image upload
    val pickBackgroundImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomBackground(uri)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp
        val isCompactScreen = maxWidth < 380.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
                .padding(horizontal = if (isWideScreen) 28.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Profile & Settings",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
            }

            // Profile Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MonoBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MonoWhite,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (heartsEnabled) 8.dp else 0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = userName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Name",
                                    tint = MonoGrayMedium,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            tempName = userName
                                            showEditNameDialog = true
                                        }
                                        .testTag("edit_profile_name_button")
                                )
                            }
                            Text(
                                text = if (userProfile.userEmail.isNotBlank()) {
                                    "Synced · ${userProfile.userEmail}"
                                } else {
                                    "Daily Habit Builder"
                                },
                                fontSize = 12.sp,
                                color = MonoGrayMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Recovery Lives Pill (only visible when Hearts system is enabled)
                        if (heartsEnabled) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AccentHeartBg)
                                    .border(BorderStroke(1.dp, AccentHeart.copy(alpha = 0.35f)), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("profile_lives_badge"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = AccentHeart,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$livesCount Lives",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Highlights Card (Responsive 2x2 grid on narrow screens, 4-column row on standard/wide)
            item {
                if (isCompactScreen) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatCard(value = "$currentStreak d", label = "70% Streak", modifier = Modifier.weight(1f))
                            StatCard(value = "$perfectDaysCount", label = "100% Days", modifier = Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatCard(value = "$completionRate%", label = "Completion", modifier = Modifier.weight(1f))
                            StatCard(value = "$totalHabits", label = "Routines", modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(value = "$currentStreak d", label = "70% Streak", modifier = Modifier.weight(1f))
                        StatCard(value = "$perfectDaysCount", label = "100% Days", modifier = Modifier.weight(1f))
                        StatCard(value = "$completionRate%", label = "Completion", modifier = Modifier.weight(1f))
                        StatCard(value = "$totalHabits", label = "Routines", modifier = Modifier.weight(1f))
                    }
                }
            }

            // Morning Messages & Daily Notification Settings (§7)
            item {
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
                                onCheckedChange = { checked ->
                                    morningEnabled = checked
                                    onUpdateMorningSettings(checked, morningTime, morningMessage)
                                },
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
                                    text = "System notifications are turned off. In-app morning banner remains active.",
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

                        // Configurable Morning Reminder Time
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MonoSurfaceVariant)
                                .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                                .clickable { showMorningTimePicker = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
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
                            onValueChange = { morningMessage = it },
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
                                onClick = {
                                    onUpdateMorningSettings(morningEnabled, morningTime, morningMessage)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_morning_settings_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Save Reminder",
                                    color = MonoWhite,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            OutlinedButton(
                                onClick = onSendTestNotification,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_morning_notification_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MonoBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Test Alert",
                                    color = MonoBlack,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Streaks & Hearts Settings Card
            item {
                StreaksHeartsSettingsCard(
                    heartsEnabled = heartsEnabled,
                    livesCount = livesCount,
                    onSetHeartsEnabled = onSetHeartsEnabled
                )
            }

            // Local Backup & Data Recovery Card (SEC-04: Clear local backup labeling & passkey protection)
            item {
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
                                    text = "Local Backup & Data Recovery",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Encrypted on-device profile backup & portable recovery snapshots",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MonoGrayMedium
                                )
                            }
                        }

                        if (userProfile.lastSyncedAt > 0L) {
                            val syncFormatted = SimpleDateFormat("MMM d, h:mm a", Locale.US)
                                .format(Date(userProfile.lastSyncedAt))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Last synced: $syncFormatted",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        HabitOutlinedTextField(
                            value = accountEmail,
                            onValueChange = { accountEmail = it },
                            label = "Account Email",
                            placeholder = "you@example.com",
                            singleLine = true,
                            testTagName = "sync_email_input"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        HabitOutlinedTextField(
                            value = syncKey,
                            onValueChange = { syncKey = it },
                            label = "Recovery Passkey",
                            placeholder = "Enter secret passkey",
                            supportingText = if (userProfile.syncKey.isNotBlank()) {
                                "Protected (PBKDF2 hash). Enter to verify or update."
                            } else {
                                "Optional. Stored securely as a PBKDF2 hash."
                            },
                            singleLine = true,
                            testTagName = "sync_key_input"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                onSyncAccount(accountEmail, syncKey)
                                syncKey = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_account_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                onClick = {
                                    onExportBackup { json ->
                                        exportedJsonText = json
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MonoBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.SaveAlt, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Export Backup",
                                    color = MonoBlack,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    importJsonInput = ""
                                    showImportDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_backup_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MonoBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Restore Snapshot",
                                    color = MonoBlack,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Appearance Settings Card
            item {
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
                            text = "Appearance",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Choose your preferred visual background style",
                            fontSize = 11.sp,
                            color = MonoGrayMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val isBwSelected = appearanceMode == AppearanceMode.BLACK_AND_WHITE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isBwSelected) MonoSurfaceVariant else MonoWhite)
                                .border(
                                    BorderStroke(if (isBwSelected) 1.5.dp else 1.dp, if (isBwSelected) MonoBlack else MonoBorder),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onUpdateAppearanceMode(AppearanceMode.BLACK_AND_WHITE) }
                                .padding(14.dp)
                                .testTag("appearance_bw_option"),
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
                                        .background(MonoBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Contrast,
                                        contentDescription = null,
                                        tint = MonoWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Black & White",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MonoBlack
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Minimal monochrome theme with black, white, and grayscale colors",
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MonoGrayMedium
                                    )
                                }
                            }
                            if (isBwSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MonoBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val isWallpaperSelected = appearanceMode == AppearanceMode.SYSTEM_WALLPAPER
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isWallpaperSelected) MonoSurfaceVariant else MonoWhite)
                                .border(
                                    BorderStroke(if (isWallpaperSelected) 1.5.dp else 1.dp, if (isWallpaperSelected) MonoBlack else MonoBorder),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onUpdateAppearanceMode(AppearanceMode.SYSTEM_WALLPAPER) }
                                .padding(14.dp)
                                .testTag("appearance_wallpaper_option"),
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
                                        .background(MonoSurfaceVariant)
                                        .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = null,
                                        tint = MonoBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "System Wallpaper",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MonoBlack
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Use your device's system wallpaper as the app background",
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MonoGrayMedium
                                    )
                                }
                            }
                            if (isWallpaperSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MonoBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Background Customization (Built-in images, custom upload, opacity, gradient, reset)
                        HomeBackgroundCustomizationSection(
                            config = homeBackgroundConfig,
                            userName = userName,
                            onSelectBuiltIn = onSelectBuiltInBackground,
                            onUploadCustomImageClick = {
                                pickBackgroundImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpacityChange = onUpdateBackgroundOpacity,
                            onGradientIntensityChange = onUpdateBackgroundGradient,
                            onResetDefault = onResetHomeBackground
                        )
                    }
                }
            }

            // Logs Management Settings Card
            item {
                LogsManagementSettingsCard(
                    logsEnabled = logsEnabled,
                    logLevel = logLevel,
                    logEntries = logEntries,
                    onToggleLogsEnabled = onToggleLogsEnabled,
                    onSelectLogLevel = onSelectLogLevel,
                    onExportLogsFile = {
                        exportLogsFileLauncher.launch("habitflow_logs.log")
                    },
                    onCopyLogs = {
                        val payload = onExportLogsText()
                        if (payload.isNotBlank()) {
                            clipboardManager.setText(AnnotatedString(payload))
                            onNotifyBackupMessage("Logs copied to clipboard.", false)
                        } else {
                            onNotifyBackupMessage("No logs available to copy.", true)
                        }
                    },
                    onClearLogs = onClearLogs
                )
            }

            // Reset Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Data Management",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoBlack
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MonoSurfaceVariant)
                                .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(14.dp))
                                .clickable { showResetConfirmDialog = true }
                                .padding(16.dp)
                                .testTag("reset_all_data_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFEE2E2)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Reset All Data",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFDC2626)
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

            // About Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MonoBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "HabitFlow",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (heartsEnabled) {
                                "Small Habits · Big Changes\n70% daily threshold builds your streak · 7 consecutive days awards +1 recovery life."
                            } else {
                                "Small Habits · Big Changes\n70% daily threshold builds your streak · Optional Hearts recovery lives available in Settings."
                            },
                            fontSize = 12.sp,
                            color = MonoGrayMedium,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    if (showMorningTimePicker) {
        CustomTimePickerDialog(
            initialTime = morningTime,
            onDismiss = { showMorningTimePicker = false },
            onTimeSelected = { newTime ->
                morningTime = newTime
                showMorningTimePicker = false
                onUpdateMorningSettings(morningEnabled, newTime, morningMessage)
            }
        )
    }

    // Exported Backup Snapshot Dialog
    if (exportedJsonText != null) {
        AlertDialog(
            onDismissRequest = { exportedJsonText = null },
            containerColor = MonoWhite,
            title = { Text("Backup Snapshot Ready", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Download as a backup file or copy this recovery snapshot to restore your habits, completion history, statistics, and settings on any device:",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MonoGrayMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HabitOutlinedTextField(
                        value = exportedJsonText ?: "",
                        onValueChange = {},
                        readOnly = true,
                        singleLine = false,
                        maxLines = 6
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                exportFileLauncher.launch("habitflow_backup.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_backup_file_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MonoBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.SaveAlt, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save File", color = MonoBlack, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val text = exportedJsonText ?: ""
                                if (text.isNotBlank()) {
                                    clipboardManager.setText(AnnotatedString(text))
                                    onNotifyBackupMessage("Backup JSON copied to clipboard.", false)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_backup_json_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MonoBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy JSON", color = MonoBlack, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { exportedJsonText = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Done", color = MonoWhite)
                }
            }
        )
    }

    // Restore Backup Snapshot Dialog
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = MonoWhite,
            title = { Text("Restore Backup Snapshot", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Select a previously exported backup file or paste your HabitFlow backup JSON below:",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MonoGrayMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_backup_file_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.FileOpen, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Choose Backup File (.json)", color = MonoBlack, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HabitOutlinedTextField(
                        value = importJsonInput,
                        onValueChange = { importJsonInput = it },
                        label = "Backup JSON",
                        placeholder = "{\"version\":3,...}",
                        singleLine = false,
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = importJsonInput.trim()
                        if (trimmed.isBlank()) {
                            onNotifyBackupMessage("Please select a backup file or paste backup JSON.", true)
                            return@Button
                        }
                        val validJson = runCatching {
                            val root = JSONObject(trimmed)
                            val ok = (root.has("habits") && root.optJSONArray("habits") != null) ||
                                (root.has("profile") && root.optJSONObject("profile") != null)
                            require(ok) { "Invalid backup data: missing HabitFlow habits or profile sections." }
                            trimmed
                        }
                        validJson.onSuccess { payload ->
                            showImportDialog = false
                            if (totalHabits > 0) {
                                pendingImportJson = payload
                            } else {
                                onImportBackup(payload)
                            }
                        }.onFailure {
                            onNotifyBackupMessage("Invalid backup format. Existing data was preserved.", true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Restore Now", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }

    // Explicit Confirmation Dialog before replacing existing data on Import
    if (pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            containerColor = MonoWhite,
            title = { Text("Replace Existing Data?", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                Text(
                    "You currently have $totalHabits active habit(s). Restoring this backup will replace your current habits, completion history, streaks, and settings with the imported backup.\n\nDo you want to continue?",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MonoBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val payload = pendingImportJson
                        pendingImportJson = null
                        if (!payload.isNullOrBlank()) {
                            onImportBackup(payload)
                        }
                    },
                    modifier = Modifier.testTag("confirm_replace_backup_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Confirm & Replace", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text("Keep Existing Data", color = MonoBlack)
                }
            }
        )
    }

    // Edit Name Dialog
    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = MonoWhite,
            title = { Text("Edit Display Name", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                HabitOutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = "Display Name",
                    placeholder = "Enter your name",
                    singleLine = true,
                    testTagName = "edit_display_name_input"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempName.isNotBlank()) {
                            onUpdateUserName(tempName.trim())
                        }
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Save", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }

    // Reset All Data Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = MonoWhite,
            title = { Text("Reset All Data?", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) },
            text = {
                Text(
                    "This action will permanently delete all created habits, completion history, streaks, and custom categories. The app will return to a clean blank slate with 10 recovery lives and default categories.\n\nThis cannot be undone.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MonoBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Reset Everything", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MonoWhite),
        border = BorderStroke(1.dp, MonoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = MonoGrayMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
