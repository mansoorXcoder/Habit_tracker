package com.example

import com.example.data.db.HabitDao
import com.example.data.model.AppearanceMode
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.data.repository.AppLogger
import com.example.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pure JVM unit tests for Logs Management, Streaks & Hearts toggle behavior,
 * Habit Reordering persistence, and Appearance mode parsing.
 */
class HabitFlowFeatureUnitTest {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private class FakeHabitDao : HabitDao {
        private var nextHabitId = 1L
        private var nextLogId = 1L
        private var nextCategoryId = 1L

        val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
        val logsFlow = MutableStateFlow<List<HabitLogEntity>>(emptyList())
        val categoriesFlow = MutableStateFlow<List<CategoryEntity>>(emptyList())
        val profileFlow = MutableStateFlow<UserProfileEntity?>(UserProfileEntity())

        override fun getAllHabits(): Flow<List<HabitEntity>> =
            habitsFlow.map { list -> list.sortedWith(compareBy<HabitEntity> { it.orderIndex }.thenBy { it.id }) }

        override suspend fun getAllHabitsList(): List<HabitEntity> =
            habitsFlow.value.sortedWith(compareBy<HabitEntity> { it.orderIndex }.thenBy { it.id })

        override fun getHabitById(id: Long): Flow<HabitEntity?> =
            habitsFlow.map { list -> list.find { it.id == id } }

        override suspend fun getHabitByIdSync(id: Long): HabitEntity? =
            habitsFlow.value.find { it.id == id }

        override suspend fun getHabitByTitleSync(title: String): HabitEntity? =
            habitsFlow.value.find { it.title.trim().equals(title.trim(), ignoreCase = true) }

        override suspend fun insertHabit(habit: HabitEntity): Long {
            val id = if (habit.id == 0L) nextHabitId++ else habit.id
            val entity = habit.copy(id = id)
            habitsFlow.value = habitsFlow.value.filterNot { it.id == id } + entity
            return id
        }

        override suspend fun insertHabits(habits: List<HabitEntity>): List<Long> =
            habits.map { insertHabit(it) }

        override suspend fun updateHabit(habit: HabitEntity) {
            habitsFlow.value = habitsFlow.value.map { if (it.id == habit.id) habit else it }
        }

        override suspend fun updateHabits(habits: List<HabitEntity>) {
            val updatedById = habits.associateBy { it.id }
            habitsFlow.value = habitsFlow.value.map { updatedById[it.id] ?: it }
        }

        override suspend fun deleteHabit(habit: HabitEntity) = deleteHabitById(habit.id)

        override suspend fun deleteHabitById(id: Long) {
            habitsFlow.value = habitsFlow.value.filterNot { it.id == id }
        }

        override fun getLogsForDate(dateString: String): Flow<List<HabitLogEntity>> =
            logsFlow.map { list -> list.filter { it.dateString == dateString } }

        override suspend fun getLogsForDateSync(dateString: String): List<HabitLogEntity> =
            logsFlow.value.filter { it.dateString == dateString }

        override suspend fun getLogForHabitAndDateSync(habitId: Long, dateString: String): HabitLogEntity? =
            logsFlow.value.find { it.habitId == habitId && it.dateString == dateString }

        override fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> =
            logsFlow.map { list -> list.filter { it.habitId == habitId } }

        override suspend fun getLogsForHabitSync(habitId: Long): List<HabitLogEntity> =
            logsFlow.value.filter { it.habitId == habitId }

        override fun getAllLogs(): Flow<List<HabitLogEntity>> = logsFlow

        override suspend fun getAllLogsSync(): List<HabitLogEntity> = logsFlow.value

        override fun getLogsBetweenDates(startDate: String, endDate: String): Flow<List<HabitLogEntity>> =
            logsFlow.map { list -> list.filter { it.dateString in startDate..endDate } }

