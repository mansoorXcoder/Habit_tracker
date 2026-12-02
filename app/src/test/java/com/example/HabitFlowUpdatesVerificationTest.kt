package com.example

import com.example.data.db.HabitDao
import com.example.data.model.AppLogoConfig
import com.example.data.model.BuiltInLogo
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogEntity
import com.example.data.model.UserProfileEntity
import com.example.data.repository.HabitRepository
import com.example.ui.components.AppIconCatalog
import com.example.ui.components.LauncherIconManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Targeted unit test & performance benchmark suite verifying:
 * 1. Customizable Streak Threshold (0–100%, default 70%) with historical preservation
 * 2. Hearts System auto-increment, same-day deduplication, and streak synchronization
 * 3. App Icon catalog & LauncherIconManager alias mapping (all 35+ icons + default)
 * 4. Repository stats performance benchmark (10 habits × 180 days of logs)
 */
class HabitFlowUpdatesVerificationTest {

    private class StubHabitDao : HabitDao {
        private val habitsFlow = MutableStateFlow<List<HabitEntity>>(emptyList())
        private val logsFlow = MutableStateFlow<List<HabitLogEntity>>(emptyList())
        private val categoriesFlow = MutableStateFlow<List<CategoryEntity>>(emptyList())
        private val profileFlow = MutableStateFlow<UserProfileEntity?>(UserProfileEntity())

        override fun getAllHabits(): Flow<List<HabitEntity>> = habitsFlow
        override suspend fun getAllHabitsList(): List<HabitEntity> = habitsFlow.value
        override fun getHabitById(id: Long): Flow<HabitEntity?> = MutableStateFlow(null)
        override suspend fun getHabitByIdSync(id: Long): HabitEntity? = null
        override suspend fun getHabitByTitleSync(title: String): HabitEntity? = null
        override suspend fun insertHabit(habit: HabitEntity): Long = habit.id
        override suspend fun insertHabits(habits: List<HabitEntity>): List<Long> = habits.map { it.id }
        override suspend fun updateHabit(habit: HabitEntity) {}
        override suspend fun updateHabits(habits: List<HabitEntity>) {}
        override suspend fun deleteHabit(habit: HabitEntity) {}
        override suspend fun deleteHabitById(id: Long) {}
        override fun getLogsForDate(dateString: String): Flow<List<HabitLogEntity>> = logsFlow
        override suspend fun getLogsForDateSync(dateString: String): List<HabitLogEntity> = emptyList()
        override suspend fun getLogForHabitAndDateSync(habitId: Long, dateString: String): HabitLogEntity? = null
        override fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = logsFlow
        override suspend fun getLogsForHabitSync(habitId: Long): List<HabitLogEntity> = emptyList()
        override fun getAllLogs(): Flow<List<HabitLogEntity>> = logsFlow
        override suspend fun getAllLogsSync(): List<HabitLogEntity> = logsFlow.value
        override fun getLogsBetweenDates(startDate: String, endDate: String): Flow<List<HabitLogEntity>> = logsFlow
        override suspend fun insertLog(log: HabitLogEntity): Long = log.id
        override suspend fun insertLogs(logs: List<HabitLogEntity>) {}
        override suspend fun deleteLog(habitId: Long, dateString: String) {}
        override suspend fun deleteLogsForHabit(habitId: Long) {}
        override suspend fun clearAllLogs() {}
        override suspend fun clearAllHabits() {}
        override fun getAllCategories(): Flow<List<CategoryEntity>> = categoriesFlow
        override suspend fun getAllCategoriesSync(): List<CategoryEntity> = emptyList()
        override suspend fun getCategoryByNameSync(name: String): CategoryEntity? = null
        override suspend fun insertCategory(category: CategoryEntity): Long = category.id
        override suspend fun insertCategories(categories: List<CategoryEntity>): List<Long> = emptyList()
        override suspend fun deleteCategoryById(id: Long) {}
        override suspend fun clearCustomCategories() {}
        override suspend fun clearAllCategories() {}
        override fun getUserProfile(): Flow<UserProfileEntity?> = profileFlow
        override suspend fun getUserProfileSync(): UserProfileEntity? = profileFlow.value
        override suspend fun insertOrUpdateUserProfile(profile: UserProfileEntity) {
            profileFlow.value = profile
        }
        override suspend fun clearUserProfile() { profileFlow.value = null }
        override suspend fun restoreFullSnapshot(
            profile: UserProfileEntity,
            categories: List<CategoryEntity>,
            habits: List<HabitEntity>,
            logs: List<HabitLogEntity>
        ) {}
    }

    private fun newRepo(): HabitRepository =
        HabitRepository(StubHabitDao(), CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)

