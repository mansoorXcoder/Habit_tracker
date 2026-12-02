package com.example.data.repository

import android.content.Context
import com.example.data.db.HabitDao
import com.example.data.db.SampleDataPreloader
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryStat
import com.example.data.model.CompletionRateFilter
import com.example.data.model.CompletionRateStats
import com.example.data.model.DayCompletion
import com.example.data.model.HabitEntity
import com.example.data.model.HabitInactiveRange
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitLogType
import com.example.data.model.HabitScheduleVersion
import com.example.data.model.HabitWithLog
import com.example.data.model.HeatmapCell
import com.example.data.model.LogTypeSummary
import com.example.data.model.MonthHeatmapDay
import com.example.data.model.ProgressStats
import com.example.data.model.TrendPoint
import com.example.data.model.UserProfileEntity
import com.example.data.model.isValidIsoDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class HabitRepository(
    private val habitDao: HabitDao,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    context: Context? = null,
    autoInit: Boolean = true
) {
    companion object {
        const val MAX_TITLE_LENGTH = 100
        const val MAX_SUBTITLE_LENGTH = 200
        const val MAX_CATEGORY_LENGTH = 50
        const val MAX_DURATION_LENGTH = 50
        const val MAX_FREQUENCY_LENGTH = 40

        fun validateHabitFields(title: String, subtitle: String, category: String, goalDuration: String) {
            require(title.isNotEmpty()) { "Habit title cannot be empty." }
            require(title.length <= MAX_TITLE_LENGTH) {
                "Habit title cannot exceed $MAX_TITLE_LENGTH characters."
            }
            require(subtitle.length <= MAX_SUBTITLE_LENGTH) {
                "Habit description cannot exceed $MAX_SUBTITLE_LENGTH characters."
            }
            require(category.isNotEmpty() && category.length <= MAX_CATEGORY_LENGTH) {
                "Category name must be between 1 and $MAX_CATEGORY_LENGTH characters."
            }
            require(goalDuration.length <= MAX_DURATION_LENGTH) {
                "Goal duration cannot exceed $MAX_DURATION_LENGTH characters."
            }
        }
    }

    val backupManager = BackupRecoveryManager(habitDao, context)

    @Volatile
    private var mirrorBackupJob: Job? = null

    private fun scheduleAsyncMirrorBackup() {
        mirrorBackupJob?.cancel()
        mirrorBackupJob = scope.launch(Dispatchers.IO) {
            delay(500L)
            runCatching { backupManager.createSnapshotJson() }
        }
    }

    private val _isInitialLoadComplete = MutableStateFlow(!autoInit)
    val isInitialLoadComplete: StateFlow<Boolean> = _isInitialLoadComplete.asStateFlow()

    init {
        if (autoInit) {
            scope.launch {
                try {
                    backupManager.tryAutoRecoverIfDatabaseCleared()
                    SampleDataPreloader.seedDatabaseIfEmpty(habitDao)
                } finally {
                    _isInitialLoadComplete.value = true
                }
            }
        }
    }

    private fun newDateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun newDayOfWeekFormat() = SimpleDateFormat("EEE", Locale.US)
    private fun newShortDateFormat() = SimpleDateFormat("MMM d", Locale.US)
    private fun newMonthYearFormat() = SimpleDateFormat("MMMM yyyy", Locale.US)

    fun getTodayDateString(now: Date = Date()): String = newDateFormat().format(now)

    /** Active habits displayed in the Habits list and counted toward the 3–10 active habit limit. */
    val allHabits: Flow<List<HabitEntity>> = habitDao.getAllHabits()
        .map { list -> list.filter { it.isActiveNow() } }

    /** Archived and soft-deleted habits preserved for historical analytics & recovery. */
    val archivedAndDeletedHabits: Flow<List<HabitEntity>> = habitDao.getAllHabits()
        .map { list -> list.filter { !it.isActiveNow() } }

    /** All habits including archived & soft-deleted records for detail lookup and historical analytics. */
    val allHabitsIncludingHistory: Flow<List<HabitEntity>> = habitDao.getAllHabits()

    val allCategories: Flow<List<CategoryEntity>> = habitDao.getAllCategories()
    val userProfile: Flow<UserProfileEntity?> = habitDao.getUserProfile()

    fun getHabitById(id: Long): Flow<HabitEntity?> = habitDao.getHabitById(id)
    fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = habitDao.getLogsForHabit(habitId)

    fun getHabitsForDate(dateString: String = getTodayDateString()): Flow<List<HabitWithLog>> {
        return combine(
            habitDao.getAllHabits(),
            habitDao.getLogsForDate(dateString),
            habitDao.getAllLogs()
        ) { habits, dateLogs, allLogs ->
            val logMap = dateLogs.associateBy { it.habitId }
            val logsByHabit = allLogs.groupBy { it.habitId }
            val earliestLogByHabit = allLogs
                .filter { it.completed }
                .groupBy { it.habitId }
                .mapValues { entry -> entry.value.minOf { it.dateString } }

            habits
                .filter { habit ->
                    habit.isActiveNow() &&
                        HabitLifecycle.isHabitEligibleOnDate(habit, dateString, earliestLogByHabit[habit.id])
                }
                .map { habit ->
                    val dateLog = logMap[habit.id]
                    val isDone = dateLog?.completed == true
                    val habitLogs = logsByHabit[habit.id] ?: emptyList()
                    val scheduleForDate = HabitLifecycle.resolveScheduleForDate(habit, dateString)
                    val (currentStreak, _) = HabitLifecycle.calculateSingleHabitStreaks(habit, habitLogs, dateString)

                    HabitWithLog(
                        habit = habit,
                        isCompletedToday = isDone,
                        isScheduledToday = true,
                        currentStreak = currentStreak,
                        totalCompletions = habitLogs.count { it.completed && it.dateString <= dateString },
                        todayLogValue = dateLog?.logValue ?: if (isDone) scheduleForDate.resolvedTargetValue() else 0,
                        todayLogNote = dateLog?.logNote ?: "",
                        todayLogStatus = dateLog?.logStatus ?: if (isDone) HabitLogType.STATUS_DONE else ""
                    )
                }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    fun getTodayHabits(): Flow<List<HabitWithLog>> = getHabitsForDate(getTodayDateString())

    fun getProgressStats(
        heartsEnabledFlow: Flow<Boolean> = flowOf(true),
        referenceDate: Date = Date(),
        streakThresholdFlow: Flow<Int> = flowOf(UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT)
    ): Flow<ProgressStats> {
        return combine(
            habitDao.getAllHabits(),
            habitDao.getAllLogs(),
            habitDao.getUserProfile(),
            heartsEnabledFlow,
            streakThresholdFlow
        ) { habits, allLogs, profile, heartsEnabled, streakThreshold ->
            val effectiveProfile = profile ?: UserProfileEntity()
            calculateDynamicProgressStats(
                habits = habits,
                allLogs = allLogs,
                profile = effectiveProfile,
                referenceDate = referenceDate,
                heartsEnabled = heartsEnabled,
                streakThresholdPercent = streakThreshold
            )
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    fun getProgressStatsForDateFlow(
        heartsEnabledFlow: Flow<Boolean> = flowOf(true),
        currentDateStrFlow: Flow<String>,
        streakThresholdFlow: Flow<Int> = flowOf(UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT)
    ): Flow<ProgressStats> {
        val baseDataFlow = combine(
            habitDao.getAllHabits(),
            habitDao.getAllLogs(),
            habitDao.getUserProfile()
        ) { habits, allLogs, profile ->
            Triple(habits, allLogs, profile ?: UserProfileEntity())
        }
        val settingsFlow = combine(
            heartsEnabledFlow,
            currentDateStrFlow,
            streakThresholdFlow
        ) { heartsEnabled, dateStr, streakThreshold ->
            Triple(heartsEnabled, dateStr, streakThreshold)
        }
        return combine(baseDataFlow, settingsFlow) { (habits, allLogs, effectiveProfile), (heartsEnabled, dateStr, streakThreshold) ->
            val refDate = HabitLifecycle.parseDateToCalendar(dateStr)?.time ?: Date()
            calculateDynamicProgressStats(
                habits = habits,
                allLogs = allLogs,
                profile = effectiveProfile,
                referenceDate = refDate,
                heartsEnabled = heartsEnabled,
                streakThresholdPercent = streakThreshold
            )
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    fun isHabitScheduledOnDate(
        habit: HabitEntity,
        dateString: String,
        earliestLogDate: String? = null,
        includeBeforeCreated: Boolean = false
    ): Boolean {
        if (!includeBeforeCreated) {
            return HabitLifecycle.isHabitEligibleOnDate(habit, dateString, earliestLogDate)
        }
        val cal = HabitLifecycle.parseDateToCalendar(dateString) ?: return false
        val schedule = HabitLifecycle.resolveScheduleForDate(habit, dateString)
        return HabitLifecycle.isFrequencyScheduledOnDayOfWeek(schedule.frequency, cal.get(Calendar.DAY_OF_WEEK))
    }

    fun calculateSingleHabitStreak(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        targetDateStr: String
    ): Int {
        return HabitLifecycle.calculateSingleHabitStreaks(habit, logs, targetDateStr).first
    }

    private class PreparedHabitEval(
        val habit: HabitEntity,
        val effectiveStart: String,
        val inactiveRanges: List<HabitInactiveRange>,
        val scheduleVersions: List<HabitScheduleVersion>
    ) {
        fun isScheduledOn(dateStr: String, dayOfWeek: Int): Boolean {
            if (dateStr < effectiveStart) return false
            if (habit.isArchived && isValidIsoDate(habit.archivedAtDate) && dateStr >= habit.archivedAtDate) {
                return false
            }
            if (habit.isDeleted && isValidIsoDate(habit.deletedAtDate) && dateStr >= habit.deletedAtDate) {
                return false
            }
            if (inactiveRanges.any { it.contains(dateStr) }) return false

            val freq = resolveFrequency(dateStr)
            return HabitLifecycle.isFrequencyScheduledOnDayOfWeek(freq, dayOfWeek)
        }

        private fun resolveFrequency(dateStr: String): String {
            if (scheduleVersions.isEmpty()) return habit.frequency
            var chosen = scheduleVersions.first()
            for (v in scheduleVersions) {
                if (v.effectiveFromDate <= dateStr) {
                    chosen = v
                } else {
                    break
                }
            }
            return chosen.frequency
        }
    }

    private data class DailyEvalSummary(
        val scheduledCount: Int,
        val completedCount: Int,
        val explicitMissedCount: Int
    )

    private class DailyEvalCache(
        habits: List<HabitEntity>,
        private val logsByDate: Map<String, List<HabitLogEntity>>,
        earliestLogByHabit: Map<Long, String>
    ) {
        private val preparedHabits: List<PreparedHabitEval> = habits.map { h ->
            val resolvedStart = HabitLifecycle.resolveEffectiveStartDate(h)
            val earliestLog = earliestLogByHabit[h.id]
            val effectiveStart = if (earliestLog != null && isValidIsoDate(earliestLog) && earliestLog < resolvedStart) {
                earliestLog
            } else {
                resolvedStart
            }
            PreparedHabitEval(
                habit = h,
                effectiveStart = effectiveStart,
                inactiveRanges = HabitLifecycle.parseInactiveRanges(h.inactiveRanges),
                scheduleVersions = HabitLifecycle.parseScheduleHistory(h.scheduleHistory)
            )
        }
        private val cache = HashMap<String, DailyEvalSummary>(256)

        fun evaluate(dateStr: String, dayOfWeek: Int): DailyEvalSummary {
            cache[dateStr]?.let { return it }
            var scheduledCount = 0
            val scheduledIds = HashSet<Long>(preparedHabits.size * 2 + 1)
            for (ph in preparedHabits) {
                if (ph.isScheduledOn(dateStr, dayOfWeek)) {
                    scheduledCount++
                    scheduledIds.add(ph.habit.id)
                }
            }
            if (scheduledCount == 0) {
                val empty = DailyEvalSummary(0, 0, 0)
                cache[dateStr] = empty
                return empty
            }
            val dayLogs = logsByDate[dateStr]
            var completedCount = 0
            var explicitMissedCount = 0
            if (!dayLogs.isNullOrEmpty()) {
                val completedIds = HashSet<Long>(dayLogs.size * 2 + 1)
                val missedIds = HashSet<Long>(dayLogs.size * 2 + 1)
                for (log in dayLogs) {
                    if (log.habitId in scheduledIds) {
                        if (log.completed) {
                            completedIds.add(log.habitId)
                        } else if (log.isExplicitlyMissed) {
                            missedIds.add(log.habitId)
                        }
                    }
                }
                completedCount = completedIds.size
                for (id in missedIds) {
                    if (id !in completedIds) explicitMissedCount++
                }
            }
            val summary = DailyEvalSummary(scheduledCount, completedCount, explicitMissedCount)
            cache[dateStr] = summary
            return summary
        }
    }

    fun calculateDynamicProgressStats(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        profile: UserProfileEntity = UserProfileEntity(),
        referenceDate: Date = Date(),
        heartsEnabled: Boolean = true,
        streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
    ): ProgressStats {
        val safeThreshold = streakThresholdPercent.coerceIn(
            UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
            UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
        )
        val df = newDateFormat()
        val dayFormat = newDayOfWeekFormat()
        val shortFormat = newShortDateFormat()
        val monthYearFormat = newMonthYearFormat()

        val todayCal = normalizeCalendar(referenceDate)
        val todayStr = df.format(todayCal.time)

        val validHabitIds = habits.mapTo(HashSet(habits.size * 2 + 1)) { it.id }
        // Deduplicate logs by (habitId, dateString) keeping the most recent update, and exclude future-dated logs
        val dedupMap = HashMap<Pair<Long, String>, HabitLogEntity>(allLogs.size * 2 + 1)
        for (log in allLogs) {
            if (log.habitId in validHabitIds && isValidIsoDate(log.dateString) && log.dateString <= todayStr) {
                val key = log.habitId to log.dateString
                val existing = dedupMap[key]
                if (existing == null || log.completedAt >= existing.completedAt) {
                    dedupMap[key] = log
                }
            }
        }
        val deduplicatedLogs = dedupMap.values.toList()

        val completedLogs = deduplicatedLogs.filter { it.completed }
        val logsByDate = deduplicatedLogs.groupBy { it.dateString }
        val earliestLogByHabit = HashMap<Long, String>()
        for (log in completedLogs) {
            val prev = earliestLogByHabit[log.habitId]
            if (prev == null || log.dateString < prev) {
                earliestLogByHabit[log.habitId] = log.dateString
            }
        }

        val dailyEvalCache = DailyEvalCache(habits, logsByDate, earliestLogByHabit)

        val activeHabits = habits.filter { it.isActiveNow() }
        val activeLoggedDates = completedLogs.mapTo(HashSet()) { it.dateString }
        val hasSufficientHistory = completedLogs.isNotEmpty()
        val isNewUser = activeLoggedDates.size < 7

        // Streak & Recovery Lives Evaluation
        val streakEval = evaluateStreaksAndLivesInternal(
            habits = habits,
            logsByDate = logsByDate,
            dailyEvalCache = dailyEvalCache,
            todayStr = todayStr,
            heartsEnabled = heartsEnabled,
            maxLivesCount = profile.maxLivesCount,
            streakThresholdPercent = safeThreshold
        )

        // Persist exact reconciled milestones and lives asynchronously only when persisted state truly differs
        val reconciledMilestonesCsv = streakEval.allRewardedMilestones.sorted().joinToString(",")
        val reconciledConsumedCsv = streakEval.consumedLifeDates.sorted().joinToString(",")
        val targetLives = streakEval.livesRemaining.coerceIn(
            0,
            profile.maxLivesCount.coerceAtLeast(UserProfileEntity.MAX_LIVES_COUNT)
        )
        if (heartsEnabled && (
                reconciledMilestonesCsv != profile.rewardedMilestonesCsv ||
                    targetLives != profile.livesCount ||
                    reconciledConsumedCsv != profile.consumedLifeDatesCsv
                )
        ) {
            scope.launch(Dispatchers.IO) {
                val latestProfile = habitDao.getUserProfileSync() ?: profile
                val updatedLives = streakEval.livesRemaining.coerceIn(
                    0,
                    latestProfile.maxLivesCount.coerceAtLeast(UserProfileEntity.MAX_LIVES_COUNT)
                )
                if (latestProfile.livesCount != updatedLives ||
                    latestProfile.rewardedMilestonesCsv != reconciledMilestonesCsv ||
                    latestProfile.consumedLifeDatesCsv != reconciledConsumedCsv
                ) {
                    habitDao.insertOrUpdateUserProfile(
                        latestProfile.copy(
                            livesCount = updatedLives,
                            rewardedMilestonesCsv = reconciledMilestonesCsv,
                            consumedLifeDatesCsv = reconciledConsumedCsv,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        // Support between 3 and 10 active habits
        val maxHabitsAllowed = UserProfileEntity.MAX_HABITS_LIMIT
        val isHabitLimitUnlocked = activeHabits.size < maxHabitsAllowed

        if (habits.isEmpty()) {
            val emptyWeekly = CompletionRateStats(
                filter = CompletionRateFilter.WEEKLY,
                doneCount = 0,
                missedCount = 0,
                totalScheduledCount = 0,
                completionPercent = 0,
                periodLabel = "This Week",
                pendingCount = 0,
                hasActivity = false
            )
            val emptyMonthly = CompletionRateStats(
                filter = CompletionRateFilter.MONTHLY,
                doneCount = 0,
                missedCount = 0,
                totalScheduledCount = 0,
                completionPercent = 0,
                periodLabel = monthYearFormat.format(todayCal.time),
                pendingCount = 0,
                hasActivity = false
            )
            val emptyYearly = CompletionRateStats(
                filter = CompletionRateFilter.YEARLY,
                doneCount = 0,
                missedCount = 0,
                totalScheduledCount = 0,
                completionPercent = 0,
                periodLabel = "${todayCal.get(Calendar.YEAR)}",
                pendingCount = 0,
                hasActivity = false
            )
            return ProgressStats(
                completionRatePercent = 0,
                totalCompleted = 0,
                totalMissed = 0,
                totalScheduled = 0,
                currentStreakDays = 0,
                bestStreakDays = 0,
                streakThresholdPercent = safeThreshold,
                perfectDaysCount = 0,
                perfectStreakDays = 0,
                livesCount = profile.livesCount.coerceIn(0, profile.maxLivesCount.coerceAtLeast(UserProfileEntity.MAX_LIVES_COUNT)),
                maxLivesCount = profile.maxLivesCount,
                lifeRewardsEarned = 0,
                daysUntilNextLifeReward = UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD,
                hasSufficientHistory = false,
                isNewUser = true,
                isHabitLimitUnlocked = isHabitLimitUnlocked,
                maxHabitsAllowed = maxHabitsAllowed,
                activeHabitCount = 0,
                weeklyProgress = buildWeeklyDays(dailyEvalCache, todayCal, df, dayFormat),
                trendPoints = emptyList(),
                heatmapGrid = buildFullHeatmapGrid(dailyEvalCache, todayCal, df, safeThreshold),
                currentMonthHeatmap = buildCurrentMonthHeatmap(dailyEvalCache, todayCal, df, safeThreshold),
                currentMonthTitle = monthYearFormat.format(todayCal.time),
                weeklyCompletionStats = emptyWeekly,
                monthlyCompletionStats = emptyMonthly,
                yearlyCompletionStats = emptyYearly,
                categoryStats = emptyList()
            )
        }

        // 1. Weekly Progress Bar Data (Current Week Mon..Sun)
        val weeklyList = buildWeeklyDays(dailyEvalCache, todayCal, df, dayFormat)

        // 2. Line Chart Trend Points (Past 14 days up to today)
        val trendPoints = buildTrendPoints(dailyEvalCache, todayCal, df, shortFormat, safeThreshold)

        // 3. Full GitHub-style Heatmap Grid & Current Month Calendar Heatmap
        val heatmapGrid = buildFullHeatmapGrid(dailyEvalCache, todayCal, df, safeThreshold)
        val currentMonthHeatmap = buildCurrentMonthHeatmap(dailyEvalCache, todayCal, df, safeThreshold)

        // 4. Filtered Completion Rate Stats (Weekly, Monthly, Yearly)
        val weeklyStats = calculateCompletionStatsForFilterInternal(
            filter = CompletionRateFilter.WEEKLY,
            hasHabits = true,
            dailyEvalCache = dailyEvalCache,
            referenceDate = todayCal.time
        )
        val monthlyStats = calculateCompletionStatsForFilterInternal(
            filter = CompletionRateFilter.MONTHLY,
            hasHabits = true,
            dailyEvalCache = dailyEvalCache,
            referenceDate = todayCal.time
        )
        val yearlyStats = calculateCompletionStatsForFilterInternal(
            filter = CompletionRateFilter.YEARLY,
            hasHabits = true,
            dailyEvalCache = dailyEvalCache,
            referenceDate = todayCal.time
        )

        // 5. Category breakdown (includes historical completions for archived/deleted habits)
        val categoryStats = habits.groupBy { it.category }.mapNotNull { (catName, catHabits) ->
            val catIds = catHabits.mapTo(HashSet()) { it.id }
            val activeInCat = catHabits.count { it.isActiveNow() }
            val completedInCat = completedLogs.count { it.habitId in catIds }
            if (activeInCat == 0 && completedInCat == 0) {
                null
            } else {
                CategoryStat(
                    name = catName,
                    count = activeInCat,
                    completedCount = completedInCat
                )
            }
        }

        // 6. Log type breakdown (Minutes, Points, Chapters, Done / Missed, Ideas, Problems, Check-off)
        val logTypeSummaries = buildLogTypeSummaries(habits, deduplicatedLogs)

        return ProgressStats(
            completionRatePercent = monthlyStats.completionPercent,
            totalCompleted = monthlyStats.doneCount,
            totalMissed = monthlyStats.missedCount,
            totalScheduled = monthlyStats.totalScheduledCount,
            currentStreakDays = streakEval.currentStreakDays,
            bestStreakDays = streakEval.bestStreakDays,
            streakThresholdPercent = safeThreshold,
            perfectDaysCount = streakEval.perfectDaysCount,
            perfectStreakDays = streakEval.perfectStreakDays,
            livesCount = streakEval.livesRemaining,
            maxLivesCount = profile.maxLivesCount,
            lifeRewardsEarned = streakEval.allRewardedMilestones.size,
            daysUntilNextLifeReward = streakEval.daysUntilNextReward,
            hasSufficientHistory = hasSufficientHistory,
            isNewUser = isNewUser,
            isHabitLimitUnlocked = isHabitLimitUnlocked,
            maxHabitsAllowed = maxHabitsAllowed,
            activeHabitCount = activeHabits.size,
            weeklyProgress = weeklyList,
            trendPoints = trendPoints,
            heatmapGrid = heatmapGrid,
            currentMonthHeatmap = currentMonthHeatmap,
            currentMonthTitle = monthYearFormat.format(todayCal.time),
            weeklyCompletionStats = weeklyStats,
            monthlyCompletionStats = monthlyStats,
            yearlyCompletionStats = yearlyStats,
            categoryStats = categoryStats,
            logTypeSummaries = logTypeSummaries
        )
    }

    fun buildLogTypeSummaries(
        habits: List<HabitEntity>,
        validLogs: List<HabitLogEntity>
    ): List<LogTypeSummary> {
        if (habits.isEmpty()) return emptyList()
        val habitsByType = habits.groupBy { it.resolvedLogType() }
        val logsByHabitId = validLogs.groupBy { it.habitId }
        return HabitLogType.entries.mapNotNull { type ->
            val typeHabits = habitsByType[type].orEmpty()
            if (typeHabits.isEmpty()) return@mapNotNull null
            val activeCount = typeHabits.count { it.isActiveNow() }
            val typeLogs = typeHabits.flatMap { logsByHabitId[it.id].orEmpty() }
            if (activeCount == 0 && typeLogs.isEmpty()) return@mapNotNull null

            val completedEntries = typeLogs.count { it.completed }
            val missedEntries = typeLogs.count { it.isExplicitlyMissed }
            val totalValue = if (type.isQuantitative) {
                typeLogs.sumOf { log ->
                    if (log.logValue > 0) {
                        log.logValue
                    } else if (log.completed) {
                        val habit = typeHabits.firstOrNull { it.id == log.habitId }
                        val snap = log.targetSnapshot.takeIf { it > 0 }
                        snap ?: habit?.resolvedTargetValue() ?: 1
                    } else {
                        0
                    }
                }
            } else {
                completedEntries
            }
            LogTypeSummary(
                logType = type,
                habitCount = if (activeCount > 0) activeCount else typeHabits.size,
                totalLoggedValue = totalValue,
                completedEntries = completedEntries,
                missedEntries = missedEntries
            )
        }
    }

    data class StreakEvaluationResult(
        val currentStreakDays: Int,
        val bestStreakDays: Int,
        val perfectDaysCount: Int,
        val perfectStreakDays: Int,
        val livesRemaining: Int,
        val daysUntilNextReward: Int,
        val allRewardedMilestones: Set<String>,
        val consumedLifeDates: Set<String>
    )

    fun evaluateStreaksAndLives(
        habits: List<HabitEntity>,
        logsByDate: Map<String, List<HabitLogEntity>>,
        earliestLogByHabit: Map<Long, String>,
        existingRewardedMilestones: Set<String>,
        todayStr: String,
        heartsEnabled: Boolean = true,
        maxLivesCount: Int = UserProfileEntity.MAX_LIVES_COUNT,
        streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
    ): StreakEvaluationResult {
        val dailyEvalCache = DailyEvalCache(habits, logsByDate, earliestLogByHabit)
        return evaluateStreaksAndLivesInternal(
            habits = habits,
            logsByDate = logsByDate,
            dailyEvalCache = dailyEvalCache,
            todayStr = todayStr,
            heartsEnabled = heartsEnabled,
            maxLivesCount = maxLivesCount,
            streakThresholdPercent = streakThresholdPercent
        )
    }

    private fun evaluateStreaksAndLivesInternal(
        habits: List<HabitEntity>,
        logsByDate: Map<String, List<HabitLogEntity>>,
        dailyEvalCache: DailyEvalCache,
        todayStr: String,
        heartsEnabled: Boolean = true,
        maxLivesCount: Int = UserProfileEntity.MAX_LIVES_COUNT,
        streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
    ): StreakEvaluationResult {
        val df = newDateFormat()
        val safeThreshold = streakThresholdPercent.coerceIn(
            UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
            UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
        )
        val effectiveMaxLives = maxLivesCount.coerceAtLeast(UserProfileEntity.MAX_LIVES_COUNT)
        // Compute milestones deterministically from valid history up to todayStr
        // and enforce strict same-day reward deduplication via rewardedDates.
        val rewardedMilestones = mutableSetOf<String>()
        val rewardedDates = mutableSetOf<String>()
        val consumedDates = mutableSetOf<String>()

        if (habits.isEmpty()) {
            return StreakEvaluationResult(
                currentStreakDays = 0,
                bestStreakDays = 0,
                perfectDaysCount = 0,
                perfectStreakDays = 0,
                livesRemaining = UserProfileEntity.INITIAL_LIVES_COUNT.coerceIn(0, effectiveMaxLives),
                daysUntilNextReward = UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD,
                allRewardedMilestones = emptySet(),
                consumedLifeDates = emptySet()
            )
        }

        // Only consider completed logs on or before todayStr (ignore future-dated logs)
        val completedDates = logsByDate
            .filter { (dStr, logs) -> dStr <= todayStr && logs.any { it.completed } }
            .keys
            .sorted()

        // If threshold is 0% and user has habits with no logs yet, still avoid inventing phantom streaks before any activity
        if (completedDates.isEmpty()) {
            return StreakEvaluationResult(
                currentStreakDays = 0,
                bestStreakDays = 0,
                perfectDaysCount = 0,
                perfectStreakDays = 0,
                livesRemaining = UserProfileEntity.INITIAL_LIVES_COUNT.coerceIn(0, effectiveMaxLives),
                daysUntilNextReward = UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD,
                allRewardedMilestones = emptySet(),
                consumedLifeDates = emptySet()
            )
        }

        val firstDateStr = completedDates.first()
        val startCal = parseDateToNormalizedCalendar(firstDateStr, df) ?: normalizeCalendar(Date())
        val endCal = parseDateToNormalizedCalendar(todayStr, df) ?: normalizeCalendar(Date())

        var runningStreak = 0
        var bestStreak = 0
        var consecutiveUnassisted = 0
        var streakBlockStart = firstDateStr

        var perfectDaysCount = 0
        var runningPerfectStreak = 0

        val cursor = startCal.clone() as Calendar
        while (!cursor.after(endCal)) {
            val dStr = df.format(cursor.time)
            val eval = dailyEvalCache.evaluate(dStr, cursor.get(Calendar.DAY_OF_WEEK))
            val scheduledCount = eval.scheduledCount

            // Days with 0 scheduled habits neither break nor increment streaks and consume no lives
            if (scheduledCount > 0) {
                val completedCount = eval.completedCount

                // Exact integer check avoids float inaccuracy at threshold boundaries (e.g., 7/10 -> 700 >= 700)
                val meetsStreakThreshold = if (safeThreshold == 0) {
                    true
                } else {
                    completedCount * 100 >= scheduledCount * safeThreshold
                }
                val isPerfectDay = completedCount >= scheduledCount

                if (isPerfectDay) {
                    perfectDaysCount++
                    runningPerfectStreak++
                } else if (dStr < todayStr) {
                    runningPerfectStreak = 0
                }

                if (meetsStreakThreshold) {
                    if (runningStreak == 0) {
                        streakBlockStart = dStr
                    }
                    runningStreak++
                    consecutiveUnassisted++
                    if (runningStreak > bestStreak) {
                        bestStreak = runningStreak
                    }

                    if (heartsEnabled &&
                        consecutiveUnassisted > 0 &&
                        consecutiveUnassisted % UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD == 0 &&
                        rewardedDates.add(dStr)
                    ) {
                        val milestoneKey = "period_${streakBlockStart}_m${consecutiveUnassisted}_$dStr"
                        rewardedMilestones.add(milestoneKey)
                    }
                } else if (dStr < todayStr) {
                    // Missed finished day in the past after user started tracking
                    consecutiveUnassisted = 0
                    val availableLives = (UserProfileEntity.INITIAL_LIVES_COUNT + rewardedMilestones.size - consumedDates.size)
                        .coerceIn(0, effectiveMaxLives)
                    if (heartsEnabled && runningStreak > 0 && availableLives > 0) {
                        // Consume 1 recovery life to protect streak when Hearts system is enabled
                        consumedDates.add(dStr)
                    } else {
                        runningStreak = 0
                    }
                }
            }
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }

        val livesRemaining = (UserProfileEntity.INITIAL_LIVES_COUNT + rewardedMilestones.size - consumedDates.size)
            .coerceIn(0, effectiveMaxLives)
        val daysUntilNextReward = UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD -
            (consecutiveUnassisted % UserProfileEntity.STREAK_DAYS_FOR_LIFE_REWARD)

        return StreakEvaluationResult(
            currentStreakDays = runningStreak,
            bestStreakDays = maxOf(bestStreak, runningStreak),
            perfectDaysCount = perfectDaysCount,
            perfectStreakDays = runningPerfectStreak,
            livesRemaining = livesRemaining,
            daysUntilNextReward = daysUntilNextReward,
            allRewardedMilestones = rewardedMilestones,
            consumedLifeDates = consumedDates
        )
    }

    /**
     * Strict single source of truth for scheduled habits on [dateStr].
     * Never falls back to pre-creation dates or unscheduled days.
     */
    internal fun getScheduledHabitsForEvaluation(
        habits: List<HabitEntity>,
        dateStr: String,
        earliestLogByHabit: Map<Long, String>
    ): List<HabitEntity> {
        return habits.filter { habit ->
            HabitLifecycle.isHabitEligibleOnDate(
                habit = habit,
                dateString = dateStr,
                earliestLogDate = earliestLogByHabit[habit.id]
            )
        }
    }

    fun calculateCompletionStatsForFilter(
        filter: CompletionRateFilter,
        habits: List<HabitEntity>,
        logsByDate: Map<String, List<HabitLogEntity>>,
        earliestLogByHabit: Map<Long, String>,
        referenceDate: Date = Date()
    ): CompletionRateStats {
        val dailyEvalCache = DailyEvalCache(habits, logsByDate, earliestLogByHabit)
        return calculateCompletionStatsForFilterInternal(
            filter = filter,
            hasHabits = habits.isNotEmpty(),
            dailyEvalCache = dailyEvalCache,
            referenceDate = referenceDate
        )
    }

    private fun calculateCompletionStatsForFilterInternal(
        filter: CompletionRateFilter,
        hasHabits: Boolean,
        dailyEvalCache: DailyEvalCache,
        referenceDate: Date = Date()
    ): CompletionRateStats {
        val df = newDateFormat()
        val shortFormat = newShortDateFormat()
        val monthYearFormat = newMonthYearFormat()
        val todayCal = normalizeCalendar(referenceDate)
        val todayStr = df.format(todayCal.time)
        val startCal = todayCal.clone() as Calendar

        val periodLabel = when (filter) {
            CompletionRateFilter.WEEKLY -> {
                val dow = startCal.get(Calendar.DAY_OF_WEEK)
                val diffFromMon = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
                startCal.add(Calendar.DAY_OF_YEAR, -diffFromMon)
                "${shortFormat.format(startCal.time)} – ${shortFormat.format(todayCal.time)}"
            }
            CompletionRateFilter.MONTHLY -> {
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                monthYearFormat.format(todayCal.time)
            }
            CompletionRateFilter.YEARLY -> {
                startCal.set(Calendar.MONTH, Calendar.JANUARY)
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                "Year ${todayCal.get(Calendar.YEAR)}"
            }
        }

        if (!hasHabits) {
            return CompletionRateStats(
                filter = filter,
                doneCount = 0,
                missedCount = 0,
                totalScheduledCount = 0,
                completionPercent = 0,
                periodLabel = periodLabel,
                pendingCount = 0,
                hasActivity = false
            )
        }

        var doneCount = 0
        var missedCount = 0
        var pendingCount = 0
        var totalScheduled = 0

        val cursor = startCal.clone() as Calendar
        // Stop at todayCal so future days in an incomplete period are NEVER counted as missed
        while (!cursor.after(todayCal)) {
            val dStr = df.format(cursor.time)
            val eval = dailyEvalCache.evaluate(dStr, cursor.get(Calendar.DAY_OF_WEEK))
            val completedOnDay = eval.completedCount
            val uncompletedOnDay = (eval.scheduledCount - completedOnDay).coerceAtLeast(0)

            doneCount += completedOnDay
            totalScheduled += eval.scheduledCount

            if (dStr < todayStr) {
                // Finished past days: all uncompleted scheduled habits count as missed
                missedCount += uncompletedOnDay
            } else {
                // Today (in-progress day): only explicitly missed habits count as missed; rest are pending
                missedCount += eval.explicitMissedCount
                pendingCount += (uncompletedOnDay - eval.explicitMissedCount).coerceAtLeast(0)
            }

            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }

        val hasActivity = totalScheduled > 0
        val completionPercent = if (hasActivity) {
            ((doneCount.toFloat() / totalScheduled.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        return CompletionRateStats(
            filter = filter,
            doneCount = doneCount,
            missedCount = missedCount,
            totalScheduledCount = totalScheduled,
            completionPercent = completionPercent,
            periodLabel = periodLabel,
            pendingCount = pendingCount,
            hasActivity = hasActivity
        )
    }

    fun calculateHeatmapLevel(
        completed: Int,
        scheduled: Int,
        streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT
    ): Int {
        if (completed <= 0 || scheduled <= 0) return 0
        val safeThreshold = streakThresholdPercent.coerceIn(0, 100)
        val percentX100 = completed * 100
        return when {
            completed >= scheduled -> 4           // 100% Perfect Day
            safeThreshold in 1..99 && percentX100 >= scheduled * safeThreshold -> 3
            percentX100 >= scheduled * 40 -> 2    // Medium
            else -> 1                             // Low
        }
    }

    private fun buildCurrentMonthHeatmap(
        dailyEvalCache: DailyEvalCache,
        todayCal: Calendar,
        df: SimpleDateFormat,
        streakThresholdPercent: Int
    ): List<MonthHeatmapDay> {
        val result = ArrayList<MonthHeatmapDay>(42)
        val todayStr = df.format(todayCal.time)
        val displayMonth = todayCal.get(Calendar.MONTH)

        val cal = todayCal.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDow = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMon = if (firstDow == Calendar.SUNDAY) 6 else firstDow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -diffFromMon)

        // Generate 6 weeks (42 cells) or 5 weeks if month fits cleanly
        for (week in 0 until 6) {
            val weekFirstInMonth = cal.get(Calendar.MONTH) == displayMonth
            if (week == 5 && !weekFirstInMonth) break
            for (dowIndex in 0 until 7) {
                val dStr = df.format(cal.time)
                val isCurrentMonth = cal.get(Calendar.MONTH) == displayMonth
                val isFuture = dStr > todayStr
                val eval = if (isFuture) {
                    DailyEvalSummary(0, 0, 0)
                } else {
                    dailyEvalCache.evaluate(dStr, cal.get(Calendar.DAY_OF_WEEK))
                }
                val level = if (isFuture) 0 else calculateHeatmapLevel(
                    eval.completedCount,
                    eval.scheduledCount,
                    streakThresholdPercent
                )

                result.add(
                    MonthHeatmapDay(
                        dateString = dStr,
                        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                        dayOfWeekIndex = dowIndex,
                        isCurrentMonth = isCurrentMonth,
                        isToday = dStr == todayStr,
                        isFuture = isFuture,
                        completedCount = eval.completedCount,
                        scheduledCount = eval.scheduledCount,
                        level = level
                    )
                )
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return result
    }

    private fun buildFullHeatmapGrid(
        dailyEvalCache: DailyEvalCache,
        todayCal: Calendar,
        df: SimpleDateFormat,
        streakThresholdPercent: Int
    ): List<List<HeatmapCell>> {
        val grid = List(7) { ArrayList<HeatmapCell>(28) }
        val heatCal = todayCal.clone() as Calendar
        heatCal.add(Calendar.DAY_OF_YEAR, -180)
        val dow = heatCal.get(Calendar.DAY_OF_WEEK)
        val diffFromMon = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        heatCal.add(Calendar.DAY_OF_YEAR, -diffFromMon)

        while (!heatCal.after(todayCal)) {
            val dStr = df.format(heatCal.time)
            val dayOfWeek = heatCal.get(Calendar.DAY_OF_WEEK)
            val rowIndex = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
            val eval = dailyEvalCache.evaluate(dStr, dayOfWeek)
            val level = calculateHeatmapLevel(eval.completedCount, eval.scheduledCount, streakThresholdPercent)

            grid[rowIndex].add(
                HeatmapCell(
                    dateString = dStr,
                    level = level,
                    completedCount = eval.completedCount,
                    totalCount = eval.scheduledCount
                )
            )
            heatCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return grid
    }

    private fun buildWeeklyDays(
        dailyEvalCache: DailyEvalCache,
        todayCal: Calendar,
        df: SimpleDateFormat,
        dayFormat: SimpleDateFormat
    ): List<DayCompletion> {
        val list = ArrayList<DayCompletion>(7)
        val todayStr = df.format(todayCal.time)
        val cal = todayCal.clone() as Calendar
        val currentDow = cal.get(Calendar.DAY_OF_WEEK)
        val diffFromMon = if (currentDow == Calendar.SUNDAY) 6 else currentDow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -diffFromMon)

        for (i in 0..6) {
            val dStr = df.format(cal.time)
            val dayName = dayFormat.format(cal.time)
            val isFuture = dStr > todayStr
            val eval = if (isFuture) {
                DailyEvalSummary(0, 0, 0)
            } else {
                dailyEvalCache.evaluate(dStr, cal.get(Calendar.DAY_OF_WEEK))
            }
            list.add(
                DayCompletion(
                    dayOfWeek = dayName,
                    dateString = dStr,
                    completedCount = eval.completedCount,
                    targetCount = eval.scheduledCount
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    private fun buildTrendPoints(
        dailyEvalCache: DailyEvalCache,
        todayCal: Calendar,
        df: SimpleDateFormat,
        shortFormat: SimpleDateFormat,
        streakThresholdPercent: Int
    ): List<TrendPoint> {
        val points = ArrayList<TrendPoint>(14)
        val safeThreshold = streakThresholdPercent.coerceIn(0, 100)
        val cal = todayCal.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, -13) // 14-day trend window ending today

        for (i in 0 until 14) {
            val dStr = df.format(cal.time)
            val label = shortFormat.format(cal.time)
            val eval = dailyEvalCache.evaluate(dStr, cal.get(Calendar.DAY_OF_WEEK))
            val pct = if (eval.scheduledCount > 0) {
                ((eval.completedCount.toFloat() / eval.scheduledCount.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            val metThreshold = eval.scheduledCount > 0 && (
                safeThreshold == 0 || eval.completedCount * 100 >= eval.scheduledCount * safeThreshold
                )
            points.add(
                TrendPoint(
                    dateString = dStr,
                    shortLabel = label,
                    completionPercent = pct,
                    completedCount = eval.completedCount,
                    scheduledCount = eval.scheduledCount,
                    metStreakThreshold = metThreshold,
                    isPerfectDay = eval.scheduledCount > 0 && eval.completedCount >= eval.scheduledCount
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return points
    }

    suspend fun toggleHabit(habitId: Long, dateString: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            require(isValidIsoDate(dateString)) { "Invalid date format: '$dateString'." }
            val habit = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val scheduleForDate = HabitLifecycle.resolveScheduleForDate(habit, dateString)
            val defaultTarget = scheduleForDate.resolvedTargetValue()
            val currentLog = habitDao.getLogForHabitAndDateSync(habitId, dateString)
            val logUid = "${habitId}_${dateString}"
            val newCompletedState = if (currentLog == null) {
                habitDao.insertLog(
                    HabitLogEntity(
                        habitId = habitId,
                        dateString = dateString,
                        completed = true,
                        completedAt = System.currentTimeMillis(),
                        logValue = defaultTarget,
                        logStatus = HabitLogType.STATUS_DONE,
                        targetSnapshot = defaultTarget,
                        logUid = logUid
                    )
                )
                true
            } else {
                val toggled = !currentLog.completed
                habitDao.insertLog(
                    currentLog.copy(
                        completed = toggled,
                        completedAt = System.currentTimeMillis(),
                        logValue = if (toggled) maxOf(currentLog.logValue, defaultTarget) else 0,
                        logStatus = if (toggled) HabitLogType.STATUS_DONE else "",
                        targetSnapshot = defaultTarget,
                        logUid = currentLog.logUid.ifBlank { logUid }
                    )
                )
                toggled
            }
            scheduleAsyncMirrorBackup()
            newCompletedState
        }
    }

    suspend fun logHabitProgress(
        habitId: Long,
        dateString: String,
        logValue: Int,
        completed: Boolean,
        logNote: String = "",
        logStatus: String = ""
    ): Result<HabitLogEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(isValidIsoDate(dateString)) { "Invalid date format: '$dateString'." }
            val habit = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val scheduleForDate = HabitLifecycle.resolveScheduleForDate(habit, dateString)
            val logType = scheduleForDate.resolvedLogType()
            val effectiveTarget = scheduleForDate.resolvedTargetValue()
            val validatedValue = HabitLogType.validateLogValue(logType, logValue).getOrThrow()
            val cleanNote = logNote.trim().take(HabitLogType.MAX_LOG_NOTE_LENGTH)

            // Quantitative habits strictly require reaching the date's target value to count as completed
            val resolvedCompleted = when {
                logType == HabitLogType.DONE_MISSED ->
                    completed && !logStatus.equals(HabitLogType.STATUS_MISSED, ignoreCase = true)
                logType.isQuantitative -> validatedValue >= effectiveTarget
                else -> completed
            }
            val resolvedStatus = when {
                logType == HabitLogType.DONE_MISSED && !resolvedCompleted -> HabitLogType.STATUS_MISSED
                resolvedCompleted -> HabitLogType.STATUS_DONE
                else -> logStatus.trim().uppercase()
            }
            val finalValue = when {
                logType.isQuantitative -> validatedValue
                resolvedCompleted -> 1
                else -> 0
            }

            val logUid = "${habitId}_${dateString}"
            val existing = habitDao.getLogForHabitAndDateSync(habitId, dateString)
            val entity = if (existing != null) {
                existing.copy(
                    completed = resolvedCompleted,
                    completedAt = System.currentTimeMillis(),
                    logValue = finalValue,
                    logNote = cleanNote,
                    logStatus = resolvedStatus,
                    targetSnapshot = effectiveTarget,
                    logUid = existing.logUid.ifBlank { logUid }
                )
            } else {
                HabitLogEntity(
                    habitId = habitId,
                    dateString = dateString,
                    completed = resolvedCompleted,
                    completedAt = System.currentTimeMillis(),
                    logValue = finalValue,
                    logNote = cleanNote,
                    logStatus = resolvedStatus,
                    targetSnapshot = effectiveTarget,
                    logUid = logUid
                )
            }
            habitDao.insertLog(entity)
            scheduleAsyncMirrorBackup()
            entity
        }
    }

    suspend fun addHabit(habit: HabitEntity): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = habit.title.trim()
            val cleanSubtitle = habit.subtitle.trim()
            val cleanCategory = habit.category.trim().ifEmpty { "Productivity" }
            val cleanFrequency = habit.frequency.trim().take(MAX_FREQUENCY_LENGTH).ifEmpty { "Daily" }
            val resolvedLogType = HabitLogType.fromId(habit.logType)
            val validatedTarget = HabitLogType.validateTarget(resolvedLogType, habit.targetValue).getOrThrow()
            val cleanDuration = habit.goalDuration.trim().ifEmpty {
                resolvedLogType.formatTargetGoal(validatedTarget)
            }

            validateHabitFields(cleanTitle, cleanSubtitle, cleanCategory, cleanDuration)

            val allCurrentHabits = habitDao.getAllHabitsList()
            val activeHabits = allCurrentHabits.filter { it.isActiveNow() }

            // Check duplicate title among active habits
            val duplicate = activeHabits.find {
                it.title.trim().equals(cleanTitle, ignoreCase = true) && it.id != habit.id
            }
            if (duplicate != null) {
                throw IllegalArgumentException("A habit named '$cleanTitle' already exists.")
            }

            // Enforce 3 to 10 active habit entry limit (maximum 10 active habits)
            if (activeHabits.size >= UserProfileEntity.MAX_HABITS_LIMIT) {
                throw IllegalStateException(
                    "You can track between ${UserProfileEntity.MIN_HABITS_COUNT} and ${UserProfileEntity.MAX_HABITS_LIMIT} habits (maximum ${UserProfileEntity.MAX_HABITS_LIMIT} reached)."
                )
            }

            val effectiveStart = if (isValidIsoDate(habit.effectiveStartDate)) {
                habit.effectiveStartDate.trim()
            } else {
                getTodayDateString(Date(habit.createdAt))
            }

            val initialHistory = if (habit.scheduleHistory.isNotBlank()) {
                habit.scheduleHistory
            } else {
                HabitLifecycle.serializeScheduleHistory(
                    listOf(
                        HabitScheduleVersion(
                            effectiveFromDate = effectiveStart,
                            frequency = cleanFrequency,
                            targetValue = validatedTarget,
                            logType = resolvedLogType.id
                        )
                    )
                )
            }

            val nextOrderIndex = (allCurrentHabits.maxOfOrNull { it.orderIndex } ?: -1) + 1
            val id = habitDao.insertHabit(
                habit.copy(
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    category = cleanCategory,
                    goalDuration = cleanDuration,
                    frequency = cleanFrequency,
                    logType = resolvedLogType.id,
                    targetValue = validatedTarget,
                    orderIndex = nextOrderIndex,
                    effectiveStartDate = effectiveStart,
                    scheduleHistory = initialHistory
                )
            )
            backupManager.createSnapshotJson()
            id
        }
    }

    suspend fun reorderHabits(orderedIds: List<Long>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val currentHabits = habitDao.getAllHabitsList()
            if (currentHabits.isEmpty()) return@runCatching
            val habitById = currentHabits.associateBy { it.id }
            val reordered = mutableListOf<HabitEntity>()
            val seen = mutableSetOf<Long>()

            orderedIds.forEach { id ->
                val habit = habitById[id]
                if (habit != null && seen.add(id)) {
                    reordered.add(habit)
                }
            }
            // Append any habits not explicitly included in orderedIds in their previous relative order
            currentHabits.forEach { habit ->
                if (seen.add(habit.id)) {
                    reordered.add(habit)
                }
            }

            val updated = reordered.mapIndexed { index, habit ->
                habit.copy(orderIndex = index)
            }
            habitDao.updateHabits(updated)
            scheduleAsyncMirrorBackup()
            Unit
        }
    }

    suspend fun updateHabit(habit: HabitEntity, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = habit.title.trim()
            val cleanSubtitle = habit.subtitle.trim()
            val cleanCategory = habit.category.trim().ifEmpty { "Productivity" }
            val cleanFrequency = habit.frequency.trim().take(MAX_FREQUENCY_LENGTH).ifEmpty { "Daily" }
            val resolvedLogType = HabitLogType.fromId(habit.logType)
            val validatedTarget = HabitLogType.validateTarget(resolvedLogType, habit.targetValue).getOrThrow()
            val cleanDuration = habit.goalDuration.trim().ifEmpty {
                resolvedLogType.formatTargetGoal(validatedTarget)
            }

            validateHabitFields(cleanTitle, cleanSubtitle, cleanCategory, cleanDuration)

            val activeHabits = habitDao.getAllHabitsList().filter { it.isActiveNow() }
            val duplicate = activeHabits.find {
                it.title.trim().equals(cleanTitle, ignoreCase = true) && it.id != habit.id
            }
            if (duplicate != null) {
                throw IllegalArgumentException("Another habit named '$cleanTitle' already exists.")
            }

            // Preserve creation metadata, lifecycle flags, and append schedule/target changes prospectively
            val existing = habitDao.getHabitByIdSync(habit.id)
            val preservedCreatedAt = existing?.createdAt ?: habit.createdAt
            val preservedOrderIndex = existing?.orderIndex ?: habit.orderIndex
            val preservedStart = existing?.effectiveStartDate?.takeIf { isValidIsoDate(it) }
                ?: habit.effectiveStartDate.takeIf { isValidIsoDate(it) }
                ?: getTodayDateString(Date(preservedCreatedAt))

            val candidate = habit.copy(
                title = cleanTitle,
                subtitle = cleanSubtitle,
                category = cleanCategory,
                goalDuration = cleanDuration,
                frequency = cleanFrequency,
                logType = resolvedLogType.id,
                targetValue = validatedTarget,
                orderIndex = preservedOrderIndex,
                createdAt = preservedCreatedAt,
                effectiveStartDate = preservedStart,
                isArchived = existing?.isArchived ?: habit.isArchived,
                archivedAtDate = existing?.archivedAtDate ?: habit.archivedAtDate,
                isDeleted = existing?.isDeleted ?: habit.isDeleted,
                deletedAtDate = existing?.deletedAtDate ?: habit.deletedAtDate,
                inactiveRanges = existing?.inactiveRanges ?: habit.inactiveRanges
            )

            val updatedScheduleHistory = if (existing != null) {
                HabitLifecycle.appendScheduleVersion(
                    existing = existing,
                    updated = candidate,
                    effectiveFromDate = getTodayDateString(referenceDate)
                )
            } else {
                candidate.scheduleHistory
            }

            habitDao.updateHabit(candidate.copy(scheduleHistory = updatedScheduleHistory))
            backupManager.createSnapshotJson()
            Unit
        }
    }

    /**
     * Soft-deletes a habit from [referenceDate] forward so all previously recorded activity,
     * streaks, and analytics remain intact and the habit can be recovered via Undo/Restore.
     */
    suspend fun deleteHabit(habitId: Long, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val deleteDateStr = getTodayDateString(referenceDate)
            val updatedRanges = HabitLifecycle.parseInactiveRanges(existing.inactiveRanges) +
                HabitInactiveRange(startDate = deleteDateStr, endDate = "")
            habitDao.updateHabit(
                existing.copy(
                    isDeleted = true,
                    deletedAtDate = deleteDateStr,
                    reminderEnabled = false,
                    inactiveRanges = HabitLifecycle.serializeInactiveRanges(updatedRanges)
                )
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun restoreDeletedHabit(habitId: Long, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val activeHabits = habitDao.getAllHabitsList().filter { it.isActiveNow() }
            if (activeHabits.size >= UserProfileEntity.MAX_HABITS_LIMIT) {
                throw IllegalStateException(
                    "Cannot restore habit: maximum ${UserProfileEntity.MAX_HABITS_LIMIT} active habits reached."
                )
            }
            val restoreDateStr = getTodayDateString(referenceDate)
            val closeDateStr = HabitLifecycle.addDays(restoreDateStr, -1)
            val updatedRanges = HabitLifecycle.closeOpenInactiveRanges(existing.inactiveRanges, closeDateStr)
            habitDao.updateHabit(
                existing.copy(
                    isDeleted = false,
                    deletedAtDate = "",
                    isArchived = false,
                    archivedAtDate = "",
                    inactiveRanges = updatedRanges
                )
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun archiveHabit(habitId: Long, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val archiveDateStr = getTodayDateString(referenceDate)
            val updatedRanges = HabitLifecycle.parseInactiveRanges(existing.inactiveRanges) +
                HabitInactiveRange(startDate = archiveDateStr, endDate = "")
            habitDao.updateHabit(
                existing.copy(
                    isArchived = true,
                    archivedAtDate = archiveDateStr,
                    reminderEnabled = false,
                    inactiveRanges = HabitLifecycle.serializeInactiveRanges(updatedRanges)
                )
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun restoreArchivedHabit(habitId: Long, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val activeHabits = habitDao.getAllHabitsList().filter { it.isActiveNow() }
            if (activeHabits.size >= UserProfileEntity.MAX_HABITS_LIMIT) {
                throw IllegalStateException(
                    "Cannot restore habit: maximum ${UserProfileEntity.MAX_HABITS_LIMIT} active habits reached."
                )
            }
            val restoreDateStr = getTodayDateString(referenceDate)
            val closeDateStr = HabitLifecycle.addDays(restoreDateStr, -1)
            val updatedRanges = HabitLifecycle.closeOpenInactiveRanges(existing.inactiveRanges, closeDateStr)
            habitDao.updateHabit(
                existing.copy(
                    isArchived = false,
                    archivedAtDate = "",
                    inactiveRanges = updatedRanges
                )
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun pauseHabit(
        habitId: Long,
        startDateStr: String,
        endDateStr: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(isValidIsoDate(startDateStr)) { "Invalid pause start date." }
            if (endDateStr.isNotBlank()) {
                require(isValidIsoDate(endDateStr) && endDateStr >= startDateStr) {
                    "Pause end date must be on or after start date."
                }
            }
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val updatedRanges = HabitLifecycle.parseInactiveRanges(existing.inactiveRanges) +
                HabitInactiveRange(startDate = startDateStr.trim(), endDate = endDateStr.trim())
            habitDao.updateHabit(
                existing.copy(inactiveRanges = HabitLifecycle.serializeInactiveRanges(updatedRanges))
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun resumePausedHabit(habitId: Long, referenceDate: Date = Date()): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = habitDao.getHabitByIdSync(habitId)
                ?: throw IllegalArgumentException("Habit not found.")
            val todayStr = getTodayDateString(referenceDate)
            val yesterdayStr = HabitLifecycle.addDays(todayStr, -1)
            val updatedRanges = HabitLifecycle.parseInactiveRanges(existing.inactiveRanges).mapNotNull { range ->
                when {
                    range.contains(todayStr) -> {
                        if (yesterdayStr < range.startDate) null else range.copy(endDate = yesterdayStr)
                    }
                    else -> range
                }
            }
            habitDao.updateHabit(
                existing.copy(inactiveRanges = HabitLifecycle.serializeInactiveRanges(updatedRanges))
            )
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun addCategory(name: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.trim()
            require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
            require(cleanName.length <= MAX_CATEGORY_LENGTH) {
                "Category name cannot exceed $MAX_CATEGORY_LENGTH characters."
            }
            val existing = habitDao.getCategoryByNameSync(cleanName)
            if (existing != null) {
                throw IllegalArgumentException("Category '$cleanName' already exists.")
            }
            val id = habitDao.insertCategory(CategoryEntity(name = cleanName, isDefault = false))
            backupManager.createSnapshotJson()
            id
        }
    }

    suspend fun deleteCategory(categoryId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            habitDao.deleteCategoryById(categoryId)
            backupManager.createSnapshotJson()
            Unit
        }
    }

    suspend fun updateUserProfile(transform: (UserProfileEntity) -> UserProfileEntity): Result<UserProfileEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val current = habitDao.getUserProfileSync() ?: UserProfileEntity()
                val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
                habitDao.insertOrUpdateUserProfile(updated)
                backupManager.createSnapshotJson()
                updated
            }
        }

    suspend fun resetAllData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val currentProfile = habitDao.getUserProfileSync() ?: UserProfileEntity()
            habitDao.clearAllLogs()
            habitDao.clearAllHabits()
            habitDao.clearAllCategories()
            habitDao.insertCategories(SampleDataPreloader.defaultCategories)
            habitDao.insertOrUpdateUserProfile(
                currentProfile.copy(
                    livesCount = UserProfileEntity.INITIAL_LIVES_COUNT,
                    rewardedMilestonesCsv = "",
                    consumedLifeDatesCsv = "",
                    hasSeededInitialData = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
            backupManager.clearMirrors()
            backupManager.createSnapshotJson()
            Unit
        }
    }

    private fun normalizeCalendar(date: Date): Calendar {
        return Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun parseDateToNormalizedCalendar(dateStr: String, df: SimpleDateFormat): Calendar? {
        return try {
            val parsed = df.parse(dateStr) ?: return null
            normalizeCalendar(parsed)
        } catch (_: Exception) {
            null
        }
    }
}
