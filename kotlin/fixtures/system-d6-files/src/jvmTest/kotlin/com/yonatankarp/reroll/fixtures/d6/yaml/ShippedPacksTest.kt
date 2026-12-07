package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

private fun content(id: String) = requireNotNull(ContentId.parse(id))

private val GOBLIN = content("d6-base:foe/goblin")
private val GHOST = content("d6-base:foe/ghost")
private val CHIEF = content("goblin-ambush:foe/chief")
private val DIRTY_FIGHTING = content("d6-base:trick/dirty-fighting")
private val NASTY_FIGHTING = content("d6-override:trick/nasty-fighting")

// What plays for an id: an entry of the run's library, or nothing.
private fun D6Content.playing(vararg ids: ContentId): List<D6Entry?> = when (this) {
    is Content.Read -> ids.map { library.entry(it) }
    is Content.Refused -> error("Refused: $issues")
}

// The d6 packs as they ship: every plugin reads whole, and what plays for each id is the entry its files declare, or
// the one that replaces it in the run.
class ShippedPacksTest {
    @Test
    fun `every plugin of the d6 packs reads with nothing wrong`() {
        // Given
        val plugins = listOf("d6-base", "d6-override", "goblin-ambush", "haunted-house")
        val expected = plugins.map { it to emptyList<Issue>() }

        // When
        val actual = plugins.map { plugin ->
            plugin to when (val read = contentOf(repository, PACKS, plugin)) {
                is Content.Read -> emptyList()
                is Content.Refused -> read.issues
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin ambush plays the base packs foes its own chief and the override packs trick for the base packs`() {
        // Given
        val expected = listOf(
            D6Entry.Foe(GOBLIN, null, DIRTY_FIGHTING),
            D6Entry.Foe(GHOST, null, null),
            D6Entry.Foe(CHIEF, null, DIRTY_FIGHTING),
            D6Entry.Trick(NASTY_FIGHTING, DIRTY_FIGHTING),
            D6Entry.Trick(NASTY_FIGHTING, DIRTY_FIGHTING),
        )

        // When
        val actual = contentOf(repository, PACKS, "goblin-ambush")
            .playing(GOBLIN, GHOST, CHIEF, DIRTY_FIGHTING, NASTY_FIGHTING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house plays the base packs foes and trick and nothing of the override pack or the ambush`() {
        // Given
        val expected = listOf(
            D6Entry.Foe(GOBLIN, null, DIRTY_FIGHTING),
            D6Entry.Foe(GHOST, null, null),
            D6Entry.Trick(DIRTY_FIGHTING, null),
            null,
            null,
        )

        // When
        val actual = contentOf(repository, PACKS, "haunted-house")
            .playing(GOBLIN, GHOST, DIRTY_FIGHTING, CHIEF, NASTY_FIGHTING)

        // Then
        assertEquals(expected, actual)
    }

    // What an entry may write that nothing d6 plays reads (the headings it describes, what it reprints) is not kept.
    @Test
    fun `a foe that replaces another of its plugin plays for both with its own trick`() {
        // Given
        val storage = anAdventure(
            mapOf(
                FOES to items(
                    "{ id: 'a:foe/x', name: X, menace: 2, library: ['h'], reprint: 'b:foe/x' }",
                    "{ id: 'a:foe/y', replaces: 'a:foe/x', name: Y, menace: 3, trick: 'a:trick/t' }",
                ),
                TRICKS to items("{ id: 'a:trick/t', name: T }"),
            ),
        )
        val replacing = D6Entry.Foe(content("a:foe/y"), content("a:foe/x"), content("a:trick/t"))
        val expected = listOf(replacing, replacing, D6Entry.Trick(content("a:trick/t"), null))

        // When
        val actual = contentOf(storage, "plugins", "a").playing(content("a:foe/x"), content("a:foe/y"), content("a:trick/t"))

        // Then
        assertEquals(expected, actual)
    }
}
