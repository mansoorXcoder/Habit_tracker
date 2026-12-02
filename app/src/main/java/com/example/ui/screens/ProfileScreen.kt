package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppLogoConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInBackground
import com.example.data.model.BuiltInLogo
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.ui.components.AppIconCatalog
import com.example.ui.components.AppLogoCustomizationSection
import com.example.ui.components.CustomTimePickerDialog
import com.example.ui.components.HabitFlowLogoBadge
import com.example.ui.components.HabitOutlinedTextField
import com.example.ui.components.HomeBackgroundCustomizationSection
import com.example.ui.components.StreaksHeartsSettingsCard
import com.example.ui.theme.AccentError
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentHeartBg
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import org.json.JSONObject

@Composable
fun ProfileScreen(
    userName: String,
    userProfile: UserProfileEntity = UserProfileEntity(),
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    onUpdateThemeMode: (AppThemeMode) -> Unit = {},
    appearanceMode: AppearanceMode = AppearanceMode.BLACK_AND_WHITE,
    onUpdateAppearanceMode: (AppearanceMode) -> Unit = {},
    homeBackgroundConfig: HomeBackgroundConfig = HomeBackgroundConfig.Default,
    onSelectBuiltInBackground: (BuiltInBackground) -> Unit = {},
    onUploadCustomBackground: (Uri) -> Unit = {},
    onPreviewBackgroundOpacity: (Float) -> Unit = {},
    onPreviewBackgroundGradient: (Float) -> Unit = {},
    onCommitBackgroundPreferences: () -> Unit = {},
    onRemoveHomeBackground: () -> Unit = {},
    onResetHomeBackground: () -> Unit = {},
    appLogoConfig: AppLogoConfig = AppLogoConfig.Default,
    onSelectAppIcon: (String) -> Unit = {},
    onSelectBuiltInLogo: (BuiltInLogo) -> Unit = {},
    onUploadCustomLogo: (Uri) -> Unit = {},
    onResetAppLogo: () -> Unit = {},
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
    streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT,
    onUpdateStreakThreshold: (Int) -> Unit = {},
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

    var activeDetailPage by remember { mutableStateOf<SettingsDetailPage?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Morning reminder states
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

    // Backup & recovery states
    var accountEmail by remember(userProfile.userEmail) { mutableStateOf(userProfile.userEmail) }
    var syncKey by remember { mutableStateOf("") }
    var exportedJsonText by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    // Back gesture returns from Settings sub-page to main Settings list
    BackHandler(enabled = activeDetailPage != null) {
        activeDetailPage = null
    }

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

    // Zero-permission Android Photo Picker for custom Home background upload
    val pickBackgroundImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomBackground(uri)
        }
    }

    // Zero-permission Android Photo Picker for custom App Logo upload
    val pickLogoImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomLogo(uri)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp
        val isCompactScreen = maxWidth < 380.dp
        val contentModifier = Modifier
            .fillMaxSize()
            .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
            .padding(horizontal = if (isWideScreen) 28.dp else 20.dp)

        val currentPage = activeDetailPage
        if (currentPage != null) {
            // Dedicated Settings Detail Sub-Page
            LazyColumn(
                modifier = contentModifier.testTag("settings_detail_page_${currentPage.name.lowercase()}"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { activeDetailPage = null },
                            modifier = Modifier.testTag("settings_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Settings",
                                tint = MonoBlack
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = currentPage.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                    }
                }

                item {
                    when (currentPage) {
                        SettingsDetailPage.MANAGE_PROFILE -> ManageProfileDetailContent(
                            userName = userName,
                            userProfile = userProfile,
                            onUpdateUserName = onUpdateUserName
                        )
                        SettingsDetailPage.SECURITY_BACKUP -> SecurityBackupDetailContent(
                            userProfile = userProfile,
                            accountEmail = accountEmail,
                            onAccountEmailChange = { accountEmail = it },
                            syncKey = syncKey,
                            onSyncKeyChange = { syncKey = it },
                            onSyncAccount = {
                                onSyncAccount(accountEmail, syncKey)
                                syncKey = ""
                            },
                            onExportBackupClick = {
                                onExportBackup { json -> exportedJsonText = json }
                            },
                            onRestoreBackupClick = {
                                importJsonInput = ""
                                showImportDialog = true
                            }
                        )
                        SettingsDetailPage.NOTIFICATIONS -> NotificationsDetailContent(
                            morningEnabled = morningEnabled,
                            onMorningEnabledChange = { checked ->
                                morningEnabled = checked
                                onUpdateMorningSettings(checked, morningTime, morningMessage)
                            },
                            morningTime = morningTime,
                            morningMessage = morningMessage,
                            onMorningMessageChange = { morningMessage = it },
                            hasNotificationPermission = hasNotificationPermission,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onOpenTimePicker = { showMorningTimePicker = true },
                            onSaveReminder = {
                                onUpdateMorningSettings(morningEnabled, morningTime, morningMessage)
                            },
                            onSendTestNotification = onSendTestNotification
                        )
                        SettingsDetailPage.DATA_AND_LOGS -> DataAndLogsDetailContent(
                            logsEnabled = logsEnabled,
                            logLevel = logLevel,
                            logEntries = logEntries,
                            onToggleLogsEnabled = onToggleLogsEnabled,
                            onSelectLogLevel = onSelectLogLevel,
                            onExportLogsFile = { exportLogsFileLauncher.launch("habitflow_logs.log") },
                            onCopyLogs = {
                                val payload = onExportLogsText()
                                if (payload.isNotBlank()) {
                                    clipboardManager.setText(AnnotatedString(payload))
                                    onNotifyBackupMessage("Logs copied to clipboard.", false)
                                } else {
                                    onNotifyBackupMessage("No logs available to copy.", true)
                                }
                            },
                            onClearLogs = onClearLogs,
                            onExportBackupClick = {
                                onExportBackup { json -> exportedJsonText = json }
                            },
                            onImportBackupClick = {
                                importJsonInput = ""
                                showImportDialog = true
                            },
                            onResetAllDataClick = { showResetConfirmDialog = true }
                        )
                        SettingsDetailPage.APPEARANCE -> AppearanceDetailContent(
                            themeMode = themeMode,
                            onUpdateThemeMode = onUpdateThemeMode,
                            appearanceMode = appearanceMode,
                            onUpdateAppearanceMode = onUpdateAppearanceMode
                        )
                        SettingsDetailPage.BACKGROUND_CUSTOMIZATION -> HomeBackgroundCustomizationSection(
                            config = homeBackgroundConfig,
                            userName = userName,
                            onSelectBuiltIn = onSelectBuiltInBackground,
                            onUploadCustomImageClick = {
                                pickBackgroundImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpacityChange = onPreviewBackgroundOpacity,
                            onGradientIntensityChange = onPreviewBackgroundGradient,
                            onSliderFinished = onCommitBackgroundPreferences,
                            onRemoveBackground = onRemoveHomeBackground,
                            onResetDefault = onResetHomeBackground
                        )
                        SettingsDetailPage.APP_LOGO -> AppLogoCustomizationSection(
                            config = appLogoConfig,
                            onSelectAppIcon = onSelectAppIcon,
                            onSelectBuiltIn = onSelectBuiltInLogo,
                            onUploadCustomLogoClick = {
                                pickLogoImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onResetDefault = onResetAppLogo
                        )
                        SettingsDetailPage.STREAKS_AND_HEARTS -> StreaksHeartsSettingsCard(
                            heartsEnabled = heartsEnabled,
                            livesCount = livesCount,
                            onSetHeartsEnabled = onSetHeartsEnabled,
                            streakThresholdPercent = streakThresholdPercent,
                            onUpdateStreakThreshold = onUpdateStreakThreshold
                        )
                        SettingsDetailPage.ABOUT -> AboutHabitFlowDetailContent(
                            appLogoConfig = appLogoConfig,
                            heartsEnabled = heartsEnabled,
                            streakThresholdPercent = streakThresholdPercent
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        } else {
            // Main Grouped Settings Screen
            LazyColumn(
                modifier = contentModifier.testTag("settings_main_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Settings",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                }

                // Compact Profile & HabitFlow Identity Summary Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeDetailPage = SettingsDetailPage.MANAGE_PROFILE },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MonoWhite),
                        border = BorderStroke(1.dp, MonoBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HabitFlowLogoBadge(
                                config = appLogoConfig,
                                size = 54.dp,
                                cornerRadius = 16.dp,
                                containerColor = MonoSurfaceVariant,
                                emblemTint = MonoBlack
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (heartsEnabled) 8.dp else 0.dp)
                            ) {
                                Text(
                                    text = userName,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (userProfile.userEmail.isNotBlank()) {
                                        userProfile.userEmail
                                    } else {
                                        "Daily Habit Builder"
                                    },
                                    fontSize = 12.sp,
                                    color = MonoGrayMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (heartsEnabled) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AccentHeartBg)
                                        .border(
                                            BorderStroke(1.dp, AccentHeart.copy(alpha = 0.35f)),
                                            RoundedCornerShape(14.dp)
                                        )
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
                                        text = "$livesCount",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MonoBlack
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Manage Profile",
                                    tint = MonoGrayLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Compact Stats Row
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
                                StatCard(value = "$currentStreak d", label = "${streakThresholdPercent}% Streak", modifier = Modifier.weight(1f))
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
                            StatCard(value = "$currentStreak d", label = "${streakThresholdPercent}% Streak", modifier = Modifier.weight(1f))
                            StatCard(value = "$perfectDaysCount", label = "100% Days", modifier = Modifier.weight(1f))
                            StatCard(value = "$completionRate%", label = "Completion", modifier = Modifier.weight(1f))
                            StatCard(value = "$totalHabits", label = "Routines", modifier = Modifier.weight(1f))
                        }
                    }
                }

                // SECTION 1: ACCOUNT
                item {
                    SettingsSectionGroup(title = "ACCOUNT") {
                        SettingsGroupRow(
                            icon = Icons.Default.Person,
                            title = "Manage Profile",
                            currentValue = userName,
                            onClick = { activeDetailPage = SettingsDetailPage.MANAGE_PROFILE },
                            testTagName = "settings_row_manage_profile"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.Lock,
                            title = "Password & Security",
                            currentValue = if (userProfile.syncKey.isNotBlank()) "Passkey Set" else "Local Backup",
                            onClick = { activeDetailPage = SettingsDetailPage.SECURITY_BACKUP },
                            testTagName = "settings_row_security"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.Notifications,
                            title = "Notifications",
                            currentValue = if (morningEnabled) morningTime else "Off",
                            onClick = { activeDetailPage = SettingsDetailPage.NOTIFICATIONS },
                            testTagName = "settings_row_notifications"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.Storage,
                            title = "Data & Logs",
                            currentValue = "${logEntries.size} logs",
                            onClick = { activeDetailPage = SettingsDetailPage.DATA_AND_LOGS },
                            testTagName = "settings_row_data_logs"
                        )
                    }
                }

                // SECTION 2: PREFERENCES
                item {
                    val bgSummary = when {
                        homeBackgroundConfig.isCustomImage -> "Custom"
                        homeBackgroundConfig.selectedPreset == BuiltInBackground.NONE -> "None"
                        else -> homeBackgroundConfig.selectedPreset.label
                    }
                    val logoSummary = if (appLogoConfig.isCustomLogo) {
                        "Custom"
                    } else {
                        AppIconCatalog.formatDisplayLabel(appLogoConfig.resolvedIconId())
                    }

                    SettingsSectionGroup(title = "PREFERENCES") {
                        SettingsGroupRow(
                            icon = Icons.Default.Palette,
                            title = "Appearance",
                            currentValue = themeMode.label,
                            onClick = { activeDetailPage = SettingsDetailPage.APPEARANCE },
                            testTagName = "settings_row_appearance"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.Image,
                            title = "Background Customization",
                            currentValue = bgSummary,
                            onClick = { activeDetailPage = SettingsDetailPage.BACKGROUND_CUSTOMIZATION },
                            testTagName = "settings_row_background"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.AppShortcut,
                            title = "App Icon & Logo",
                            currentValue = logoSummary,
                            onClick = { activeDetailPage = SettingsDetailPage.APP_LOGO },
                            testTagName = "settings_row_app_logo"
                        )
                        SettingsGroupDivider()
                        SettingsGroupRow(
                            icon = Icons.Default.Favorite,
                            title = "Streaks & Hearts",
                            currentValue = if (heartsEnabled) "${streakThresholdPercent}% · $livesCount Lives" else "${streakThresholdPercent}% Threshold",
                            onClick = { activeDetailPage = SettingsDetailPage.STREAKS_AND_HEARTS },
                            testTagName = "settings_row_streaks_hearts"
                        )
                    }
                }

                // SECTION 3: SUPPORT
                item {
                    SettingsSectionGroup(title = "SUPPORT") {
                        SettingsGroupRow(
                            icon = Icons.Default.Info,
                            title = "About HabitFlow",
                            currentValue = "v${BuildConfig.VERSION_NAME}",
                            onClick = { activeDetailPage = SettingsDetailPage.ABOUT },
                            testTagName = "settings_row_about"
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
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
                            onClick = { exportFileLauncher.launch("habitflow_backup.json") },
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
                        onClick = { importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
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

    // Reset All Data Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = MonoWhite,
            title = { Text("Reset All Data?", fontWeight = FontWeight.Bold, color = AccentError) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentError)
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
private fun SettingsSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MonoGrayMedium,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsGroupRow(
    icon: ImageVector,
    title: String,
    currentValue: String? = null,
    onClick: () -> Unit,
    testTagName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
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
                    .background(MonoSurfaceVariant)
                    .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MonoBlack,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!currentValue.isNullOrBlank()) {
                Text(
                    text = currentValue,
                    fontSize = 12.sp,
                    color = MonoGrayMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = MonoGrayLight,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SettingsGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
        thickness = 1.dp,
        color = MonoBorder
    )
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
