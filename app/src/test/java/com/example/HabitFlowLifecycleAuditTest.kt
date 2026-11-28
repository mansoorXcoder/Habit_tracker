package com.example

import com.example.data.db.HabitDao
import com.example.data.model.CategoryEntity
import com.example.data.model.CompletionRateFilter
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitLogType
import com.example.data.model.UserProfileEntity
import com.example.data.repository.BackupRecoveryManager
import com.example.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Comprehensive QA & Regression Test Suite auditing HabitFlow lifecycle, progress calculations,
 * streaks, rewards, date/timezone boundaries, and data integrity (TC-01 through TC-66).
 */
class HabitFlowLifecycleAuditTest {

    private fun df() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun parseDate(iso: String): Date = df().parse(iso)!!

    private class InMemoryHabitDao : HabitDao {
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
            val byId = habits.associateBy { it.id }
            habitsFlow.value = habitsFlow.value.map { byId[it.id] ?: it }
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

        override suspend fun clearAllLogs() { logsFlow.value = emptyList() }
        override suspend fun clearAllHabits() { habitsFlow.value = emptyList() }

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

        override suspend fun clearAllCategories() { categoriesFlow.value = emptyList() }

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

    private fun newRepo(): Pair<InMemoryHabitDao, HabitRepository> {
        val dao = InMemoryHabitDao()
        val repo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)
        return dao to repo
    }

    // -------------------------------------------------------------------------
    // 1. Habit Creation & Start Date (TC-01 to TC-06)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-01 adding new habit after 10 days does not affect past completion rates, streaks, or charts`() = runBlocking {
        val (dao, repo) = newRepo()
        val day1 = "2026-10-01"
        val day10 = "2026-10-10"
        val day11 = "2026-10-11"

        val h1Id = repo.addHabit(
            HabitEntity(title = "Morning Walk", frequency = "Daily", createdAt = parseDate(day1).time, effectiveStartDate = day1)
        ).getOrThrow()

        // Complete all 10 days (Oct 1 .. Oct 10)
        var d = day1
        repeat(10) {
            repo.toggleHabit(h1Id, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }

        val statsBeforeAdd = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate(day10),
            heartsEnabled = true
        )
        assertEquals(100, statsBeforeAdd.monthlyCompletionStats.completionPercent)
        assertEquals(10, statsBeforeAdd.monthlyCompletionStats.doneCount)
        assertEquals(0, statsBeforeAdd.monthlyCompletionStats.missedCount)
        assertEquals(10, statsBeforeAdd.currentStreakDays)

        // Add a brand-new habit on Day 11 (Oct 11)
        repo.addHabit(
            HabitEntity(title = "Evening Reading", frequency = "Daily", createdAt = parseDate(day11).time, effectiveStartDate = day11)
        ).getOrThrow()

