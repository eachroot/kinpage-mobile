package org.eachroot.kinpage.mobile

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

private fun JSONObject.stat(key: String) = wholeNumber(key)?.takeIf { it <= Int.MAX_VALUE }?.toInt()

// Treat the two optional fields as one snapshot. Missing or malformed stats
// must not prevent a legacy desktop from serving its sites and publication tasks.
internal fun parseWritingStats(workspace: JSONObject, date: String?): WritingStats? {
    val stats = workspace.optJSONObject("writingStats") ?: return null
    val days = stats.optJSONArray("activeDates") ?: return null
    val badges = workspace.optJSONArray("badges") ?: return null
    val today: LocalDate
    val dates = linkedSetOf<LocalDate>()
    try {
        today = LocalDate.parse(date ?: return null)
        for (i in 0 until days.length()) {
            dates += LocalDate.parse(days.opt(i) as? String ?: return null)
        }
    } catch (_: DateTimeParseException) {
        return null
    }
    val seen = mutableSetOf<BadgeId>()
    val list = mutableListOf<WritingBadge>()
    for (i in 0 until badges.length()) {
        val b = badges.optJSONObject(i) ?: return null
        val id = BadgeId.entries.find { it.wire == b.string("kind") } ?: continue
        if (!seen.add(id) || b.string("id") != id.wire) return null
        val progress = (b.opt("progress") as? Number)?.toFloat()?.takeIf { it in 0f..1f } ?: return null
        list += WritingBadge(
            id, b.stat("value") ?: return null, b.stat("tier") ?: return null,
            b.stat("currentGoal") ?: return null, b.stat("nextGoal") ?: return null,
            b.opt("unlocked") as? Boolean ?: return null, progress,
        )
    }
    if (list.isEmpty() || dates.size != days.length()) return null
    return WritingStats(
        totalChars = stats.wholeNumber("totalChars") ?: return null,
        totalDrafts = stats.stat("totalDrafts") ?: return null,
        publishedCount = stats.stat("publishedCount") ?: return null,
        activeDaysCount = stats.stat("activeDaysCount") ?: return null,
        currentStreak = stats.stat("currentStreak") ?: return null,
        bestStreak = stats.stat("bestStreak") ?: return null,
        today = today, activeDates = dates, badges = list,
    )
}

internal fun WritingStats.writeTo(workspace: JSONObject) {
    workspace.put(
        "writingStats",
        JSONObject().put("totalChars", totalChars).put("totalDrafts", totalDrafts)
            .put("publishedCount", publishedCount).put("activeDaysCount", activeDaysCount)
            .put("currentStreak", currentStreak).put("bestStreak", bestStreak)
            .put("activeDates", JSONArray(activeDates.map { it.toString() })),
    )
    workspace.put("badges", JSONArray(badges.map { b ->
        JSONObject().put("id", b.id.wire).put("kind", b.id.wire).put("value", b.value)
            .put("tier", b.tier).put("currentGoal", b.currentGoal).put("nextGoal", b.nextGoal)
            .put("unlocked", b.unlocked).put("progress", b.progress.toDouble())
    }))
}