    private fun parseDate(iso: String): Date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)!!

    private fun makeHabit(id: Long, startDate: String): HabitEntity {
        val createdMillis = parseDate(startDate).time
        return HabitEntity(
            id = id,
            title = "Habit $id",
            category = "Productivity",
            iconName = "code",
            frequency = "Daily",
            createdAt = createdMillis,
            effectiveStartDate = startDate
        )
    }

    @Test
    fun testDefaultStreakThresholdIs70AndCustomizableFrom0To100() {
        assertEquals(70, UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT)
        assertEquals(0, UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT)
        assertEquals(100, UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT)

        val repo = newRepo()
        val today = "2026-06-10"
        val start = "2026-06-01"
        val habits = (1L..10L).map { makeHabit(it, start) }

        // Complete 7 of 10 habits (70%) on June 8, 9, 10; 6 of 10 (60%) on June 7
        val logs = mutableListOf<HabitLogEntity>()
        for (h in 1L..6L) logs.add(HabitLogEntity(habitId = h, dateString = "2026-06-07", completed = true))
        for (day in listOf("2026-06-08", "2026-06-09", "2026-06-10")) {
            for (h in 1L..7L) logs.add(HabitLogEntity(habitId = h, dateString = day, completed = true))
        }

        val profile = UserProfileEntity(livesCount = 10)
        val todayDate = parseDate(today)

        // Default 70% threshold: June 8, 9, 10 qualify -> 3-day streak
        val stats70 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 70
        )
        assertEquals(70, stats70.streakThresholdPercent)
        assertEquals(3, stats70.currentStreakDays)

        // Lowering threshold to 60%: June 7 also qualifies -> 4-day streak (historical logs preserved!)
        val stats60 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 60
        )
        assertEquals(60, stats60.streakThresholdPercent)
        assertEquals(4, stats60.currentStreakDays)

        // Raising threshold to 80%: 70% days do NOT qualify -> 0-day streak
        val stats80 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 80
        )
        assertEquals(80, stats80.streakThresholdPercent)
        assertEquals(0, stats80.currentStreakDays)

        // 0% threshold: all days from first logged activity (June 7..10) qualify -> 4-day streak
        val stats0 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 0
        )
        assertEquals(0, stats0.streakThresholdPercent)
        assertEquals(4, stats0.currentStreakDays)

        // Even with a 0% gap day (June 8 removed), 0% threshold preserves the 4-day streak
        val logsWithZeroDay = logs.filterNot { it.dateString == "2026-06-08" }
        val stats0WithGap = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logsWithZeroDay,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 0
        )
        assertEquals(4, stats0WithGap.currentStreakDays)

        // 100% threshold: none of the 70% days qualify -> 0-day streak
        val stats100 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = false,
            streakThresholdPercent = 100
        )
        assertEquals(100, stats100.streakThresholdPercent)
        assertEquals(0, stats100.currentStreakDays)
    }

    @Test
    fun testHeartsAutoIncreaseWithStreakAndPreventSameDayDuplicateRewards() {
        val repo = newRepo()
        val start = "2026-05-01"
        val day14 = "2026-05-14"
        val habits = (1L..4L).map { makeHabit(it, start) }

        // Complete 3 of 4 habits (75% >= 70%) for 14 consecutive days (May 1 .. May 14)
        // Plus extra completions on day 7 & day 14 to verify zero duplicate heart rewards on the same day!
        val logs = mutableListOf<HabitLogEntity>()
        var cursor = start
        repeat(14) {
            for (h in 1L..3L) {
                logs.add(HabitLogEntity(habitId = h, dateString = cursor, completed = true))
            }
            cursor = HabitLifecycle.addDays(cursor, 1)
        }
        logs.add(HabitLogEntity(habitId = 4L, dateString = "2026-05-07", completed = true))
        logs.add(HabitLogEntity(habitId = 4L, dateString = "2026-05-14", completed = true))

        val stats14 = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = UserProfileEntity(livesCount = 10),
            referenceDate = parseDate(day14),
            heartsEnabled = true,
            streakThresholdPercent = 70
        )

        // 14 consecutive qualifying days -> 2 milestones (day 7 and day 14), starting from 10 hearts -> 12 hearts
        assertEquals(14, stats14.currentStreakDays)
        assertEquals(14, stats14.bestStreakDays)
        assertEquals(UserProfileEntity.INITIAL_LIVES_COUNT + 2, stats14.livesCount)
        assertEquals(2, stats14.lifeRewardsEarned)
        assertEquals(7, stats14.daysUntilNextLifeReward)

        // Undoing day 14 logs drops streak back to 13 and synchronizes hearts back to 11
        val logsWithoutDay14 = logs.filterNot { it.dateString == "2026-05-14" }
        val statsAfterUndo = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logsWithoutDay14,
            profile = UserProfileEntity(livesCount = 12),
            referenceDate = parseDate(day14),
            heartsEnabled = true,
            streakThresholdPercent = 70
        )
        assertEquals(13, statsAfterUndo.currentStreakDays)
        assertEquals(UserProfileEntity.INITIAL_LIVES_COUNT + 1, statsAfterUndo.livesCount)
        assertEquals(1, statsAfterUndo.lifeRewardsEarned)
        assertEquals(1, statsAfterUndo.daysUntilNextLifeReward)
    }

    @Test
    fun testAll35BundledIconsAndLauncherAliasesAreRegistered() {
        assertEquals(35, LauncherIconManager.BUNDLED_ICON_IDS.size)
        assertEquals(36, LauncherIconManager.allAliasClassNames().size)
        assertTrue(LauncherIconManager.supportsLauncherIcon(AppLogoConfig.DEFAULT_ICON_ID))
        assertEquals(
            LauncherIconManager.DEFAULT_ALIAS_CLASS,
            LauncherIconManager.aliasClassNameForIcon("default")
        )

        LauncherIconManager.BUNDLED_ICON_IDS.forEach { iconId ->
            assertTrue("Expected launcher support for $iconId", LauncherIconManager.supportsLauncherIcon(iconId))
            assertEquals("com.example.Launcher_$iconId", LauncherIconManager.aliasClassNameForIcon(iconId))
            assertTrue(AppIconCatalog.formatDisplayLabel(iconId).isNotBlank())
        }

        // Legacy BuiltInLogo enum presets map cleanly to full icon IDs
        assertEquals("heartbeat_line", BuiltInLogo.HEARTBEAT.iconKey)
        assertEquals("wings_of_freedom", BuiltInLogo.WINGS.iconKey)
        assertEquals("leaf_village", BuiltInLogo.LEAF.iconKey)
        assertEquals("kanji_kibou_hope", BuiltInLogo.HOPE.iconKey)
        assertEquals("triforce_crest", BuiltInLogo.CREST.iconKey)
        assertEquals("crossed_katanas", BuiltInLogo.KATANAS.iconKey)

        // Unknown / newly added icon falls back safely to Default alias without crashing
        assertFalse(LauncherIconManager.supportsLauncherIcon("brand_new_future_icon"))
        assertEquals(
            LauncherIconManager.DEFAULT_ALIAS_CLASS,
            LauncherIconManager.aliasClassNameForIcon("brand_new_future_icon")
        )
        assertEquals("Brand New Future Icon", AppIconCatalog.formatDisplayLabel("brand_new_future_icon"))
    }

    @Test
    fun testProgressStatsPerformanceBenchmarkWith10HabitsAnd180Days() {
        val repo = newRepo()
        val today = "2026-06-30"
        val start = HabitLifecycle.addDays(today, -179)
        val habits = (1L..10L).map { makeHabit(it, start) }

        val logs = mutableListOf<HabitLogEntity>()
        var cursor = start
        repeat(180) { dayIdx ->
            val completions = if (dayIdx % 9 == 0) 5 else 8
            for (h in 1L..completions.toLong()) {
                logs.add(HabitLogEntity(habitId = h, dateString = cursor, completed = true))
            }
            cursor = HabitLifecycle.addDays(cursor, 1)
        }
        val profile = UserProfileEntity(livesCount = 10)
        val todayDate = parseDate(today)

        // Warm-up JVM JIT
        repeat(5) {
            repo.calculateDynamicProgressStats(
                habits = habits,
                allLogs = logs,
                profile = profile,
                referenceDate = todayDate,
                heartsEnabled = true,
                streakThresholdPercent = 70
            )
        }

        // Benchmark 20 runs and measure average time
        val runs = 20
        val startNs = System.nanoTime()
        var lastStats = repo.calculateDynamicProgressStats(
            habits = habits,
            allLogs = logs,
            profile = profile,
            referenceDate = todayDate,
            heartsEnabled = true,
            streakThresholdPercent = 70
        )
        repeat(runs - 1) {
            lastStats = repo.calculateDynamicProgressStats(
                habits = habits,
                allLogs = logs,
                profile = profile,
                referenceDate = todayDate,
                heartsEnabled = true,
                streakThresholdPercent = 70
            )
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgMs = elapsedMs / runs
        println("BENCHMARK: calculateDynamicProgressStats(10 habits x 180 days) avg = ${String.format(Locale.US, "%.2f", avgMs)} ms")

        assertTrue("Expected stats computed cleanly", lastStats.hasSufficientHistory)
        assertTrue("Expected average computation under 80ms (actual: $avgMs ms)", avgMs < 80.0)
    }
}