        override suspend fun insertLog(log: HabitLogEntity): Long {
            val id = if (log.id == 0L) nextLogId++ else log.id
            val entity = log.copy(id = id)
            logsFlow.value = logsFlow.value.filterNot { it.habitId == log.habitId && it.dateString == log.dateString } + entity
            return id
        }

        override suspend fun insertLogs(logs: List<HabitLogEntity>) {
            logs.forEach { insertLog(it) }
        }

        override suspend fun deleteLog(habitId: Long, dateString: String) {
            logsFlow.value = logsFlow.value.filterNot { it.habitId == habitId && it.dateString == dateString }
        }

        override suspend fun deleteLogsForHabit(habitId: Long) {
            logsFlow.value = logsFlow.value.filterNot { it.habitId == habitId }
        }

        override suspend fun clearAllLogs() {
            logsFlow.value = emptyList()
        }

        override suspend fun clearAllHabits() {
            habitsFlow.value = emptyList()
        }

        override fun getAllCategories(): Flow<List<CategoryEntity>> = categoriesFlow

        override suspend fun getAllCategoriesSync(): List<CategoryEntity> = categoriesFlow.value

        override suspend fun getCategoryByNameSync(name: String): CategoryEntity? =
            categoriesFlow.value.find { it.name.trim().equals(name.trim(), ignoreCase = true) }

        override suspend fun insertCategory(category: CategoryEntity): Long {
            val id = if (category.id == 0L) nextCategoryId++ else category.id
            categoriesFlow.value = categoriesFlow.value + category.copy(id = id)
            return id
        }

        override suspend fun insertCategories(categories: List<CategoryEntity>): List<Long> =
            categories.map { insertCategory(it) }

        override suspend fun deleteCategoryById(id: Long) {
            categoriesFlow.value = categoriesFlow.value.filterNot { it.id == id && !it.isDefault }
        }

        override suspend fun clearCustomCategories() {
            categoriesFlow.value = categoriesFlow.value.filter { it.isDefault }
        }

        override suspend fun clearAllCategories() {
            categoriesFlow.value = emptyList()
        }

        override fun getUserProfile(): Flow<UserProfileEntity?> = profileFlow

        override suspend fun getUserProfileSync(): UserProfileEntity? = profileFlow.value

        override suspend fun insertOrUpdateUserProfile(profile: UserProfileEntity) {
            profileFlow.value = profile
        }

        override suspend fun clearUserProfile() {
            profileFlow.value = null
        }

        override suspend fun restoreFullSnapshot(
            profile: UserProfileEntity,
            categories: List<CategoryEntity>,
            habits: List<HabitEntity>,
            logs: List<HabitLogEntity>
        ) {
            clearAllLogs()
            clearAllHabits()
            clearAllCategories()
            insertOrUpdateUserProfile(profile)
            insertCategories(categories)
            insertHabits(habits)
            insertLogs(logs)
        }
    }

    @Test
    fun `AppLogger writes to logs folder, filters by level, toggles on-off, exports, and clears`() {
        val tempLogsDir = Files.createTempDirectory("habitflow_logs_test").toFile()
        try {
            val logger = AppLogger(context = null, customLogsDir = tempLogsDir)

            // Default level is INFO: DEBUG should be ignored, INFO/WARN/ERROR recorded
            logger.d("Test", "Debug message ignored at INFO level")
            logger.i("Test", "Info message recorded")
            logger.w("Test", "Warn message recorded")
            logger.e("Test", "Error message recorded")

            assertEquals(3, logger.entries.value.size)
            assertTrue(tempLogsDir.resolve("habitflow.log").exists())

            // Change level to WARN: INFO ignored, WARN/ERROR recorded
            logger.setLogLevel(AppLogLevel.WARN)
            logger.i("Test", "Ignored at WARN level")
            logger.e("Test", "Error at WARN level")
            assertEquals(4, logger.entries.value.size)

            // Disable logging: nothing new recorded
            logger.setLogsEnabled(false)
            logger.e("Test", "Ignored while disabled")
            assertEquals(4, logger.entries.value.size)

            // Reload from disk in a new AppLogger instance pointing to the same logs folder
            val reloaded = AppLogger(context = null, customLogsDir = tempLogsDir)
            assertEquals(4, reloaded.entries.value.size)
            val exported = reloaded.exportLogsText()
            assertTrue(exported.contains("HabitFlow Application Logs"))
            assertTrue(exported.contains("Info message recorded"))
            assertTrue(exported.contains("Error at WARN level"))

            // Clear logs
            reloaded.clearLogs()
            assertEquals(0, reloaded.entries.value.size)
            assertTrue(tempLogsDir.resolve("habitflow.log").readText().isEmpty())
            assertTrue(reloaded.exportLogsText().contains("(No log entries recorded)"))
        } finally {
            tempLogsDir.deleteRecursively()
        }
    }

