package com.yonatankarp.reroll.ui.saves

import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

// When a save was kept, as its card tells it: how long ago at noon on the eighth of December 2026, and the date.
class SavedWhenTest {
    private val noon = Instant.parse("2026-12-08T12:00:00Z")

    @Test
    fun `how long ago a save was kept is told in the largest whole unit up to a week`() {
        // Given
        val secondsBefore = listOf(
            -30 to "just now", 0 to "just now", 59 to "just now", 60 to "1 min. ago", 119 to "1 min. ago",
            120 to "2 min. ago", 3599 to "59 min. ago", 3600 to "1 hr. ago", 7199 to "1 hr. ago", 7200 to "2 hr. ago",
            86399 to "23 hr. ago", 86400 to "1 day ago", 172799 to "1 day ago", 172800 to "2 days ago",
            604799 to "6 days ago", 604800 to null,
        )
        val expected = secondsBefore.map { (_, ago) -> ago }

        // When
        val actual = secondsBefore.map { (before, _) -> agoOf(noon - before.seconds, noon) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the date a save was kept is told with its month day year and the hour on a twelve hour clock`() {
        // Given
        val dates = listOf(
            "2026-12-01T15:04:00Z" to "Dec 1, 2026, 3:04 PM",
            "2026-01-09T00:30:00Z" to "Jan 9, 2026, 12:30 AM",
            "2026-06-15T12:00:00Z" to "Jun 15, 2026, 12:00 PM",
            "2026-03-03T23:59:00Z" to "Mar 3, 2026, 11:59 PM",
            "2026-09-30T09:05:00Z" to "Sep 30, 2026, 9:05 AM",
        )
        val expected = dates.map { (_, date) -> date }

        // When
        val actual = dates.map { (savedAt, _) -> dateOf(Instant.parse(savedAt), TimeZone.UTC) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the date a save was kept is told in the players own time zone`() {
        // Given
        val dates = listOf(
            "2026-12-01T15:04:00Z" to "Dec 2, 2026, 12:04 AM",
            "2026-03-03T23:59:00Z" to "Mar 4, 2026, 8:59 AM",
            "2026-09-30T09:05:00Z" to "Sep 30, 2026, 6:05 PM",
        )
        val expected = dates.map { (_, date) -> date }

        // When
        val actual = dates.map { (savedAt, _) -> dateOf(Instant.parse(savedAt), TimeZoneContext.System.get("Asia/Tokyo")) }

        // Then
        assertEquals(expected, actual)
    }
}
