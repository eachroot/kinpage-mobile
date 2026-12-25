package org.eachroot.kinpage.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

class WritingStatsTest {
    @Test
    fun englishHeadlinesUseSingularOnlyForOne() {
        assertEquals("0 Active Drafts", englishWritingHeadline(false, 0))
        assertEquals("1 Active Draft", englishWritingHeadline(false, 1))
        assertEquals("2 Active Drafts", englishWritingHeadline(false, 2))
        assertEquals("1 Published Article", englishWritingHeadline(true, 1))
        assertEquals("2 Published Articles", englishWritingHeadline(true, 2))
    }

    private val zone = ZoneOffset.UTC

    private fun epoch(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun computesStreakCalendarAndBadges() {
        val today = LocalDate.of(2026, 12, 6) // Sunday
        val drafts = listOf(
            Draft(
                id = "1",
                title = "Day 1",
                content = "a".repeat(600),
                photo = null,
                updatedAt = epoch(today.minusDays(2)),
                siteName = null,
                publishedAt = null,
                locked = false,
            ),
            Draft(
                id = "2",
                title = "Day 2",
                content = "b".repeat(500),
                photo = "base64photo",
                updatedAt = epoch(today.minusDays(1)),
                siteName = "My Blog",
                publishedAt = epoch(today.minusDays(1)),
                locked = true,
            ),
            Draft(
                id = "3",
                title = "Today",
                content = "c".repeat(120),
                photo = null,
                updatedAt = epoch(today),
                siteName = null,
                publishedAt = null,
                locked = false,
            ),
        )

        val stats = computeWritingStats(drafts, today = today, zone = zone)
        assertEquals(1220L, stats.totalChars)
        assertEquals(2, stats.totalDrafts)
        assertEquals(1, stats.publishedCount)
        assertEquals(3, stats.activeDaysCount)
        assertEquals(3, stats.currentStreak)
        assertEquals(35, stats.calendar.size)
        assertEquals(DayOfWeek.MONDAY, stats.calendar.first().date.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, stats.calendar.last().date.dayOfWeek)
        assertTrue(stats.calendar.last().isToday)
        assertTrue(stats.calendar.last().hasEntry)

        val byId = stats.badges.associateBy(WritingBadge::id)
        assertEquals(1, byId.getValue(BadgeId.ActiveDays).tier)
        assertEquals(7, byId.getValue(BadgeId.Streak).nextGoal)
        assertEquals(3f / 7f, byId.getValue(BadgeId.Streak).progress, 0.00001f)
        assertTrue(byId.getValue(BadgeId.Published).unlocked)
        assertTrue(byId.getValue(BadgeId.Planet).unlocked)
        assertEquals(4, stats.unlockedCount)
    }

    @Test
    fun fallbackUsesDistinctDatesFullBodiesAndDesktopMilestones() {
        val today = LocalDate.of(2026, 12, 6)
        val yesterday = epoch(today.minusDays(1))
        val local = Draft("A", "title", "wrong", null, yesterday, "Journal", yesterday, true, siteId = "site")
        val posts = (1..5).map { i ->
            val time = epoch(today.minusDays(10L - i))
            DesktopArticle(
                if (i == 1) "a" else "post$i", "site", "Journal", "title", "preview only",
                DesktopArticleStatus.published, time, time, null, if (i == 1) "文 \t😀\r\n" else null,
            )
        }
        val draft = Draft("b", "title", "一\u3000二", null, yesterday, null, null, false, createdAt = epoch(today.minusDays(9)))
        val stats = computeWritingStats(listOf(local, draft), today, zone, posts, setOf("site"))
        assertEquals(5L, stats.totalChars)
        assertEquals(1, stats.totalDrafts)
        assertEquals(5, stats.publishedCount)
        assertEquals(6, stats.activeDaysCount)
        assertEquals(1, stats.currentStreak)
        assertEquals(5, stats.bestStreak)
        val badges = stats.badges.associateBy { it.id }
        assertEquals(5, badges.getValue(BadgeId.Streak).value)
        assertEquals(2, badges.getValue(BadgeId.Published).tier)
        assertEquals(1, badges.getValue(BadgeId.Planet).value)
        val offline = stats.forOfflineDay(today.plusDays(1))
        assertEquals(0, offline.currentStreak)
        assertEquals(stats.badges, offline.badges)
        assertTrue(offline.calendar.single { it.isToday }.date == today.plusDays(1))
    }

    @Test
    fun desktopSnapshotSurvivesCacheWithServerProgressAndOrder() {
        val today = LocalDate.of(2026, 12, 6)
        val stats = computeWritingStats(emptyList(), today, zone)
        val space = Workspace(
            "b084f81a-9c58-4cf9-9b37-730c3fd48618", emptyList(), false,
            daily = DailyDesk(today.toString(), "day", "quote", null, emptyList()),
        )
        assertNull(parseWorkspace(space.toJson()).writingStats)
        val custom = stats.badges.last().copy(value = 5, tier = 1, currentGoal = 5, nextGoal = 8, progress = 0.625f, unlocked = true)
        val snapshot = stats.copy(totalChars = 3_000_000_000L, badges = listOf(custom) + stats.badges.dropLast(1))
        val json = space.copy(writingStats = snapshot).toJson()
        val restored = parseWorkspace(json)
        assertEquals(snapshot, restored.writingStats)
        assertEquals(snapshot, parseWorkspace(restored.toJson()).writingStats)
        json.getJSONObject("writingStats").getJSONArray("activeDates").put("2026-02-29")
        assertEquals(space, parseWorkspace(json))
        val invalid = restored.toJson()
        invalid.getJSONArray("badges").getJSONObject(0).put("progress", 2)
        assertNull(parseWorkspace(invalid).writingStats)
        invalid.remove("badges")
        assertNull(parseWorkspace(invalid).writingStats)
    }

    @Test
    fun emptyDesktopMirrorDoesNotResurrectDeletedPhonePosts() {
        val today = LocalDate.of(2026, 12, 6)
        val posted = Draft("id", "Local copy", "text", null, epoch(today), "Blog", epoch(today), true, siteId = "s")
        val old = computeWritingStats(listOf(posted), today, zone)
        assertEquals(1, old.publishedCount)
        assertEquals(4L, old.totalChars)
        val synced = computeWritingStats(listOf(posted), today, zone, articles = emptyList())
        assertEquals(0, synced.publishedCount)
        assertEquals(0L, synced.totalChars)
        assertTrue(synced.activeDates.isEmpty())
        assertEquals(0, synced.badges.single { it.id == BadgeId.Published }.tier)
    }

    @Test
    fun emptyDraftsProduceZeroStatsAndZeroUnlockedBadges() {
        val today = LocalDate.of(2026, 12, 6)
        val stats = computeWritingStats(emptyList(), today = today, zone = zone)
        assertEquals(0L, stats.totalChars)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.unlockedCount)
        assertEquals(35, stats.calendar.size)
        assertTrue(stats.calendar.none(CalendarDayCell::hasEntry))
    }
}
