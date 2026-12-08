package com.yonatankarp.reroll.kernel.version

import kotlin.test.Test
import kotlin.test.assertEquals

// Which of two versions comes later: a release is newer than the version installed only when it is after it.
class VersionOrderTest {
    @Test
    fun `a version comes after another by its major number then its minor then its patch each as a number`() {
        // Given
        val expected = mapOf(
            "1.0.1 after 1.0.0" to true,
            "1.1.0 after 1.0.9" to true,
            "2.0.0 after 1.9.9" to true,
            "1.10.0 after 1.9.0" to true,
            "1.0.10 after 1.0.9" to true,
            "10.0.0 after 9.0.0" to true,
            "1.0.0 after 1.0.0" to false,
            "1.0.0 after 1.0.1" to false,
            "1.9.9 after 2.0.0" to false,
            "1.2.0 after 1.10.0" to false,
            "1.0.9 after 1.1.0" to false,
        )

        // When
        val actual = expected.keys.associateWith { case ->
            val (later, earlier) = case.split(" after ").map(Version::of)
            later > earlier
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `versions are sorted from the earliest to the latest`() {
        // Given
        val expected = listOf("0.9.9", "1.0.0", "1.0.2", "1.2.0", "1.10.0", "2.0.0").map(Version::of)

        // When
        val actual = listOf("1.10.0", "2.0.0", "1.0.0", "1.2.0", "0.9.9", "1.0.2").map(Version::of).sorted()

        // Then
        assertEquals(expected, actual)
    }
}