    @Test
    fun `AppLogEntry parses formatted log lines and AppLogLevel resolves safely`() {
        val entry = AppLogEntry(
            timestamp = "2026-11-27 09:15:00",
            level = AppLogLevel.WARN,
            tag = "Backup",
            message = "Invalid backup payload"
        )
        val parsed = AppLogEntry.parseLine(entry.formatLine())
        assertEquals(entry, parsed)
        assertEquals(AppLogLevel.DEBUG, AppLogLevel.fromName("debug"))
        assertEquals(AppLogLevel.INFO, AppLogLevel.fromName("unknown"))
        assertEquals(AppearanceMode.SYSTEM_WALLPAPER, AppearanceMode.fromId("SYSTEM_WALLPAPER"))
        assertEquals(AppearanceMode.BLACK_AND_WHITE, AppearanceMode.fromId(null))
    }

    @Test
    fun `streaks preserve normally when Hearts disabled and protect missed days when Hearts enabled`() {
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)

        val createdMillis = dateFormat.parse("2026-10-01")!!.time
        val habits = listOf(
            HabitEntity(id = 1, title = "Read", frequency = "Daily", createdAt = createdMillis)
        )

        // Completed Oct 1, Oct 2; missed Oct 3; completed Oct 4
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateString = "2026-10-01", completed = true),
            HabitLogEntity(habitId = 1, dateString = "2026-10-02", completed = true),
            HabitLogEntity(habitId = 1, dateString = "2026-10-04", completed = true)
        )

        // Hearts DISABLED: missed Oct 3 resets streak -> current streak on Oct 4 is 1, best is 2, lives remain 10
        val withoutHearts = repo.evaluateStreaksAndLives(
            habits = habits,
            logsByDate = logs.groupBy { it.dateString },
            earliestLogByHabit = mapOf(1L to "2026-10-01"),
            existingRewardedMilestones = emptySet(),
            todayStr = "2026-10-04",
            heartsEnabled = false
        )
        assertEquals(1, withoutHearts.currentStreakDays)
        assertEquals(2, withoutHearts.bestStreakDays)
        assertEquals(10, withoutHearts.livesRemaining)
        assertTrue(withoutHearts.allRewardedMilestones.isEmpty())

        // Hearts ENABLED: missed Oct 3 consumes 1 heart (10 -> 9) and preserves streak -> current streak is 3
        val withHearts = repo.evaluateStreaksAndLives(
            habits = habits,
            logsByDate = logs.groupBy { it.dateString },
            earliestLogByHabit = mapOf(1L to "2026-10-01"),
            existingRewardedMilestones = emptySet(),
            todayStr = "2026-10-04",
            heartsEnabled = true
        )
        assertEquals(3, withHearts.currentStreakDays)
        assertEquals(3, withHearts.bestStreakDays)
        assertEquals(9, withHearts.livesRemaining)
    }

    @Test
    fun `7-day streak awards heart only when Hearts enabled while preserving 7-day streak count`() {
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)

        val createdMillis = dateFormat.parse("2026-10-01")!!.time
        val habits = listOf(HabitEntity(id = 1, title = "Exercise", frequency = "Daily", createdAt = createdMillis))

        val cal = Calendar.getInstance().apply { time = dateFormat.parse("2026-10-01")!! }
        val logs = mutableListOf<HabitLogEntity>()
        var lastDate = ""
        repeat(7) {
            val dStr = dateFormat.format(cal.time)
            lastDate = dStr
            logs.add(HabitLogEntity(habitId = 1, dateString = dStr, completed = true))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val disabledEval = repo.evaluateStreaksAndLives(
            habits = habits,
            logsByDate = logs.groupBy { it.dateString },
            earliestLogByHabit = mapOf(1L to "2026-10-01"),
            existingRewardedMilestones = emptySet(),
            todayStr = lastDate,
            heartsEnabled = false
        )
        assertEquals(7, disabledEval.currentStreakDays)
        assertEquals(10, disabledEval.livesRemaining)
        assertTrue(disabledEval.allRewardedMilestones.isEmpty())

        val enabledEval = repo.evaluateStreaksAndLives(
            habits = habits,
            logsByDate = logs.groupBy { it.dateString },
            earliestLogByHabit = mapOf(1L to "2026-10-01"),
            existingRewardedMilestones = emptySet(),
            todayStr = lastDate,
            heartsEnabled = true
        )
        assertEquals(7, enabledEval.currentStreakDays)
        assertEquals(11, enabledEval.livesRemaining)
        assertEquals(1, enabledEval.allRewardedMilestones.size)
    }

    @Test
    fun `reorderHabits persists new sequential orderIndex and preserves order across updates`() = runBlocking {
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)

        val idA = repo.addHabit(HabitEntity(title = "Habit A")).getOrThrow()
        val idB = repo.addHabit(HabitEntity(title = "Habit B")).getOrThrow()
        val idC = repo.addHabit(HabitEntity(title = "Habit C")).getOrThrow()

        // Initial sequential order: A(0), B(1), C(2)
        assertEquals(listOf("Habit A", "Habit B", "Habit C"), dao.getAllHabitsList().map { it.title })

        // Reorder to C, A, B
        val reorderResult = repo.reorderHabits(listOf(idC, idA, idB))
        assertTrue(reorderResult.isSuccess)

        val reordered = dao.getAllHabitsList()
        assertEquals(listOf("Habit C", "Habit A", "Habit B"), reordered.map { it.title })
        assertEquals(listOf(0, 1, 2), reordered.map { it.orderIndex })

        // Editing Habit A must preserve its orderIndex (1)
        val editedA = reordered.first { it.id == idA }.copy(title = "Habit A Edited")
        assertTrue(repo.updateHabit(editedA).isSuccess)
        assertEquals(listOf("Habit C", "Habit A Edited", "Habit B"), dao.getAllHabitsList().map { it.title })

        // Adding a 4th habit appends to the end (orderIndex = 3)
        repo.addHabit(HabitEntity(title = "Habit D")).getOrThrow()
        val afterAdd = dao.getAllHabitsList()
        assertEquals(listOf("Habit C", "Habit A Edited", "Habit B", "Habit D"), afterAdd.map { it.title })
        assertEquals(3, afterAdd.last().orderIndex)
        assertFalse(afterAdd.isEmpty())
    }

    @Test
    fun `HomeBackgroundConfig coerces opacity and gradient bounds and resolves presets safely`() {
        val defaultCfg = com.example.data.model.HomeBackgroundConfig.Default
        assertEquals(com.example.data.model.BuiltInBackground.MISTY_PEAKS, defaultCfg.selectedPreset)
        assertTrue(defaultCfg.hasImage)
        assertFalse(defaultCfg.isCustomImage)

        val clamped = com.example.data.model.HomeBackgroundConfig(
            selectedPreset = com.example.data.model.BuiltInBackground.fromId("zen_ocean"),
            customImagePath = "/tmp/custom.jpg",
            imageOpacity = 5.0f,
            gradientIntensity = -1.0f
        ).coerced()
        assertEquals(com.example.data.model.BuiltInBackground.ZEN_OCEAN, clamped.selectedPreset)
        assertTrue(clamped.isCustomImage)
        assertTrue(clamped.hasImage)
        assertEquals(com.example.data.model.HomeBackgroundConfig.MAX_OPACITY, clamped.imageOpacity, 0.001f)
        assertEquals(com.example.data.model.HomeBackgroundConfig.MIN_GRADIENT, clamped.gradientIntensity, 0.001f)

        val minimal = com.example.data.model.HomeBackgroundConfig.Removed
        assertFalse(minimal.hasImage)
        assertFalse(minimal.isCustomImage)
        assertEquals(com.example.data.model.BuiltInBackground.NONE, minimal.selectedPreset)
        assertEquals(
            com.example.data.model.BuiltInBackground.MISTY_PEAKS,
            com.example.data.model.BuiltInBackground.fromId("invalid_preset")
        )
    }

    @Test
    fun `AppThemeMode and Light vs Dark palettes provide distinct high-contrast themes`() {
        assertEquals(com.example.data.model.AppThemeMode.LIGHT, com.example.data.model.AppThemeMode.fromId("light"))
        assertEquals(com.example.data.model.AppThemeMode.DARK, com.example.data.model.AppThemeMode.fromId("DARK"))
        assertEquals(com.example.data.model.AppThemeMode.SYSTEM, com.example.data.model.AppThemeMode.fromId("system"))
        assertEquals(com.example.data.model.AppThemeMode.LIGHT, com.example.data.model.AppThemeMode.fromId("unknown"))

        val light = com.example.ui.theme.LightHabitColors
        val dark = com.example.ui.theme.DarkHabitColors
        assertFalse(light.isDark)
        assertTrue(dark.isDark)
        assertTrue(light.background != dark.background)
        assertTrue(light.surface != dark.surface)
        assertTrue(light.inkPrimary != dark.inkPrimary)
        assertTrue(light.border != dark.border)
        assertTrue(light.heatmap0 != dark.heatmap0)
        assertTrue(light.heatmap4 != dark.heatmap4)
    }

    @Test
    fun `AppLogoConfig resolves bundled log emblems and upload validation constants`() {
        val defaultLogo = com.example.data.model.AppLogoConfig.Default
        assertEquals(com.example.data.model.BuiltInLogo.HEARTBEAT, defaultLogo.selectedPreset)
        assertFalse(defaultLogo.isCustomLogo)

        val customLogo = defaultLogo.copy(customImagePath = "/files/logos/custom.png")
        assertTrue(customLogo.isCustomLogo)

        assertEquals(com.example.data.model.BuiltInLogo.WINGS, com.example.data.model.BuiltInLogo.fromId("wings"))
        assertEquals(com.example.data.model.BuiltInLogo.HEARTBEAT, com.example.data.model.BuiltInLogo.fromId("invalid"))

        assertTrue("image/jpeg" in com.example.data.repository.BackupRecoveryManager.SUPPORTED_IMAGE_MIME_TYPES)
        assertTrue("image/png" in com.example.data.repository.BackupRecoveryManager.SUPPORTED_IMAGE_MIME_TYPES)
        assertTrue("image/webp" in com.example.data.repository.BackupRecoveryManager.SUPPORTED_IMAGE_MIME_TYPES)
        assertEquals(10L * 1024L * 1024L, com.example.data.repository.BackupRecoveryManager.MAX_IMAGE_UPLOAD_BYTES)
    }

    @Test
    fun `default categories include Entertainment and Spiritual while preserving all existing categories`() {
        val defaultNames = com.example.data.db.SampleDataPreloader.defaultCategories.map { it.name }
        assertTrue("Productivity" in defaultNames)
        assertTrue("Health" in defaultNames)
        assertTrue("Learning" in defaultNames)
        assertTrue("Lifestyle" in defaultNames)
        assertTrue("Fitness" in defaultNames)
        assertTrue("Mindfulness" in defaultNames)
        assertTrue("Entertainment" in defaultNames)
        assertTrue("Spiritual" in defaultNames)
        assertEquals(8, defaultNames.size)

        val iconGroupNames = com.example.ui.components.HabitIcons.iconGroups.map { it.categoryName }
        assertEquals(defaultNames, iconGroupNames)
        assertEquals(64, com.example.ui.components.HabitIcons.allIconKeys.size)

        // Verify distinct Light & Dark colorful styles exist for every category including new ones
        defaultNames.forEach { cat ->
            val lightStyle = com.example.ui.components.HabitIcons.getCategoryColorStyle(cat, isDark = false)
            val darkStyle = com.example.ui.components.HabitIcons.getCategoryColorStyle(cat, isDark = true)
            assertTrue("Light and dark accents should adapt for $cat", lightStyle.accent != darkStyle.accent)
            assertTrue("Light and dark containers should adapt for $cat", lightStyle.containerBg != darkStyle.containerBg)
            assertTrue(com.example.ui.components.HabitIcons.getDefaultIconForCategory(cat).isNotBlank())
        }
    }

    @Test
    fun `all 7 HabitLogTypes resolve, format, validate bounds, and preserve legacy defaults`() {
        val allTypes = com.example.data.model.HabitLogType.entries
        assertEquals(7, allTypes.size)
        assertEquals(
            setOf("check", "minutes", "points", "chapters", "done_missed", "ideas", "problems"),
            allTypes.map { it.id }.toSet()
        )

        // Legacy defaults remain backward-compatible with Check-off
        val legacyHabit = HabitEntity(title = "Legacy Walk")
        assertEquals(com.example.data.model.HabitLogType.CHECK, legacyHabit.resolvedLogType())
        assertEquals(1, legacyHabit.resolvedTargetValue())
        assertEquals(com.example.data.model.HabitLogType.CHECK, com.example.data.model.HabitLogType.fromId("unknown"))

        // Target & log value validation
        assertTrue(com.example.data.model.HabitLogType.validateTarget(com.example.data.model.HabitLogType.MINUTES, 30).isSuccess)
        assertTrue(com.example.data.model.HabitLogType.validateTarget(com.example.data.model.HabitLogType.MINUTES, 0).isFailure)
        assertTrue(com.example.data.model.HabitLogType.validateTarget(com.example.data.model.HabitLogType.CHAPTERS, 20000).isFailure)
        assertTrue(com.example.data.model.HabitLogType.validateLogValue(com.example.data.model.HabitLogType.IDEAS, -1).isFailure)
        assertTrue(com.example.data.model.HabitLogType.validateLogValue(com.example.data.model.HabitLogType.PROBLEMS, 5).isSuccess)

        // Formatting checks
        assertEquals("30 min", com.example.data.model.HabitLogType.MINUTES.formatValue(30))
        assertEquals("1 chapter", com.example.data.model.HabitLogType.CHAPTERS.formatValue(1))
        assertEquals("3 chapters", com.example.data.model.HabitLogType.CHAPTERS.formatValue(3))
        assertEquals("15 / 30 min", com.example.data.model.HabitLogType.MINUTES.formatProgress(15, 30))
        assertEquals("100 pts", com.example.data.model.HabitLogType.POINTS.formatTargetGoal(100))
    }

    @Test
    fun `logHabitProgress persists Minutes, Done-Missed, Ideas, and aggregates logTypeSummaries`() = runBlocking {
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)

        val minutesId = repo.addHabit(
            HabitEntity(
                title = "Meditation",
                category = "Spiritual",
                iconName = "spiritual",
                logType = com.example.data.model.HabitLogType.MINUTES.id,
                targetValue = 20
            )
        ).getOrThrow()

        val doneMissedId = repo.addHabit(
            HabitEntity(
                title = "No Late Snacks",
                category = "Health",
                iconName = "restaurant",
                logType = com.example.data.model.HabitLogType.DONE_MISSED.id,
                targetValue = 1
            )
        ).getOrThrow()

        val ideasId = repo.addHabit(
            HabitEntity(
                title = "Brainstorm Notes",
                category = "Entertainment",
                iconName = "movie",
                logType = com.example.data.model.HabitLogType.IDEAS.id,
                targetValue = 3
            )
        ).getOrThrow()

        // Partial minutes entry: saved, not yet completed (10 < 20)
        val partialMinutes = repo.logHabitProgress(
            habitId = minutesId,
            dateString = "2026-10-05",
            logValue = 10,
            completed = false,
            logNote = "Morning breathing"
        ).getOrThrow()
        assertFalse(partialMinutes.completed)
        assertEquals(10, partialMinutes.logValue)

        // Reaching target marks completed (25 >= 20)
        val fullMinutes = repo.logHabitProgress(
            habitId = minutesId,
            dateString = "2026-10-06",
            logValue = 25,
            completed = true,
            logNote = "Deep focus session"
        ).getOrThrow()
        assertTrue(fullMinutes.completed)
        assertEquals(25, fullMinutes.logValue)

        // Done / Missed: explicit Missed then Done
        val missedEntry = repo.logHabitProgress(
            habitId = doneMissedId,
            dateString = "2026-10-05",
            logValue = 0,
            completed = false,
            logStatus = com.example.data.model.HabitLogType.STATUS_MISSED
        ).getOrThrow()
        assertFalse(missedEntry.completed)
        assertTrue(missedEntry.isExplicitlyMissed)

        val doneEntry = repo.logHabitProgress(
            habitId = doneMissedId,
            dateString = "2026-10-06",
            logValue = 1,
            completed = true,
            logStatus = com.example.data.model.HabitLogType.STATUS_DONE
        ).getOrThrow()
        assertTrue(doneEntry.completed)
        assertFalse(doneEntry.isExplicitlyMissed)

        // Ideas entry: 4 ideas (>= 3 target)
        val ideasEntry = repo.logHabitProgress(
            habitId = ideasId,
            dateString = "2026-10-06",
            logValue = 4,
            completed = true,
            logNote = "Short film concepts"
        ).getOrThrow()
        assertTrue(ideasEntry.completed)
        assertEquals(4, ideasEntry.logValue)

        // Negative values must fail validation
        val invalidEntry = repo.logHabitProgress(
            habitId = ideasId,
            dateString = "2026-10-06",
            logValue = -5,
            completed = false
        )
        assertTrue(invalidEntry.isFailure)

        // Aggregate progress statistics across log types
        val summaries = repo.buildLogTypeSummaries(
            habits = dao.getAllHabitsList(),
            validLogs = dao.getAllLogsSync()
        )
        val minutesSummary = summaries.first { it.logType == com.example.data.model.HabitLogType.MINUTES }
        assertEquals(35, minutesSummary.totalLoggedValue)
        assertEquals(1, minutesSummary.completedEntries)

        val doneMissedSummary = summaries.first { it.logType == com.example.data.model.HabitLogType.DONE_MISSED }
        assertEquals(1, doneMissedSummary.completedEntries)
        assertEquals(1, doneMissedSummary.missedEntries)

        val ideasSummary = summaries.first { it.logType == com.example.data.model.HabitLogType.IDEAS }
        assertEquals(4, ideasSummary.totalLoggedValue)
        assertEquals(1, ideasSummary.completedEntries)
    }
}



