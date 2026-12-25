package org.eachroot.kinpage.mobile

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

internal fun englishWritingHeadline(published: Boolean, count: Int): String {
    val label = if (published) "Published Article" else "Active Draft"
    return if (count == 1) "1 $label" else "$count ${label}s"
}

@Immutable
internal data class CalendarDayCell(
    val date: LocalDate,
    val count: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
) {
    val hasEntry: Boolean get() = count > 0
}

internal enum class BadgeId(
    val wire: String,
    val titleZh: String,
    val titleEn: String,
    val goals: List<Int>,
) {
    ActiveDays("active_days", "累计写作天数", "Active Days", listOf(1, 7, 30, 100, 365)),
    Streak("streak", "连续写作记录", "Best Streak", listOf(2, 7, 14, 30, 100)),
    Published("published", "文章发布里程碑", "Published Posts", listOf(1, 5, 20, 50, 100)),
    Planet("planet", "星球上线纪念", "Live Planets", listOf(1, 3, 5, 10)),
}

@Immutable
internal data class WritingBadge(
    val id: BadgeId,
    val value: Int,
    val tier: Int,
    val currentGoal: Int,
    val nextGoal: Int,
    val unlocked: Boolean,
    val progress: Float,
) {
    val titleZh get() = id.titleZh
    val titleEn get() = id.titleEn
    val descZh get() = when (id) {
        BadgeId.ActiveDays -> "累计活跃 $value 天"
        BadgeId.Streak -> "最长连续 $value 天"
        BadgeId.Published -> "已发布 $value 篇文章"
        BadgeId.Planet -> "已发布 $value 个站点"
    }
    val descEn get() = when (id) {
        BadgeId.ActiveDays -> "$value active days"
        BadgeId.Streak -> "$value-day streak"
        BadgeId.Published -> "$value posts published"
        BadgeId.Planet -> "$value sites published"
    }
    val progressTextZh get() = if (nextGoal == 0) "已满级" else "$value/$nextGoal"
    val progressTextEn get() = if (nextGoal == 0) "Max tier" else "$value/$nextGoal"
}

@Immutable
internal data class WritingStats(
    val totalChars: Long,
    val totalDrafts: Int,
    val publishedCount: Int,
    val activeDaysCount: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val today: LocalDate,
    val activeDates: Set<LocalDate>,
    val badges: List<WritingBadge>,
) {
    val unlockedCount get() = badges.count { it.unlocked }
    val calendar: List<CalendarDayCell> by lazy {
        val first = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).minusDays(34)
        (0L..34L).map { offset ->
            val date = first.plusDays(offset)
            CalendarDayCell(date, if (date in activeDates) 1 else 0, date == today, date > today)
        }
    }
}

// Preserve the desktop snapshot offline. Only the current run and calendar
// depend on the day. Local drafts never change a desktop's earned tiers.
internal fun WritingStats.forOfflineDay(day: LocalDate): WritingStats =
    if (day <= today) this else copy(today = day, currentStreak = currentRun(activeDates, day))

private fun currentRun(dates: Set<LocalDate>, today: LocalDate): Int {
    var cursor = if (today in dates) today else today.minusDays(1)
    var run = 0
    while (cursor in dates) {
        run++
        cursor = cursor.minusDays(1)
    }
    return run
}

// Same thresholds and next-goal progress as store.ComputeWritingBadges.
// Used only when no current or cached desktop snapshot is available.
private fun localBadge(id: BadgeId, value: Int): WritingBadge {
    val tier = id.goals.count { it <= value }
    val current = id.goals.getOrNull(tier - 1) ?: 0
    val next = id.goals.getOrNull(tier) ?: 0
    return WritingBadge(id, value, tier, current, next, tier > 0, if (next == 0) 1f else value.toFloat() / next)
}

internal fun writingChars(body: String): Int =
    body.codePointCount(0, body.length) - body.count { it == ' ' || it == '\t' || it == '\n' || it == '\r' }

internal fun computeWritingStats(
    drafts: List<Draft>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    // null means the desktop has no article mirror. An empty response is authoritative.
    articles: List<DesktopArticle>? = null,
    publishedSites: Set<String> = emptySet(),
): WritingStats {
    val dates = sortedSetOf<LocalDate>()
    val sites = publishedSites.toMutableSet()
    var chars = 0L
    var posts = 0
    var saved = 0
    fun record(created: Long?, modified: Long, count: Int, published: Boolean) {
        val first = created?.takeIf { it > 0 } ?: modified
        if (first > 0) dates += Instant.ofEpochMilli(first).atZone(zone).toLocalDate()
        if (modified > first) dates += Instant.ofEpochMilli(modified).atZone(zone).toLocalDate()
        chars += count
        if (published) posts++ else saved++
    }
    val local = drafts.associateBy { it.id.lowercase() }
    val mirrored = mutableSetOf<String>()
    for (article in articles.orEmpty()) {
        val key = article.articleId.lowercase()
        mirrored += key
        // A preview is truncated and cannot supply a full-body character count.
        val count = article.content?.let(::writingChars) ?: local[key]?.charCount ?: 0
        record(article.publishedAt ?: local[key]?.createdAt, article.updatedAt, count, article.status == DesktopArticleStatus.published)
    }
    for (draft in drafts) {
        if (draft.publishedAt != null) {
            (draft.siteId ?: draft.siteName)?.let { sites += it }
            // A local receipt outlives the remote article, including after deletion.
            if (articles != null) continue
        }
        if (draft.id.lowercase() in mirrored) continue
        record(draft.createdAt, maxOf(draft.updatedAt, draft.publishedAt ?: 0L), draft.charCount, draft.publishedAt != null)
    }
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for (day in dates) {
        run = if (previous?.plusDays(1) == day) run + 1 else 1
        best = maxOf(run, best)
        previous = day
    }
    return WritingStats(
        totalChars = chars, totalDrafts = saved, publishedCount = posts, activeDaysCount = dates.size,
        currentStreak = currentRun(dates, today), bestStreak = best, today = today, activeDates = dates,
        badges = listOf(
            localBadge(BadgeId.ActiveDays, dates.size),
            localBadge(BadgeId.Streak, best),
            localBadge(BadgeId.Published, posts),
            localBadge(BadgeId.Planet, sites.size),
        ),
    )
}
