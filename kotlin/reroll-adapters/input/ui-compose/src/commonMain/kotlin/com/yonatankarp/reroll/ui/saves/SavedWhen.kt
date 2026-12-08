package com.yonatankarp.reroll.ui.saves

import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * How long before [now] a save kept at [savedAt] was, in short words ("just now", "2 min. ago", "1 hr. ago",
 * "3 days ago"), a save from later than now as just now; none from a week on, when the date says more.
 */
internal fun agoOf(savedAt: Instant, now: Instant): String? {
    val since = (now - savedAt).coerceAtLeast(Duration.ZERO)
    return when {
        since >= 7.days -> null
        since < 1.minutes -> "just now"
        since < 1.hours -> "${since.inWholeMinutes} min. ago"
        since < 1.days -> "${since.inWholeHours} hr. ago"
        since < 2.days -> "1 day ago"
        else -> "${since.inWholeDays} days ago"
    }
}

/** The date and time [savedAt] was in [zone], as "Dec 1, 2026, 3:04 PM". */
internal fun dateOf(savedAt: Instant, zone: TimeZone): String {
    val local = savedAt.toLocalDateTime(zone)
    val hour = (local.hour + 11) % 12 + 1
    val half = if (local.hour < 12) "AM" else "PM"
    return "${local.month.short} ${local.day}, ${local.year}, $hour:${local.minute.toString().padStart(2, '0')} $half"
}

/** The month's name cut to its first three letters, as a short date writes it. */
private val Month.short: String get() = name.take(3).lowercase().replaceFirstChar(Char::uppercaseChar)
