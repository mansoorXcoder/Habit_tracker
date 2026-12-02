package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.AppLogoConfig
import com.example.data.model.AppThemeMode
import com.example.data.model.AppearanceMode
import com.example.data.model.BuiltInBackground
import com.example.data.model.BuiltInLogo
import com.example.data.model.CategoryEntity
import com.example.data.model.CompletionCelebrationEvent
import com.example.data.model.CompletionRateFilter
import com.example.data.model.FeedbackType
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitLogType
import com.example.data.model.HabitWithLog
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.ProgressStats
import com.example.data.model.UiFeedbackMessage
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.data.repository.AppLogger
import com.example.data.repository.HabitRepository
import com.example.data.model.HabitLifecycle
import com.example.receiver.NotificationHelper
import com.example.ui.components.AppIconCatalog
import com.example.ui.components.LauncherIconManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    val repository = HabitRepository(database.habitDao(), viewModelScope, application)
    val appLogger = AppLogger(application)

    // Loading state initialized to true before data retrieval; set to false only after habits and active day stats are populated
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Theme, Appearance mode, Home Background & App Logo Customization state
    private val _themeMode = MutableStateFlow(repository.backupManager.getThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _appearanceMode = MutableStateFlow(repository.backupManager.getAppearanceMode())
    val appearanceMode: StateFlow<AppearanceMode> = _appearanceMode.asStateFlow()

    private val _homeBackgroundConfig = MutableStateFlow(repository.backupManager.getHomeBackgroundConfig())
    val homeBackgroundConfig: StateFlow<HomeBackgroundConfig> = _homeBackgroundConfig.asStateFlow()

    private val _appLogoConfig = MutableStateFlow(repository.backupManager.getAppLogoConfig())
    val appLogoConfig: StateFlow<AppLogoConfig> = _appLogoConfig.asStateFlow()

    // Streaks & Hearts state (customizable threshold 0–100%, default 70%; ask user before enabling Hearts)
    private val _streakThresholdPercent = MutableStateFlow(repository.backupManager.getStreakThresholdPercent())
    val streakThresholdPercent: StateFlow<Int> = _streakThresholdPercent.asStateFlow()

    private val _heartsEnabled = MutableStateFlow(repository.backupManager.isHeartsEnabled())
    val heartsEnabled: StateFlow<Boolean> = _heartsEnabled.asStateFlow()

    private val _showHeartsOptInPrompt = MutableStateFlow(!repository.backupManager.hasPromptedHeartsChoice())
    val showHeartsOptInPrompt: StateFlow<Boolean> = _showHeartsOptInPrompt.asStateFlow()

    // Logs Management state
    val logsEnabled: StateFlow<Boolean> = appLogger.logsEnabled
    val logLevel: StateFlow<AppLogLevel> = appLogger.logLevel
    val logEntries: StateFlow<List<AppLogEntry>> = appLogger.entries

    // Navigation state: 0 = Today, 1 = Progress, 2 = Habits, 3 = Profile
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _selectedHabitId = MutableStateFlow<Long?>(null)
    val selectedHabitId: StateFlow<Long?> = _selectedHabitId.asStateFlow()

    // Completion Rate Filter state (Weekly, Monthly, Yearly)
    private val _completionRateFilter = MutableStateFlow(CompletionRateFilter.MONTHLY)
    val completionRateFilter: StateFlow<CompletionRateFilter> = _completionRateFilter.asStateFlow()

    // Add / Edit Modal state
    private val _isAddEditSheetOpen = MutableStateFlow(false)
    val isAddEditSheetOpen: StateFlow<Boolean> = _isAddEditSheetOpen.asStateFlow()

    private val _habitToEdit = MutableStateFlow<HabitEntity?>(null)
    val habitToEdit: StateFlow<HabitEntity?> = _habitToEdit.asStateFlow()

    // Reactive current calendar date (Format: YYYY-MM-DD) for midnight rollover & timezone updates
    private val _currentDateStr = MutableStateFlow(repository.getTodayDateString())
    val currentDateStr: StateFlow<String> = _currentDateStr.asStateFlow()

    // Calendar selected date (Format: YYYY-MM-DD)
    private val _selectedCalendarDate = MutableStateFlow(repository.getTodayDateString())
    val selectedCalendarDate: StateFlow<String> = _selectedCalendarDate.asStateFlow()

    // UI Feedback (Success, Failure, Retry)
    private val _feedbackMessage = MutableStateFlow<UiFeedbackMessage?>(null)
    val feedbackMessage: StateFlow<UiFeedbackMessage?> = _feedbackMessage.asStateFlow()

    // Completion Celebration Popup event (triggers ONLY when a habit is successfully marked completed)
    private val _celebrationEvent = MutableStateFlow<CompletionCelebrationEvent?>(null)
    val celebrationEvent: StateFlow<CompletionCelebrationEvent?> = _celebrationEvent.asStateFlow()

    // Notification permission status
    private val _hasNotificationPermission = MutableStateFlow(
        NotificationHelper.hasNotificationPermission(application)
    )
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    val userProfile: StateFlow<UserProfileEntity> = repository.userProfile
        .map { it ?: UserProfileEntity() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserProfileEntity()
        )

    val userName: StateFlow<String> = userProfile
        .map { it.userName.ifBlank { "Mansoor" } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = "Mansoor"
        )

    private val _todayHabits = MutableStateFlow<List<HabitWithLog>>(emptyList())
    val todayHabits: StateFlow<List<HabitWithLog>> = _todayHabits.asStateFlow()

    private val _progressStats = MutableStateFlow(ProgressStats())
    val progressStats: StateFlow<ProgressStats> = _progressStats.asStateFlow()

    val allHabits: StateFlow<List<HabitEntity>> = repository.allHabits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val archivedAndDeletedHabits: StateFlow<List<HabitEntity>> = repository.archivedAndDeletedHabits
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    init {
        appLogger.i("App", "HabitFlow session started.")
        viewModelScope.launch {
            repository.isInitialLoadComplete.first { it }
            combine(
                _currentDateStr.flatMapLatest { dateStr -> repository.getHabitsForDate(dateStr) },
                repository.getProgressStatsForDateFlow(
                    heartsEnabledFlow = _heartsEnabled,
                    currentDateStrFlow = _currentDateStr,
                    streakThresholdFlow = _streakThresholdPercent
                )
            ) { habits, stats ->
                habits to stats
            }.collect { (habits, stats) ->
                _todayHabits.value = habits
                _progressStats.value = stats
                _isLoading.value = false
            }
        }
        // Midnight rollover observer: wakes up right after local midnight to refresh active date
        viewModelScope.launch {
            while (true) {
                val now = Calendar.getInstance()
                val nextMidnight = (now.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 1)
                    set(Calendar.MILLISECOND, 0)
                }
                val delayMs = (nextMidnight.timeInMillis - now.timeInMillis).coerceIn(5_000L, 86_400_000L)
                delay(delayMs)
                refreshCurrentDate()
            }
        }
    }

    fun refreshCurrentDate() {
        val latestDate = repository.getTodayDateString()
        if (_currentDateStr.value != latestDate) {
            val previousDate = _currentDateStr.value
            _currentDateStr.value = latestDate
            if (_selectedCalendarDate.value == previousDate) {
                _selectedCalendarDate.value = latestDate
            }
            appLogger.i("Clock", "Date rolled over from $previousDate to $latestDate.")
        }
    }

    val selectedDateHabits: StateFlow<List<HabitWithLog>> = _selectedCalendarDate
        .flatMapLatest { dateStr -> repository.getHabitsForDate(dateStr) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val selectedHabitDetail: StateFlow<Pair<HabitEntity?, List<HabitLogEntity>>> = combine(
        _selectedHabitId,
        repository.allHabitsIncludingHistory,
        database.habitDao().getAllLogs()
    ) { habitId, habits, allLogs ->
        if (habitId == null) {
            Pair(null, emptyList())
        } else {
            val habit = habits.find { it.id == habitId }
            val logs = allLogs.filter { it.habitId == habitId }
            Pair(habit, logs)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Pair(null, emptyList())
    )

    fun updateNotificationPermission(granted: Boolean) {
        _hasNotificationPermission.value = granted
        if (granted) {
            val profile = userProfile.value
            if (profile.morningReminderEnabled) {
                NotificationHelper.scheduleMorningReminder(
                    context = getApplication(),
                    userName = profile.userName,
                    customMessage = profile.customMorningMessage,
                    timeString = profile.morningReminderTime
                )
            }
        }
    }

    fun dismissFeedback() {
        _feedbackMessage.value = null
    }

    fun dismissCelebration() {
        _celebrationEvent.value = null
    }

    private fun triggerCelebrationForHabit(habit: HabitEntity, loggedSummary: String = "") {
        val currentToday = _todayHabits.value
        val alreadyMarkedInList = currentToday.any { it.habit.id == habit.id && it.isCompletedToday }
        val completedCount = (currentToday.count { it.isCompletedToday } + if (alreadyMarkedInList) 0 else 1)
            .coerceAtMost(currentToday.size.coerceAtLeast(1))
        val totalCount = currentToday.size.coerceAtLeast(1)
        val isPerfect = totalCount > 0 && completedCount >= totalCount
        val streakDays = _progressStats.value.currentStreakDays

        _celebrationEvent.value = CompletionCelebrationEvent(
            id = System.nanoTime(),
            habitTitle = habit.title,
            habitCategory = habit.category,
            habitIconName = habit.iconName,
            logType = habit.resolvedLogType(),
            loggedSummary = loggedSummary,
            completedTodayCount = completedCount,
            totalTodayCount = totalCount,
            currentStreakDays = streakDays,
            isPerfectDay = isPerfect
        )
    }

    fun triggerRetry() {
        val retryFn = _feedbackMessage.value?.onRetry ?: return
        _feedbackMessage.value = null
        viewModelScope.launch {
            retryFn()
        }
    }

    private fun postSuccess(
        message: String,
        actionLabel: String? = null,
        onAction: (suspend () -> Unit)? = null
    ) {
        _feedbackMessage.value = UiFeedbackMessage(
            message = message,
            type = FeedbackType.SUCCESS,
            retryLabel = actionLabel,
            onRetry = onAction
        )
    }

    private fun postError(message: String, retryAction: (suspend () -> Unit)? = null) {
        _feedbackMessage.value = UiFeedbackMessage(
            message = message,
            type = FeedbackType.ERROR,
            retryLabel = if (retryAction != null) "Retry" else null,
            onRetry = retryAction
        )
    }

    fun selectTab(tabIndex: Int) {
        _selectedHabitId.value = null
        _selectedTab.value = tabIndex
    }

    fun selectCompletionRateFilter(filter: CompletionRateFilter) {
        _completionRateFilter.value = filter
    }

    fun selectHabit(habitId: Long) {
        _selectedHabitId.value = habitId
    }

    fun clearSelectedHabit() {
        _selectedHabitId.value = null
    }

    fun selectCalendarDate(dateString: String) {
        _selectedCalendarDate.value = dateString
    }

    fun toggleHabitToday(habitId: Long) {
        refreshCurrentDate()
        val todayStr = _currentDateStr.value
        toggleHabitForDate(habitId, todayStr)
    }

    fun toggleHabitForDate(habitId: Long, dateString: String) {
        viewModelScope.launch {
            val wasAlreadyCompleted = database.habitDao()
                .getLogForHabitAndDateSync(habitId, dateString)?.completed == true
            val result = repository.toggleHabit(habitId, dateString)
            result.onSuccess { completed ->
                appLogger.d("Habits", "Toggled habit #$habitId for $dateString -> completed=$completed")
                // Celebration triggers ONLY on transition from incomplete -> completed
                if (!wasAlreadyCompleted && completed) {
                    val habit = allHabits.value.find { it.id == habitId }
                        ?: _todayHabits.value.find { it.habit.id == habitId }?.habit
                    if (habit != null) {
                        val summary = if (habit.resolvedLogType().isQuantitative) {
                            habit.resolvedLogType().formatValue(habit.resolvedTargetValue())
                        } else {
                            "Completed"
                        }
                        triggerCelebrationForHabit(habit, summary)
                    }
                }
            }.onFailure { err ->
                appLogger.e("Habits", "Failed to toggle habit #$habitId: ${err.localizedMessage}")
                postError("Failed to update habit completion: ${err.localizedMessage ?: "Database error"}") {
                    toggleHabitForDate(habitId, dateString)
                }
            }
        }
    }

    fun logHabitEntry(
        habitId: Long,
        dateString: String = _currentDateStr.value,
        logValue: Int,
        completed: Boolean,
        logNote: String = "",
        logStatus: String = ""
    ) {
        viewModelScope.launch {
            val habit = allHabits.value.find { it.id == habitId }
                ?: _todayHabits.value.find { it.habit.id == habitId }?.habit
            val wasAlreadyCompleted = database.habitDao()
                .getLogForHabitAndDateSync(habitId, dateString)?.completed == true
            val result = repository.logHabitProgress(
                habitId = habitId,
                dateString = dateString,
                logValue = logValue,
                completed = completed,
                logNote = logNote,
                logStatus = logStatus
            )
            result.onSuccess { savedLog ->
                val logType = habit?.resolvedLogType() ?: HabitLogType.CHECK
                appLogger.i(
                    "Habits",
                    "Logged habit #$habitId ($dateString): type=${logType.id}, value=${savedLog.logValue}, completed=${savedLog.completed}, status=${savedLog.logStatus}"
                )
                if (!wasAlreadyCompleted && savedLog.completed && habit != null) {
                    val summary = when {
                        logType == HabitLogType.DONE_MISSED -> "Marked Done"
                        logType.isQuantitative -> logType.formatValue(savedLog.logValue)
                        else -> "Completed"
                    }
                    triggerCelebrationForHabit(habit, summary)
                } else if (savedLog.isExplicitlyMissed) {
                    postSuccess("Logged '${habit?.title ?: "Habit"}' as Missed.")
                } else if (logType.isQuantitative && savedLog.logValue > 0) {
                    postSuccess("Saved ${logType.formatProgress(savedLog.logValue, habit?.resolvedTargetValue() ?: 1)}.")
                }
            }.onFailure { err ->
                appLogger.e("Habits", "Failed to save log for habit #$habitId: ${err.localizedMessage}")
                postError(err.localizedMessage ?: "Could not save habit log.") {
                    logHabitEntry(habitId, dateString, logValue, completed, logNote, logStatus)
                }
            }
        }
    }

    fun reorderHabits(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        viewModelScope.launch {
            repository.reorderHabits(orderedIds).onSuccess {
                appLogger.i("Habits", "Updated habit display order (${orderedIds.size} items).")
            }.onFailure { err ->
                appLogger.e("Habits", "Failed to save habit order: ${err.localizedMessage}")
                postError("Failed to save habit order: ${err.localizedMessage ?: "Database error"}")
            }
        }
    }

    fun openAddHabit() {
        if (allHabits.value.size >= UserProfileEntity.MAX_HABITS_LIMIT) {
            postError(
                "Habit limit reached (maximum ${UserProfileEntity.MAX_HABITS_LIMIT} habits allowed)."
            )
            return
        }
        _habitToEdit.value = null
        _isAddEditSheetOpen.value = true
    }

    fun openEditHabit(habit: HabitEntity) {
        _habitToEdit.value = habit
        _isAddEditSheetOpen.value = true
    }

    fun closeAddEditSheet() {
        _isAddEditSheetOpen.value = false
        _habitToEdit.value = null
    }

    fun saveHabit(
        id: Long = 0,
        title: String,
        subtitle: String,
        category: String,
        iconName: String,
        goalDuration: String,
        frequency: String,
        reminderTime: String,
        reminderEnabled: Boolean,
        logType: String = HabitLogType.CHECK.id,
        targetValue: Int = 1,
        effectiveStartDate: String = ""
    ) {
        viewModelScope.launch {
            val resolvedType = HabitLogType.fromId(logType)
            val safeTarget = if (resolvedType.isQuantitative) targetValue else 1
            val habit = HabitEntity(
                id = id,
                title = title.trim(),
                subtitle = subtitle.trim(),
                category = category.trim(),
                iconName = iconName.trim(),
                goalDuration = goalDuration.trim(),
                frequency = frequency.trim(),
                reminderTime = reminderTime.trim(),
                reminderEnabled = reminderEnabled,
                logType = resolvedType.id,
                targetValue = safeTarget,
                effectiveStartDate = effectiveStartDate.trim()
            )

            val saveResult: Result<Long> = if (id == 0L) {
                repository.addHabit(habit)
            } else {
                repository.updateHabit(habit).map { id }
            }

            saveResult.onSuccess { savedId ->
                val context = getApplication<Application>()
                if (reminderEnabled) {
                    val (hour, minute) = NotificationHelper.parseTimeString(reminderTime)
                    NotificationHelper.scheduleHabitReminder(
                        context = context,
                        habitId = savedId,
                        habitTitle = habit.title,
                        hourOfDay = hour,
                        minute = minute
                    )
                } else {
                    NotificationHelper.cancelReminder(context, savedId)
                }
                closeAddEditSheet()
                postSuccess(if (id == 0L) "Habit '${habit.title}' created & saved." else "Habit '${habit.title}' updated.")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Could not save habit.") {
                    saveHabit(
                        id = id,
                        title = title,
                        subtitle = subtitle,
                        category = category,
                        iconName = iconName,
                        goalDuration = goalDuration,
                        frequency = frequency,
                        reminderTime = reminderTime,
                        reminderEnabled = reminderEnabled,
                        logType = logType,
                        targetValue = targetValue,
                        effectiveStartDate = effectiveStartDate
                    )
                }
            }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            NotificationHelper.cancelReminder(getApplication(), habitId)
            repository.deleteHabit(habitId).onSuccess {
                if (_selectedHabitId.value == habitId) {
                    _selectedHabitId.value = null
                }
                closeAddEditSheet()
                appLogger.i("Habits", "Soft-deleted habit #$habitId (history preserved).")
                postSuccess(
                    message = "Habit deleted. Past history preserved.",
                    actionLabel = "Undo"
                ) {
                    restoreHabit(habitId)
                }
            }.onFailure { err ->
                postError("Failed to delete habit: ${err.localizedMessage ?: "Unknown error"}") {
                    deleteHabit(habitId)
                }
            }
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            NotificationHelper.cancelReminder(getApplication(), habitId)
            repository.archiveHabit(habitId).onSuccess {
                if (_selectedHabitId.value == habitId) {
                    _selectedHabitId.value = null
                }
                appLogger.i("Habits", "Archived habit #$habitId.")
                postSuccess(
                    message = "Habit archived. Past progress preserved.",
                    actionLabel = "Undo"
                ) {
                    restoreHabit(habitId)
                }
            }.onFailure { err ->
                postError("Failed to archive habit: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun restoreHabit(habitId: Long) {
        viewModelScope.launch {
            val target = database.habitDao().getHabitByIdSync(habitId)
            val result = if (target?.isDeleted == true) {
                repository.restoreDeletedHabit(habitId)
            } else {
                repository.restoreArchivedHabit(habitId)
            }
            result.onSuccess {
                appLogger.i("Habits", "Restored habit #$habitId.")
                postSuccess("Habit restored.")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Could not restore habit.")
            }
        }
    }

    fun pauseHabitForDays(habitId: Long, days: Int = 3) {
        viewModelScope.launch {
            val todayStr = _currentDateStr.value
            val endStr = HabitLifecycle.addDays(todayStr, (days - 1).coerceAtLeast(0))
            repository.pauseHabit(habitId, todayStr, endStr).onSuccess {
                appLogger.i("Habits", "Paused habit #$habitId from $todayStr to $endStr.")
                postSuccess("Habit paused for $days days (excluded from missed counts).")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Could not pause habit.")
            }
        }
    }

    fun resumePausedHabit(habitId: Long) {
        viewModelScope.launch {
            repository.resumePausedHabit(habitId).onSuccess {
                appLogger.i("Habits", "Resumed paused habit #$habitId.")
                postSuccess("Habit resumed.")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Could not resume habit.")
            }
        }
    }

    fun addCustomCategory(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(name.trim()).onSuccess {
                postSuccess("Category '${name.trim()}' added.")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Failed to add category.")
            }
        }
    }

    fun deleteCustomCategory(id: Long) {
        viewModelScope.launch {
            repository.deleteCategory(id).onSuccess {
                postSuccess("Category removed.")
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Failed to remove category.")
            }
        }
    }

    fun updateUserName(newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateUserProfile { it.copy(userName = clean) }.onSuccess { profile ->
                if (profile.morningReminderEnabled) {
                    NotificationHelper.scheduleMorningReminder(
                        context = getApplication(),
                        userName = profile.userName,
                        customMessage = profile.customMorningMessage,
                        timeString = profile.morningReminderTime
                    )
                }
                postSuccess("Display name saved as '$clean'.")
            }.onFailure { err ->
                postError("Failed to save name: ${err.localizedMessage ?: "Error"}") {
                    updateUserName(clean)
                }
            }
        }
    }

    fun updateMorningSettings(
        enabled: Boolean,
        reminderTime: String,
        customMessage: String
    ) {
        viewModelScope.launch {
            repository.updateUserProfile {
                it.copy(
                    morningReminderEnabled = enabled,
                    morningReminderTime = reminderTime.trim(),
                    customMorningMessage = customMessage.trim()
                )
            }.onSuccess { updated ->
                val context = getApplication<Application>()
                if (enabled) {
                    NotificationHelper.scheduleMorningReminder(
                        context = context,
                        userName = updated.userName,
                        customMessage = updated.customMorningMessage,
                        timeString = updated.morningReminderTime
                    )
                    postSuccess("Morning reminder scheduled for ${updated.morningReminderTime}.")
                } else {
                    NotificationHelper.cancelMorningReminder(context)
                    postSuccess("Morning reminder disabled.")
                }
            }.onFailure { err ->
                postError("Failed to save morning reminder settings: ${err.localizedMessage ?: "Error"}") {
                    updateMorningSettings(enabled, reminderTime, customMessage)
                }
            }
        }
    }

    fun sendTestMorningNotification() {
        val context = getApplication<Application>()
        val profile = userProfile.value
        val sent = NotificationHelper.showImmediateMorningNotification(
            context = context,
            userName = profile.userName,
            message = profile.customMorningMessage
        )
        if (sent) {
            postSuccess("Morning notification sent!")
        } else {
            postError("Notification permission is disabled. Grant notification permission in settings to receive alerts.")
        }
    }

    fun dismissMorningBannerToday() {
        val todayStr = repository.getTodayDateString()
        viewModelScope.launch {
            repository.updateUserProfile { it.copy(morningBannerDismissedDate = todayStr) }
        }
    }

    fun syncAccountData(email: String, syncKey: String) {
        viewModelScope.launch {
            repository.backupManager.syncAccountData(email, syncKey).onSuccess { msg ->
                postSuccess(msg)
            }.onFailure { err ->
                postError(err.localizedMessage ?: "Account sync failed.") {
                    syncAccountData(email, syncKey)
                }
            }
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        repository.backupManager.setThemeMode(mode)
        _themeMode.value = mode
        appLogger.i("Settings", "Theme changed to ${mode.label}.")
        postSuccess("Theme set to ${mode.label} mode.")
    }

    fun updateAppearanceMode(mode: AppearanceMode) {
        repository.backupManager.setAppearanceMode(mode)
        _appearanceMode.value = mode
        appLogger.i("Settings", "Appearance changed to ${mode.label}.")
        postSuccess("Appearance set to ${mode.label}.")
    }

    fun selectBuiltInBackground(preset: BuiltInBackground) {
        val updated = repository.backupManager.saveHomeBackgroundConfig(
            _homeBackgroundConfig.value.copy(
                selectedPreset = preset,
                customImagePath = null
            )
        )
        _homeBackgroundConfig.value = updated
        appLogger.i("Appearance", "Home background set to ${preset.label}.")
        postSuccess("Home background updated to ${preset.label}.")
    }

    fun uploadCustomBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            repository.backupManager.importCustomBackgroundImage(uri).onSuccess { updated ->
                _homeBackgroundConfig.value = updated
                appLogger.i("Appearance", "Custom Home background image uploaded.")
                postSuccess("Custom background applied.")
            }.onFailure { err ->
                appLogger.e("Appearance", "Custom background upload failed: ${err.localizedMessage}")
                postError(err.localizedMessage ?: "Could not load selected image.")
            }
        }
    }

    fun previewBackgroundOpacity(opacity: Float) {
        _homeBackgroundConfig.value = _homeBackgroundConfig.value
            .copy(imageOpacity = opacity)
            .coerced()
    }

    fun previewBackgroundGradientIntensity(intensity: Float) {
        _homeBackgroundConfig.value = _homeBackgroundConfig.value
            .copy(gradientIntensity = intensity)
            .coerced()
    }

    fun commitBackgroundPreferences() {
        val saved = repository.backupManager.saveHomeBackgroundConfig(_homeBackgroundConfig.value)
        _homeBackgroundConfig.value = saved
    }

    fun updateBackgroundOpacity(opacity: Float) {
        previewBackgroundOpacity(opacity)
        commitBackgroundPreferences()
    }

    fun updateBackgroundGradientIntensity(intensity: Float) {
        previewBackgroundGradientIntensity(intensity)
        commitBackgroundPreferences()
    }

    fun removeHomeBackground() {
        val removed = repository.backupManager.removeHomeBackgroundConfig()
        _homeBackgroundConfig.value = removed
        appLogger.i("Appearance", "Home background removed.")
        postSuccess("Home background removed.")
    }

    fun resetHomeBackground() {
        val reset = repository.backupManager.resetHomeBackgroundConfig()
        _homeBackgroundConfig.value = reset
        appLogger.i("Appearance", "Home background reset to default.")
        postSuccess("Home background reset to default.")
    }

    fun selectAppIcon(iconId: String) {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        val matchedPreset = BuiltInLogo.entries.find { it.iconKey == normalized }
            ?: _appLogoConfig.value.selectedPreset
        val updated = repository.backupManager.saveAppLogoConfig(
            AppLogoConfig(
                selectedPreset = matchedPreset,
                customImagePath = null,
                selectedIconId = normalized
            )
        )
        _appLogoConfig.value = updated
        val appliedLauncher = LauncherIconManager.applyLauncherIcon(getApplication(), normalized)
        val label = AppIconCatalog.formatDisplayLabel(normalized)
        appLogger.i("Appearance", "App icon set to $normalized (homeScreenUpdated=$appliedLauncher).")
        postSuccess(
            if (appliedLauncher) "App icon updated to $label"
            else "In-app icon updated to $label"
        )
    }

    fun selectBuiltInLogo(preset: BuiltInLogo) {
        selectAppIcon(preset.iconKey)
    }

    fun uploadCustomLogoImage(uri: Uri) {
        viewModelScope.launch {
            repository.backupManager.importCustomLogoImage(uri).onSuccess { updated ->
                _appLogoConfig.value = updated
                appLogger.i("Appearance", "Custom app logo uploaded.")
                postSuccess("Custom app logo saved")
            }.onFailure { err ->
                appLogger.e("Appearance", "Custom logo upload failed: ${err.localizedMessage}")
                postError(err.localizedMessage ?: "Could not load selected logo image.")
            }
        }
    }

    fun resetAppLogo() {
        val reset = repository.backupManager.resetAppLogoConfig()
        _appLogoConfig.value = reset
        LauncherIconManager.applyLauncherIcon(getApplication(), AppLogoConfig.DEFAULT_ICON_ID)
        appLogger.i("Appearance", "App icon reset to default.")
        postSuccess("App icon reset to default")
    }

    fun updateStreakThreshold(percent: Int) {
        val clamped = percent.coerceIn(
            UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
            UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
        )
        repository.backupManager.setStreakThresholdPercent(clamped)
        _streakThresholdPercent.value = clamped
        appLogger.i("Settings", "Streak threshold updated to $clamped%.")
        postSuccess("Streak threshold set to $clamped%")
    }

    fun completeHeartsPrompt(enableHearts: Boolean) {
        repository.backupManager.setHeartsEnabled(enableHearts)
        _heartsEnabled.value = enableHearts
        _showHeartsOptInPrompt.value = false
        appLogger.i("Settings", "Hearts system initial choice: enabled=$enableHearts.")
        postSuccess(
            if (enableHearts) "Hearts system enabled (10 recovery lives active)."
            else "Streaks-only mode active. You can enable Hearts anytime in Settings."
        )
    }

    fun setHeartsEnabled(enabled: Boolean) {
        repository.backupManager.setHeartsEnabled(enabled)
        _heartsEnabled.value = enabled
        _showHeartsOptInPrompt.value = false
        appLogger.i("Settings", "Hearts system set to enabled=$enabled.")
        postSuccess(
            if (enabled) "Hearts system enabled."
            else "Hearts system disabled. Streaks continue tracking normally."
        )
    }

    fun setLogsEnabled(enabled: Boolean) {
        appLogger.setLogsEnabled(enabled)
        postSuccess(if (enabled) "Application logging enabled." else "Application logging disabled.")
    }

    fun setLogLevel(level: AppLogLevel) {
        appLogger.setLogLevel(level)
        postSuccess("Log level set to ${level.label}.")
    }

    fun clearLogs() {
        appLogger.clearLogs()
        postSuccess("Application logs cleared.")
    }

    fun exportLogsText(): String = appLogger.exportLogsText()

    fun notifyBackupMessage(message: String, isError: Boolean = false) {
        if (isError) {
            appLogger.w("Backup", message)
            postError(message)
        } else {
            appLogger.i("Backup", message)
            postSuccess(message)
        }
    }

    fun exportBackupJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            repository.backupManager.createSnapshotJson().onSuccess { json ->
                appLogger.i("Backup", "Exported backup snapshot (${json.length} bytes).")
                onResult(json)
                postSuccess("Backup snapshot generated.")
            }.onFailure { err ->
                appLogger.e("Backup", "Export failed: ${err.localizedMessage}")
                postError("Failed to export backup: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            repository.backupManager.restoreFromSnapshotJson(jsonString).onSuccess { count ->
                _themeMode.value = repository.backupManager.getThemeMode()
                _appearanceMode.value = repository.backupManager.getAppearanceMode()
                _homeBackgroundConfig.value = repository.backupManager.getHomeBackgroundConfig()
                val restoredLogo = repository.backupManager.getAppLogoConfig()
                _appLogoConfig.value = restoredLogo
                if (!restoredLogo.isCustomLogo) {
                    LauncherIconManager.applyLauncherIcon(getApplication(), restoredLogo.resolvedIconId())
                }
                _heartsEnabled.value = repository.backupManager.isHeartsEnabled()
                _streakThresholdPercent.value = repository.backupManager.getStreakThresholdPercent()
                appLogger.i("Backup", "Restored $count habits from backup snapshot.")
                postSuccess("Successfully recovered $count habits, history, and settings!")
            }.onFailure { err ->
                appLogger.e("Backup", "Import failed: ${err.localizedMessage}")
                postError("Backup recovery failed: ${err.localizedMessage ?: "Invalid backup format"}") {
                    importBackupJson(jsonString)
                }
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData().onSuccess {
                _selectedHabitId.value = null
                _selectedCalendarDate.value = repository.getTodayDateString()
                appLogger.w("Data", "All user habits and logs reset to clean slate.")
                postSuccess("All data reset to a clean slate.")
            }.onFailure { err ->
                appLogger.e("Data", "Reset failed: ${err.localizedMessage}")
                postError("Failed to reset data: ${err.localizedMessage ?: "Error"}") {
                    resetAllData()
                }
            }
        }
    }
}