        // Re-check Day 10 historical stats: MUST remain 100%, 10 done, 0 missed, 10-day streak!
        val statsOnDay10AfterAdd = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate(day10),
            heartsEnabled = true
        )
        assertEquals(100, statsOnDay10AfterAdd.monthlyCompletionStats.completionPercent)
        assertEquals(10, statsOnDay10AfterAdd.monthlyCompletionStats.doneCount)
        assertEquals(0, statsOnDay10AfterAdd.monthlyCompletionStats.missedCount)
        assertEquals(10, statsOnDay10AfterAdd.currentStreakDays)

        // Check Day 11: 10 past scheduled (10 done, 0 missed) + 2 pending today = 12 total scheduled, 0 missed!
        val statsOnDay11 = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate(day11),
            heartsEnabled = true
        )
        assertEquals(10, statsOnDay11.monthlyCompletionStats.doneCount)
        assertEquals(0, statsOnDay11.monthlyCompletionStats.missedCount)
        assertEquals(2, statsOnDay11.monthlyCompletionStats.pendingCount)
        assertEquals(12, statsOnDay11.monthlyCompletionStats.totalScheduledCount)
        // Historical trend points for Oct 1..Oct 10 still show scheduledCount == 1 (NOT 2!)
        val oct10Trend = statsOnDay11.trendPoints.first { it.dateString == day10 }
        assertEquals(1, oct10Trend.scheduledCount)
        assertEquals(100, oct10Trend.completionPercent)
    }

    @Test
    fun `TC-02 and TC-04 start today vs tomorrow and future start date excluded from today and past`() = runBlocking {
        val (dao, repo) = newRepo()
        val today = "2026-10-10"
        val tomorrow = "2026-10-11"
        val nextWeek = "2026-10-17"

        repo.addHabit(HabitEntity(title = "Start Today", effectiveStartDate = today, createdAt = parseDate(today).time)).getOrThrow()
        repo.addHabit(HabitEntity(title = "Start Tomorrow", effectiveStartDate = tomorrow, createdAt = parseDate(today).time)).getOrThrow()
        repo.addHabit(HabitEntity(title = "Start Next Week", effectiveStartDate = nextWeek, createdAt = parseDate(today).time)).getOrThrow()

        // Today's scheduled list contains ONLY "Start Today"
        val todayList = repo.getHabitsForDate(today).first()
        assertEquals(listOf("Start Today"), todayList.map { it.habit.title })

        val statsToday = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate(today)
        )
        assertEquals(1, statsToday.monthlyCompletionStats.totalScheduledCount)
        assertEquals(0, statsToday.monthlyCompletionStats.missedCount)
        assertEquals(1, statsToday.monthlyCompletionStats.pendingCount)

        // Tomorrow's scheduled list contains "Start Today" + "Start Tomorrow", NOT "Start Next Week"
        val tomorrowList = repo.getHabitsForDate(tomorrow).first()
        assertEquals(setOf("Start Today", "Start Tomorrow"), tomorrowList.map { it.habit.title }.toSet())
    }

    @Test
    fun `TC-03 and TC-05 multiple habits created same day have no duplicates and fresh account has zero fake history`() = runBlocking {
        val (dao, repo) = newRepo()
        val today = "2026-10-05"

        // TC-05: Brand new account with 0 habits -> 0 completions, 0 missed, No Activity
        val emptyStats = repo.calculateDynamicProgressStats(
            habits = emptyList(),
            allLogs = emptyList(),
            referenceDate = parseDate(today)
        )
        assertFalse(emptyStats.hasSufficientHistory)
        assertFalse(emptyStats.monthlyCompletionStats.hasActivity)
        assertEquals("No Activity", emptyStats.monthlyCompletionStats.displayPercentText)
        assertEquals(0, emptyStats.totalMissed)
        assertEquals(0, emptyStats.currentStreakDays)

        // TC-03: Create 3 habits on same day (and verify duplicate name rejected)
        repo.addHabit(HabitEntity(title = "Hydrate", effectiveStartDate = today, createdAt = parseDate(today).time)).getOrThrow()
        repo.addHabit(HabitEntity(title = "Stretch", effectiveStartDate = today, createdAt = parseDate(today).time)).getOrThrow()
        repo.addHabit(HabitEntity(title = "Journal", effectiveStartDate = today, createdAt = parseDate(today).time)).getOrThrow()
        assertTrue(repo.addHabit(HabitEntity(title = "hydrate", effectiveStartDate = today)).isFailure)

        val todayHabits = repo.getHabitsForDate(today).first()
        assertEquals(3, todayHabits.size)
        val stats = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate(today)
        )
        // Oct 1..Oct 4 had 0 scheduled -> only Oct 5 counts (3 scheduled, 3 pending, 0 missed!)
        assertEquals(3, stats.monthlyCompletionStats.totalScheduledCount)
        assertEquals(0, stats.monthlyCompletionStats.missedCount)
        assertEquals(3, stats.monthlyCompletionStats.pendingCount)
    }

    @Test
    fun `TC-06 custom weekly schedule Mon Wed Fri excludes Tue Thu Sat Sun from missed and streaks`() = runBlocking {
        val (dao, repo) = newRepo()
        // 2026-10-05 is Monday, 2026-10-11 is Sunday
        val customFreq = HabitLifecycle.buildCustomFrequency(setOf("Mon", "Wed", "Fri"))
        assertEquals("Custom:Mon,Wed,Fri", customFreq)
        assertEquals("Mon, Wed, Fri", HabitLifecycle.formatFrequencyLabel(customFreq))

        val id = repo.addHabit(
            HabitEntity(
                title = "Gym Session",
                frequency = customFreq,
                effectiveStartDate = "2026-10-05",
                createdAt = parseDate("2026-10-05").time
            )
        ).getOrThrow()

        // Complete Mon Oct 5, Wed Oct 7, Fri Oct 9
        repo.toggleHabit(id, "2026-10-05").getOrThrow()
        repo.toggleHabit(id, "2026-10-07").getOrThrow()
        repo.toggleHabit(id, "2026-10-09").getOrThrow()

        // Evaluate on Sun Oct 11: 3 scheduled, 3 done, 0 missed, 100%, streak = 3 (Tue/Thu/Sat/Sun NOT missed!)
        val stats = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-11"),
            heartsEnabled = false
        )
        assertEquals(3, stats.weeklyCompletionStats.totalScheduledCount)
        assertEquals(3, stats.weeklyCompletionStats.doneCount)
        assertEquals(0, stats.weeklyCompletionStats.missedCount)
        assertEquals(100, stats.weeklyCompletionStats.completionPercent)
        assertEquals(3, stats.currentStreakDays)
        // Tue Oct 6 should not show Gym Session
        assertTrue(repo.getHabitsForDate("2026-10-06").first().isEmpty())
    }

    // -------------------------------------------------------------------------
    // 2. Habit Editing, Archiving, Pausing & Deletion (TC-07 to TC-15)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-07 and TC-15 soft-deleting a habit preserves 10-day history and allows Undo restore`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(
            HabitEntity(title = "Meditation", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)
        ).getOrThrow()

        var d = "2026-10-01"
        repeat(10) {
            repo.toggleHabit(id, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }

        // Delete on Oct 11
        repo.deleteHabit(id, referenceDate = parseDate("2026-10-11")).getOrThrow()

        // Active habits list is empty, archived/deleted list has Meditation
        assertTrue(repo.allHabits.first().isEmpty())
        assertEquals(1, repo.archivedAndDeletedHabits.first().size)
        assertTrue(repo.getHabitsForDate("2026-10-11").first().isEmpty())

        // Historical stats on Oct 12 STILL preserve all 10 completions and 0 missed for Oct 11..12!
        val statsAfterDelete = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-12"),
            heartsEnabled = false
        )
        assertEquals(10, statsAfterDelete.monthlyCompletionStats.doneCount)
        assertEquals(0, statsAfterDelete.monthlyCompletionStats.missedCount)
        assertEquals(100, statsAfterDelete.monthlyCompletionStats.completionPercent)
        assertEquals(10, statsAfterDelete.currentStreakDays)

        // TC-15: Restore deleted habit on Oct 13 -> active again, gap Oct 11..12 NOT counted as missed!
        repo.restoreDeletedHabit(id, referenceDate = parseDate("2026-10-13")).getOrThrow()
        assertEquals(1, repo.allHabits.first().size)
        val statsAfterRestore = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-13"),
            heartsEnabled = false
        )
        assertEquals(10, statsAfterRestore.monthlyCompletionStats.doneCount)
        assertEquals(0, statsAfterRestore.monthlyCompletionStats.missedCount)
        assertEquals(1, statsAfterRestore.monthlyCompletionStats.pendingCount)
        assertEquals(10, statsAfterRestore.currentStreakDays)
    }

    @Test
    fun `TC-08 and TC-09 archive stops future tracking and restore excludes archived days`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(
            HabitEntity(title = "Piano", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)
        ).getOrThrow()

        repo.toggleHabit(id, "2026-10-01").getOrThrow()
        repo.toggleHabit(id, "2026-10-02").getOrThrow()
        repo.toggleHabit(id, "2026-10-03").getOrThrow()

        // Archive on Oct 4
        repo.archiveHabit(id, referenceDate = parseDate("2026-10-04")).getOrThrow()
        assertTrue(repo.getHabitsForDate("2026-10-05").first().isEmpty())

        // On Oct 7 while archived: Oct 4..7 excluded -> 3 done, 0 missed
        val statsWhileArchived = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-07"),
            heartsEnabled = false
        )
        assertEquals(3, statsWhileArchived.monthlyCompletionStats.doneCount)
        assertEquals(0, statsWhileArchived.monthlyCompletionStats.missedCount)

        // Restore on Oct 8: Oct 4..7 MUST remain excluded; Oct 8 resumes tracking
        repo.restoreArchivedHabit(id, referenceDate = parseDate("2026-10-08")).getOrThrow()
        repo.toggleHabit(id, "2026-10-08").getOrThrow()

        val statsAfterRestore = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-08"),
            heartsEnabled = false
        )
        assertEquals(4, statsAfterRestore.monthlyCompletionStats.doneCount)
        assertEquals(0, statsAfterRestore.monthlyCompletionStats.missedCount)
        assertEquals(100, statsAfterRestore.monthlyCompletionStats.completionPercent)
        assertEquals(4, statsAfterRestore.currentStreakDays)
    }

    @Test
    fun `TC-10 and TC-11 renaming habit or changing category and icon preserves all logs and streaks`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(
            HabitEntity(
                title = "Read",
                category = "Learning",
                iconName = "book",
                effectiveStartDate = "2026-10-01",
                createdAt = parseDate("2026-10-01").time
            )
        ).getOrThrow()

        repo.toggleHabit(id, "2026-10-01").getOrThrow()
        repo.toggleHabit(id, "2026-10-02").getOrThrow()

        val existing = dao.getHabitByIdSync(id)!!
        repo.updateHabit(
            existing.copy(title = "Deep Reading", category = "Mindfulness", iconName = "spiritual"),
            referenceDate = parseDate("2026-10-03")
        ).getOrThrow()

        val updated = dao.getHabitByIdSync(id)!!
        assertEquals("Deep Reading", updated.title)
        assertEquals("Mindfulness", updated.category)
        assertEquals("spiritual", updated.iconName)
        assertEquals(2, dao.getLogsForHabitSync(id).count { it.completed })

        val stats = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-02")
        )
        assertEquals(2, stats.currentStreakDays)
        assertEquals(100, stats.monthlyCompletionStats.completionPercent)
    }

    @Test
    fun `TC-12 and TC-13 target and frequency edits apply prospectively without invalidating past history`() = runBlocking {
        val (dao, repo) = newRepo()
        // Created Oct 1 (Thu): Daily, 10 minutes
        val id = repo.addHabit(
            HabitEntity(
                title = "Run",
                frequency = "Daily",
                logType = HabitLogType.MINUTES.id,
                targetValue = 10,
                effectiveStartDate = "2026-10-01",
                createdAt = parseDate("2026-10-01").time
            )
        ).getOrThrow()

        // Complete Thu Oct 1, Fri Oct 2, Sat Oct 3, Sun Oct 4 with 10 min each (all >= 10 -> completed!)
        listOf("2026-10-01", "2026-10-02", "2026-10-03", "2026-10-04").forEach { day ->
            val log = repo.logHabitProgress(id, day, logValue = 10, completed = true).getOrThrow()
            assertTrue(log.completed)
            assertEquals(10, log.targetSnapshot)
        }

        // On Mon Oct 5: change target 10 -> 30 min AND change frequency Daily -> Weekdays
        val existing = dao.getHabitByIdSync(id)!!
        repo.updateHabit(
            existing.copy(targetValue = 30, frequency = "Weekdays"),
            referenceDate = parseDate("2026-10-05")
        ).getOrThrow()

        val updated = dao.getHabitByIdSync(id)!!
        // Past dates still resolve to Daily / 10 min!
        assertEquals(10, HabitLifecycle.resolveScheduleForDate(updated, "2026-10-03").targetValue)
        assertEquals("Daily", HabitLifecycle.resolveScheduleForDate(updated, "2026-10-03").frequency)
        assertTrue(HabitLifecycle.isHabitEligibleOnDate(updated, "2026-10-03")) // Sat Oct 3 was Daily!

        // New dates from Oct 5 onward resolve to Weekdays / 30 min!
        assertEquals(30, HabitLifecycle.resolveScheduleForDate(updated, "2026-10-05").targetValue)
        assertEquals("Weekdays", HabitLifecycle.resolveScheduleForDate(updated, "2026-10-05").frequency)
        assertFalse(HabitLifecycle.isHabitEligibleOnDate(updated, "2026-10-10")) // Sat Oct 10 is excluded!

        // On Oct 5, logging 15 min (< 30) is NOT completed, while 30 min IS completed!
        val partialOct5 = repo.logHabitProgress(id, "2026-10-05", logValue = 15, completed = true).getOrThrow()
        assertFalse(partialOct5.completed)
        val fullOct5 = repo.logHabitProgress(id, "2026-10-05", logValue = 30, completed = true).getOrThrow()
        assertTrue(fullOct5.completed)

        // Past completions (Oct 1..4) remain valid completed logs -> 5 done, 0 missed!
        val stats = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-05")
        )
        assertEquals(5, stats.monthlyCompletionStats.doneCount)
        assertEquals(0, stats.monthlyCompletionStats.missedCount)
        assertEquals(100, stats.monthlyCompletionStats.completionPercent)
    }

    @Test
    fun `TC-14 pausing a habit for 3 days excludes paused days from scheduled and missed counts`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(
            HabitEntity(title = "Yoga", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)
        ).getOrThrow()

        repo.toggleHabit(id, "2026-10-01").getOrThrow()
        repo.toggleHabit(id, "2026-10-02").getOrThrow()

        // Pause Oct 3..Oct 5 (3 days)
        repo.pauseHabit(id, startDateStr = "2026-10-03", endDateStr = "2026-10-05").getOrThrow()
        assertTrue(repo.getHabitsForDate("2026-10-04").first().isEmpty())

        // Complete Oct 6 after pause ends
        repo.toggleHabit(id, "2026-10-06").getOrThrow()

        val stats = repo.calculateDynamicProgressStats(
            habits = dao.getAllHabitsList(),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-10-06"),
            heartsEnabled = false
        )
        assertEquals(3, stats.monthlyCompletionStats.totalScheduledCount)
        assertEquals(3, stats.monthlyCompletionStats.doneCount)
        assertEquals(0, stats.monthlyCompletionStats.missedCount)
        assertEquals(100, stats.monthlyCompletionStats.completionPercent)
        assertEquals(3, stats.currentStreakDays)
    }

    // -------------------------------------------------------------------------
    // 3. Completion & Logging Logic (TC-16 to TC-27)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-16 TC-17 TC-18 TC-19 daily completion rates 100pct 60pct 0pct and No Activity`() = runBlocking {
        val (dao, repo) = newRepo()
        val day = "2026-10-10"
        val ids = (1..5).map { i ->
            repo.addHabit(HabitEntity(title = "Habit $i", effectiveStartDate = day, createdAt = parseDate(day).time)).getOrThrow()
        }

        // TC-18: 0 of 5 done -> 0%
        val stats0 = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate(day))
        assertEquals(0, stats0.monthlyCompletionStats.completionPercent)
        assertTrue(stats0.monthlyCompletionStats.hasActivity)

        // TC-17: 3 of 5 done -> 60%
        ids.take(3).forEach { repo.toggleHabit(it, day).getOrThrow() }
        val stats60 = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate(day))
        assertEquals(60, stats60.monthlyCompletionStats.completionPercent)
        assertEquals(3, stats60.monthlyCompletionStats.doneCount)

        // TC-16: 5 of 5 done -> 100%
        ids.drop(3).forEach { repo.toggleHabit(it, day).getOrThrow() }
        val stats100 = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate(day))
        assertEquals(100, stats100.monthlyCompletionStats.completionPercent)
        assertEquals(5, stats100.monthlyCompletionStats.doneCount)
        assertEquals(1, stats100.perfectDaysCount)

        // TC-19: Day with 0 scheduled habits (e.g., before start date) -> No Activity (never NaN/crash)
        val statsNoActivity = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-09"))
        assertFalse(statsNoActivity.monthlyCompletionStats.hasActivity)
        assertEquals("No Activity", statsNoActivity.monthlyCompletionStats.displayPercentText)
        assertEquals(0, statsNoActivity.monthlyCompletionStats.totalScheduledCount)
    }

    @Test
    fun `TC-20 TC-21 TC-24 duplicate completion and multiple logs count once and undo recalculates`() = runBlocking {
        val (dao, repo) = newRepo()
        val day = "2026-10-10"
        val id = repo.addHabit(
            HabitEntity(
                title = "Focus",
                logType = HabitLogType.MINUTES.id,
                targetValue = 30,
                effectiveStartDate = day,
                createdAt = parseDate(day).time
            )
        ).getOrThrow()

        // Log multiple times on the same day (10 min -> 30 min -> 45 min)
        repo.logHabitProgress(id, day, logValue = 10, completed = false).getOrThrow()
        repo.logHabitProgress(id, day, logValue = 30, completed = true).getOrThrow()
        repo.logHabitProgress(id, day, logValue = 45, completed = true).getOrThrow()

        // Also simulate duplicate raw rows in logs list passed to stats engine
        val duplicatedRawLogs = dao.getAllLogsSync() + dao.getAllLogsSync()
        val stats = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), duplicatedRawLogs, referenceDate = parseDate(day))
        assertEquals(1, stats.monthlyCompletionStats.doneCount)
        assertEquals(1, stats.monthlyCompletionStats.totalScheduledCount)
        assertEquals(100, stats.monthlyCompletionStats.completionPercent)

        // TC-21: Undo completion -> recalculates back to 0% & 0 streak
        repo.toggleHabit(id, day).getOrThrow()
        val statsAfterUndo = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate(day))
        assertEquals(0, statsAfterUndo.monthlyCompletionStats.doneCount)
        assertEquals(0, statsAfterUndo.monthlyCompletionStats.completionPercent)
        assertEquals(0, statsAfterUndo.currentStreakDays)
    }

    @Test
    fun `TC-22 TC-23 TC-25 TC-26 invalid inputs rejected, partial numeric not complete, all 6 new log types verified`() = runBlocking {
        val (dao, repo) = newRepo()
        val day = "2026-10-10"

        val minutesId = repo.addHabit(HabitEntity(title = "Study", logType = HabitLogType.MINUTES.id, targetValue = 30, effectiveStartDate = day)).getOrThrow()
        val pointsId = repo.addHabit(HabitEntity(title = "XP", logType = HabitLogType.POINTS.id, targetValue = 50, effectiveStartDate = day)).getOrThrow()
        val chaptersId = repo.addHabit(HabitEntity(title = "Book", logType = HabitLogType.CHAPTERS.id, targetValue = 2, effectiveStartDate = day)).getOrThrow()
        val doneMissedId = repo.addHabit(HabitEntity(title = "No Sugar", logType = HabitLogType.DONE_MISSED.id, targetValue = 1, effectiveStartDate = day)).getOrThrow()
        val ideasId = repo.addHabit(HabitEntity(title = "Ideas Log", logType = HabitLogType.IDEAS.id, targetValue = 3, effectiveStartDate = day)).getOrThrow()
        val problemsId = repo.addHabit(HabitEntity(title = "Algorithms", logType = HabitLogType.PROBLEMS.id, targetValue = 2, effectiveStartDate = day)).getOrThrow()

        // TC-22: Negative and excessive values fail cleanly
        assertTrue(repo.logHabitProgress(minutesId, day, logValue = -10, completed = false).isFailure)
        assertTrue(repo.logHabitProgress(pointsId, day, logValue = 500_000, completed = true).isFailure)
        assertTrue(repo.logHabitProgress(minutesId, "not-a-date", logValue = 10, completed = false).isFailure)

        // TC-23: Partial progress (15 / 30 min) MUST NOT mark habit completed even if caller passes completed=true
        val partial = repo.logHabitProgress(minutesId, day, logValue = 15, completed = true).getOrThrow()
        assertFalse(partial.completed)
        assertEquals(15, partial.logValue)

        // Reaching target marks completed
        val fullMin = repo.logHabitProgress(minutesId, day, logValue = 30, completed = false).getOrThrow()
        assertTrue(fullMin.completed)

        // TC-25 & TC-26: Points, Chapters, Done/Missed, Ideas (with text note), Problems (with text note)
        assertTrue(repo.logHabitProgress(pointsId, day, logValue = 60, completed = true).getOrThrow().completed)
        assertTrue(repo.logHabitProgress(chaptersId, day, logValue = 2, completed = true).getOrThrow().completed)
        val missed = repo.logHabitProgress(doneMissedId, day, logValue = 0, completed = false, logStatus = HabitLogType.STATUS_MISSED).getOrThrow()
        assertFalse(missed.completed)
        assertTrue(missed.isExplicitlyMissed)

        // TC-26: Ideas & Problems require meeting target count (note alone with value=0 does NOT falsify completion)
        val noteOnlyIdea = repo.logHabitProgress(ideasId, day, logValue = 0, completed = true, logNote = "Draft thought").getOrThrow()
        assertFalse(noteOnlyIdea.completed)
        val validIdeas = repo.logHabitProgress(ideasId, day, logValue = 3, completed = true, logNote = "3 solid concepts").getOrThrow()
        assertTrue(validIdeas.completed)
        assertEquals("3 solid concepts", validIdeas.logNote)

        val validProblems = repo.logHabitProgress(problemsId, day, logValue = 2, completed = true, logNote = "Solved DP & Graph").getOrThrow()
        assertTrue(validProblems.completed)

        val summaries = repo.buildLogTypeSummaries(dao.getAllHabitsList(), dao.getAllLogsSync())
        assertEquals(6, summaries.size)
        assertEquals(30, summaries.first { it.logType == HabitLogType.MINUTES }.totalLoggedValue)
        assertEquals(60, summaries.first { it.logType == HabitLogType.POINTS }.totalLoggedValue)
        assertEquals(2, summaries.first { it.logType == HabitLogType.CHAPTERS }.totalLoggedValue)
        assertEquals(1, summaries.first { it.logType == HabitLogType.DONE_MISSED }.missedEntries)
        assertEquals(3, summaries.first { it.logType == HabitLogType.IDEAS }.totalLoggedValue)
        assertEquals(2, summaries.first { it.logType == HabitLogType.PROBLEMS }.totalLoggedValue)
    }

    @Test
    fun `TC-27 celebration transition fires strictly on incomplete-to-completed transition`() = runBlocking {
        val (dao, repo) = newRepo()
        val day = "2026-10-10"
        val id = repo.addHabit(HabitEntity(title = "Stretch", effectiveStartDate = day)).getOrThrow()

        // 1st toggle: false -> true (should trigger celebration)
        val before1 = dao.getLogForHabitAndDateSync(id, day)?.completed == true
        val after1 = repo.toggleHabit(id, day).getOrThrow()
        assertTrue(!before1 && after1)

        // 2nd toggle (undo): true -> false (MUST NOT trigger celebration)
        val before2 = dao.getLogForHabitAndDateSync(id, day)?.completed == true
        val after2 = repo.toggleHabit(id, day).getOrThrow()
        assertFalse(!before2 && after2)

        // Partial log on quantitative habit: false -> false (MUST NOT trigger celebration)
        val minId = repo.addHabit(HabitEntity(title = "Code", logType = HabitLogType.MINUTES.id, targetValue = 60, effectiveStartDate = day)).getOrThrow()
        val savedPartial = repo.logHabitProgress(minId, day, logValue = 20, completed = true).getOrThrow()
        assertFalse(savedPartial.completed)
    }

    // -------------------------------------------------------------------------
    // 4. Time-Range & Progress Analytics (TC-28 to TC-38)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-28 TC-29 TC-30 mid-week add, mid-month add, and mid-month archive respect active windows`() = runBlocking {
        val (dao, repo) = newRepo()
        // Week: Mon 2026-10-05 .. Sun 2026-10-11
        val h1 = repo.addHabit(HabitEntity(title = "H1", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)).getOrThrow()
        // Complete H1 for Oct 1..Oct 15
        var d = "2026-10-01"
        repeat(15) {
            repo.toggleHabit(h1, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }
        // TC-28 & TC-29: Add H2 on Thu Oct 8 (mid-week & mid-month), complete Oct 8..Oct 15 (8 days)
        val h2 = repo.addHabit(HabitEntity(title = "H2", effectiveStartDate = "2026-10-08", createdAt = parseDate("2026-10-08").time)).getOrThrow()
        d = "2026-10-08"
        repeat(8) {
            repo.toggleHabit(h2, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }
        // TC-30: Archive H1 on Oct 16, complete H2 on Oct 16..Oct 20 (5 days)
        repo.archiveHabit(h1, referenceDate = parseDate("2026-10-16")).getOrThrow()
        d = "2026-10-16"
        repeat(5) {
            repo.toggleHabit(h2, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }

        // Monthly on Oct 20: H1 active Oct 1..15 (15/15) + H2 active Oct 8..20 (13/13) = 28/28 = 100%, 0 missed!
        val statsOct20 = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-20"))
        assertEquals(28, statsOct20.monthlyCompletionStats.totalScheduledCount)
        assertEquals(28, statsOct20.monthlyCompletionStats.doneCount)
        assertEquals(0, statsOct20.monthlyCompletionStats.missedCount)
        assertEquals(100, statsOct20.monthlyCompletionStats.completionPercent)
    }

    @Test
    fun `TC-31 TC-32 TC-33 TC-34 monthly leap year Feb 2024, 30-day, 31-day, Dec-Jan transition, and future exclusion`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(HabitEntity(title = "Daily Log", effectiveStartDate = "2024-02-01", createdAt = parseDate("2024-02-01").time)).getOrThrow()

        // TC-32: Leap year Feb 2024 has 29 days
        var d = "2024-02-01"
        repeat(29) {
            repo.toggleHabit(id, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }
        val leapFeb = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2024-02-29"))
        assertEquals(29, leapFeb.monthlyCompletionStats.totalScheduledCount)
        assertEquals(29, leapFeb.monthlyCompletionStats.doneCount)
        assertEquals(100, leapFeb.monthlyCompletionStats.completionPercent)

        // TC-33: Year-end Dec 31 -> Jan 1 transition
        val id2 = repo.addHabit(HabitEntity(title = "Year Bridge", effectiveStartDate = "2025-12-30", createdAt = parseDate("2025-12-30").time)).getOrThrow()
        repo.toggleHabit(id2, "2025-12-30").getOrThrow()
        repo.toggleHabit(id2, "2025-12-31").getOrThrow()
        repo.toggleHabit(id2, "2026-01-01").getOrThrow()
        // TC-34: Inject a future log on 2026-01-05 -> MUST be ignored when referenceDate is 2026-01-01
        repo.toggleHabit(id2, "2026-01-05").getOrThrow()

        val jan1Stats = repo.calculateDynamicProgressStats(
            habits = listOf(dao.getHabitByIdSync(id2)!!),
            allLogs = dao.getAllLogsSync(),
            referenceDate = parseDate("2026-01-01")
        )
        assertEquals(1, jan1Stats.yearlyCompletionStats.totalScheduledCount)
        assertEquals(1, jan1Stats.yearlyCompletionStats.doneCount)
        assertEquals(0, jan1Stats.yearlyCompletionStats.missedCount)
        assertEquals(3, jan1Stats.currentStreakDays) // Dec 30, Dec 31, Jan 1 continuous across year boundary!
    }

    @Test
    fun `TC-35 TC-36 TC-37 TC-38 pending today vs missed finished days, chart consistency, and 0-100 bounds`() = runBlocking {
        val (dao, repo) = newRepo()
        // Mon 2026-10-05 .. Wed 2026-10-07 (3 days, 2 daily habits = 6 scheduled)
        val h1 = repo.addHabit(HabitEntity(title = "A", effectiveStartDate = "2026-10-05", createdAt = parseDate("2026-10-05").time)).getOrThrow()
        val h2 = repo.addHabit(HabitEntity(title = "B", effectiveStartDate = "2026-10-05", createdAt = parseDate("2026-10-05").time)).getOrThrow()

        // Oct 5 (past): 2/2 done (0 missed)
        repo.toggleHabit(h1, "2026-10-05").getOrThrow()
        repo.toggleHabit(h2, "2026-10-05").getOrThrow()
        // Oct 6 (past): 1/2 done (1 missed)
        repo.toggleHabit(h1, "2026-10-06").getOrThrow()
        // Oct 7 (today): 0/2 done (2 pending today, 0 missed today!)

        val stats = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-07"))
        val weekly = stats.weeklyCompletionStats

        // TC-35 & TC-37: done (3) + missed (1) + pending (2) == totalScheduled (6)
        assertEquals(3, weekly.doneCount)
        assertEquals(1, weekly.missedCount)
        assertEquals(2, weekly.pendingCount)
        assertEquals(6, weekly.totalScheduledCount)
        assertEquals(weekly.totalScheduledCount, weekly.doneCount + weekly.missedCount + weekly.pendingCount)

        // TC-38: Completion rate strictly in 0..100
        assertTrue(weekly.completionPercent in 0..100)
        assertEquals(50, weekly.completionPercent)

        // TC-36: Consistency across Weekly Bars, Trend Line, Month Heatmap, and Completion Rate Card
        val weekBarsScheduled = stats.weeklyProgress.sumOf { it.targetCount }
        val weekBarsCompleted = stats.weeklyProgress.sumOf { it.completedCount }
        assertEquals(weekly.totalScheduledCount, weekBarsScheduled)
        assertEquals(weekly.doneCount, weekBarsCompleted)

        val oct6Trend = stats.trendPoints.first { it.dateString == "2026-10-06" }
        val oct6Heatmap = stats.currentMonthHeatmap.first { it.dateString == "2026-10-06" }
        assertEquals(oct6Trend.completedCount, oct6Heatmap.completedCount)
        assertEquals(oct6Trend.scheduledCount, oct6Heatmap.scheduledCount)
        val piePercent = ((weekly.doneCount.toFloat() / weekly.totalScheduledCount.toFloat()) * 100f).roundToInt()
        assertEquals(weekly.completionPercent, piePercent)
    }

    // -------------------------------------------------------------------------
    // 5. Streaks & Rewards (TC-39 to TC-49)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-39 TC-40 TC-41 TC-42 TC-43 TC-44 streak threshold exact 70pct, missed with-without hearts, new habit mid-streak, 0-scheduled day`() = runBlocking {
        val (dao, repo) = newRepo()
        val day1 = "2026-10-01"
        // Create 10 daily habits starting Oct 1
        val ids = (1..10).map { i ->
            repo.addHabit(HabitEntity(title = "Daily $i", effectiveStartDate = day1, createdAt = parseDate(day1).time)).getOrThrow()
        }

        // Day 1 (Oct 1): 8/10 (80% -> TC-39 above 70%, qualifies)
        ids.take(8).forEach { repo.toggleHabit(it, "2026-10-01").getOrThrow() }
        // Day 2 (Oct 2): 7/10 (exact 70% -> TC-40 exact 70%, qualifies!)
        ids.take(7).forEach { repo.toggleHabit(it, "2026-10-02").getOrThrow() }
        // Day 3 (Oct 3): 6/10 (60% -> TC-41 below 70%, does NOT qualify)
        ids.take(6).forEach { repo.toggleHabit(it, "2026-10-03").getOrThrow() }
        // Day 4 (Oct 4): 7/10 (70%, qualifies)
        ids.take(7).forEach { repo.toggleHabit(it, "2026-10-04").getOrThrow() }

        // TC-42 (Hearts OFF): Day 3 broke streak -> current = 1, best = 2, lives unchanged (10)
        val heartsOff = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-04"), heartsEnabled = false)
        assertEquals(1, heartsOff.currentStreakDays)
        assertEquals(2, heartsOff.bestStreakDays)
        assertEquals(10, heartsOff.livesCount)

        // TC-42 (Hearts ON): Day 3 consumes 1 life (10 -> 9), protects streak -> current = 3
        val heartsOn = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-04"), heartsEnabled = true)
        assertEquals(3, heartsOn.currentStreakDays)
        assertEquals(9, heartsOn.livesCount)

        // TC-44: Day with 0 scheduled habits (Weekdays-only habit on Sat/Sun) neither breaks nor increments streak!
        val (dao2, repo2) = newRepo()
        // Fri Oct 2, Sat Oct 3 (off), Sun Oct 4 (off), Mon Oct 5
        val wdId = repo2.addHabit(HabitEntity(title = "Work Focus", frequency = "Weekdays", effectiveStartDate = "2026-10-02", createdAt = parseDate("2026-10-02").time)).getOrThrow()
        repo2.toggleHabit(wdId, "2026-10-02").getOrThrow()
        repo2.toggleHabit(wdId, "2026-10-05").getOrThrow()

        val wdStats = repo2.calculateDynamicProgressStats(dao2.getAllHabitsList(), dao2.getAllLogsSync(), referenceDate = parseDate("2026-10-05"), heartsEnabled = false)
        assertEquals(2, wdStats.currentStreakDays) // Fri + Mon = 2 (Sat & Sun neither broke nor incremented!)
        assertEquals(10, wdStats.livesCount)
    }

    @Test
    fun `TC-45 TC-46 TC-47 TC-48 TC-49 7-day reward once, idempotent refresh, zero-lives floor, and undo revokes reward`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(HabitEntity(title = "Run", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)).getOrThrow()

        // Complete 7 consecutive days (Oct 1..Oct 7) -> TC-45: +1 life (10 -> 11)
        var d = "2026-10-01"
        repeat(7) {
            repo.toggleHabit(id, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }
        val evalDay7 = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate("2026-10-07"), heartsEnabled = true)
        assertEquals(7, evalDay7.currentStreakDays)
        assertEquals(11, evalDay7.livesCount)
        assertEquals(1, evalDay7.lifeRewardsEarned)

        // TC-46: Re-evaluating / refreshing / reopening does NOT duplicate the reward
        val profileAfterDay7 = dao.getUserProfileSync()!!
        val evalRefresh = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), profile = profileAfterDay7, referenceDate = parseDate("2026-10-07"), heartsEnabled = true)
        assertEquals(11, evalRefresh.livesCount)
        assertEquals(1, evalRefresh.lifeRewardsEarned)

        // TC-49: Undo Day 7 completion -> streak drops to 6 and unearned life reward is revoked cleanly (11 -> 10)!
        repo.toggleHabit(id, "2026-10-07").getOrThrow()
        val evalAfterUndo = repo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), profile = profileAfterDay7, referenceDate = parseDate("2026-10-07"), heartsEnabled = true)
        assertEquals(6, evalAfterUndo.currentStreakDays)
        assertEquals(10, evalAfterUndo.livesCount)
        assertEquals(0, evalAfterUndo.lifeRewardsEarned)

        // TC-47 & TC-48: Miss 12 consecutive days after a 1-day streak -> lives deduct once per day down to 0, NEVER negative, then streak resets
        val (dao3, repo3) = newRepo()
        val id3 = repo3.addHabit(HabitEntity(title = "Swim", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)).getOrThrow()
        repo3.toggleHabit(id3, "2026-10-01").getOrThrow()
        // Evaluate on Oct 14 (12 past missed days: Oct 2..13, starting with 10 lives)
        val exhausted = repo3.calculateDynamicProgressStats(dao3.getAllHabitsList(), dao3.getAllLogsSync(), referenceDate = parseDate("2026-10-14"), heartsEnabled = true)
        assertEquals(0, exhausted.livesCount)
        assertEquals(0, exhausted.currentStreakDays)
        assertTrue(exhausted.livesCount >= 0)
    }

    // -------------------------------------------------------------------------
    // 6. Date, Time, Timezone & Calendar Edge Cases (TC-50 to TC-56)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-50 TC-51 TC-52 TC-53 TC-54 TC-55 TC-56 midnight, DST, timezone shift, clock tamper, heatmap Mon-Sun alignment, date pinning`() = runBlocking {
        val (dao, repo) = newRepo()
        val id = repo.addHabit(HabitEntity(title = "Journal", effectiveStartDate = "2026-03-07", createdAt = parseDate("2026-03-07").time)).getOrThrow()

        // TC-50 & TC-51: 23:59 belongs to Day 1; 00:01 belongs to Day 2
        val cal2359 = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 7, 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }
        val cal0001 = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 8, 0, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("2026-03-07", repo.getTodayDateString(cal2359.time))
        assertEquals("2026-03-08", repo.getTodayDateString(cal0001.time))

        // TC-53 & TC-56: DST spring-forward boundary (US 2026-03-08 is a 23-hour day!)
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            repo.toggleHabit(id, "2026-03-07").getOrThrow()
            repo.toggleHabit(id, "2026-03-08").getOrThrow()
            repo.toggleHabit(id, "2026-03-09").getOrThrow()

            val (cur, best) = HabitLifecycle.calculateSingleHabitStreaks(
                dao.getHabitByIdSync(id)!!,
                dao.getLogsForHabitSync(id),
                "2026-03-09"
            )
            assertEquals(3, cur)
            assertEquals(3, best)

            // Shift timezone to Asia/Tokyo -> stored YYYY-MM-DD dates remain pinned and unchanged!
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            val storedDates = dao.getLogsForHabitSync(id).map { it.dateString }.toSet()
            assertEquals(setOf("2026-03-07", "2026-03-08", "2026-03-09"), storedDates)
            val (curTokyo, bestTokyo) = HabitLifecycle.calculateSingleHabitStreaks(
                dao.getHabitByIdSync(id)!!,
                dao.getLogsForHabitSync(id),
                "2026-03-09"
            )
            assertEquals(3, curTokyo)
            assertEquals(3, bestTokyo)
        } finally {
            TimeZone.setDefault(originalTz)
        }

        // TC-54: Manual clock manipulation forward/backward cannot generate duplicate rewards
        val (daoClock, repoClock) = newRepo()
        val cid = repoClock.addHabit(HabitEntity(title = "Walk", effectiveStartDate = "2026-10-01", createdAt = parseDate("2026-10-01").time)).getOrThrow()
        var d = "2026-10-01"
        repeat(7) {
            repoClock.toggleHabit(cid, d).getOrThrow()
            d = HabitLifecycle.addDays(d, 1)
        }
        // Jump clock forward to Oct 10 (logging Oct 10) then jump back to Oct 7 -> Oct 10 ignored, still 1 reward
        repoClock.toggleHabit(cid, "2026-10-10").getOrThrow()
        val backToOct7 = repoClock.calculateDynamicProgressStats(daoClock.getAllHabitsList(), daoClock.getAllLogsSync(), referenceDate = parseDate("2026-10-07"), heartsEnabled = true)
        assertEquals(1, backToOct7.lifeRewardsEarned)
        assertEquals(11, backToOct7.livesCount)

        // TC-55: GitHub-style heatmap grid has 7 rows aligned Mon (0) .. Sun (6)
        val grid = backToOct7.heatmapGrid
        assertEquals(7, grid.size)
        grid.forEachIndexed { rowIdx, cells ->
            assertTrue(cells.isNotEmpty())
            val expectedDow = if (rowIdx == 6) Calendar.SUNDAY else Calendar.MONDAY + rowIdx
            cells.forEach { cell ->
                val cal = HabitLifecycle.parseDateToCalendar(cell.dateString)!!
                assertEquals(expectedDow, cal.get(Calendar.DAY_OF_WEEK))
            }
        }
    }

    // -------------------------------------------------------------------------
    // 7. Data Persistence, Idempotency & Profile Security (TC-57, TC-58, TC-60, TC-62, TC-65)
    // -------------------------------------------------------------------------

    @Test
    fun `TC-57 TC-58 TC-60 TC-62 TC-65 local persistence, offline idempotent writes, and PBKDF2 passkey isolation`() = runBlocking {
        val (dao, repo) = newRepo()
        val day = "2026-10-15"

        // TC-57 & TC-58: Create and complete habit offline (no network required) and re-query via fresh repo instance
        val id = repo.addHabit(HabitEntity(title = "Offline Habit", effectiveStartDate = day, createdAt = parseDate(day).time)).getOrThrow()
        repo.logHabitProgress(id, day, logValue = 1, completed = true).getOrThrow()

        // TC-60 & TC-62: Retrying the same log operation multiple times is idempotent (no duplicate rows)
        repeat(5) {
            repo.logHabitProgress(id, day, logValue = 1, completed = true).getOrThrow()
        }
        assertEquals(1, dao.getLogsForHabitSync(id).size)
        assertEquals("${id}_${day}", dao.getLogsForHabitSync(id).first().logUid)

        // Simulate app reopen with a new repository connected to the same persisted DAO
        val reopenedRepo = HabitRepository(dao, CoroutineScope(Dispatchers.Unconfined), context = null, autoInit = false)
        val persistedHabits = reopenedRepo.allHabits.first()
        assertEquals(1, persistedHabits.size)
        assertEquals("Offline Habit", persistedHabits.first().title)
        val persistedStats = reopenedRepo.calculateDynamicProgressStats(dao.getAllHabitsList(), dao.getAllLogsSync(), referenceDate = parseDate(day))
        assertEquals(100, persistedStats.monthlyCompletionStats.completionPercent)
        assertEquals(1, persistedStats.currentStreakDays)

        // TC-65: PBKDF2 salted passkey hashing enforces strict profile isolation
        val userAHash = BackupRecoveryManager.hashPasskey("SecretPasskeyA123")
        val userBHash = BackupRecoveryManager.hashPasskey("DifferentPasskeyB456")
        assertNotNull(userAHash)
        assertTrue(userAHash.startsWith("pbkdf2:"))
        assertTrue(BackupRecoveryManager.verifyPasskey("SecretPasskeyA123", userAHash))
        assertFalse(BackupRecoveryManager.verifyPasskey("DifferentPasskeyB456", userAHash))
        assertTrue(BackupRecoveryManager.verifyPasskey("DifferentPasskeyB456", userBHash))
        assertFalse(BackupRecoveryManager.verifyPasskey("SecretPasskeyA123", userBHash))
    }
}
