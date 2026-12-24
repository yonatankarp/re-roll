package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import kotlin.test.Test
import kotlin.test.assertEquals

// A store is named as owner/name, or by any link into its repository on GitHub.
class StoreRepoTest {
    @Test
    fun `a store is read from its name or any link into its repository`() {
        // Given
        val written = listOf(
            "owner/repo",
            " owner/repo ",
            "https://github.com/owner/repo",
            "github.com/owner/repo.git",
            "https://www.github.com/owner/repo/releases/tag/store?x=1",
        )
        val expected = written.map { "owner/repo" }

        // When
        val actual = written.map { StoreRepo.parse(it)?.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what names no repository on github is no store`() {
        // Given
        val written = listOf("", "owner", "https://gitlab.com/owner/repo", "-owner/repo", "owner/..", "owner/re po", "a@b/c")
        val expected = written.map { null }

        // When
        val actual = written.map { StoreRepo.parse(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an owner is at most thirty nine characters long`() {
        // Given
        val longest = "o".repeat(39) + "/repo"
        val tooLong = "o".repeat(40) + "/repo"
        val expected = listOf(longest, null)

        // When
        val actual = listOf(longest, tooLong).map { StoreRepo.parse(it)?.value }

        // Then
        assertEquals(expected, actual)
    }
}
