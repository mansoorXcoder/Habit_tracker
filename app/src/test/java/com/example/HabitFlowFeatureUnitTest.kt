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

        val minimal = com.example.data.model.HomeBackgroundConfig(
            selectedPreset = com.example.data.model.BuiltInBackground.NONE,
            customImagePath = null
        )
        assertFalse(minimal.hasImage)
        assertEquals(
            com.example.data.model.BuiltInBackground.MISTY_PEAKS,
            com.example.data.model.BuiltInBackground.fromId("invalid_preset")
        )
    }
}

