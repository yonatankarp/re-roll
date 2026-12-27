package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// An older book's background, as the 2024 rules play one: an increase that goes to any ability, and an origin feat of
// the player's choice, asked as the human's Versatile asks one.
class OlderBackgroundsTest {
    private fun backgroundWith(keys: String): Background? {
        val background = "{ id: 'a:background/b', name: B, abilities: [str, dex, con], skills: [], $keys }"
        return rulebookWith(mapOf("backgrounds/b.yaml" to fileOf(background))).background(id("a:background/b"))
    }

    /** The feats each choice of [background] offers, by id, beside the feat it gives by itself. */
    private fun offered(background: Background?): Pair<List<List<ContentId>>, ContentId?> = Pair(
        background?.choices.orEmpty().filterIsInstance<OriginChoice.Feat>().map { choice -> choice.feats.map { it.id.content } },
        background?.feat?.id?.content,
    )

    /** The origin feats the rules play, as the human's Versatile offers them. */
    private val originFeats: List<ContentId> = rulebookWith(emptyMap()).versatile()

    private fun Rulebook.versatile(): List<ContentId> = species.first { it.id == id("srd52:species/human") }.choices
        .filterIsInstance<OriginChoice.Feat>().single().feats.map { it.id.content }

    @Test
    fun `a background whose increase goes to any ability plays with all six`() {
        // Given
        val background = "{ id: 'a:background/b', name: B, abilities: [str, dex, con, int, wis, cha], skills: [], feat: 'srd52:feat/alert' }"
        val expected = Ability.entries.toSet()

        // When
        val actual = rulebookWith(mapOf("backgrounds/b.yaml" to fileOf(background))).background(id("a:background/b"))?.abilities

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one allowing any origin feat in place of its own asks for one, its own offered first, and gives none by itself`() {
        // Given
        val own = id("srd52:feat/skilled")
        val expected = Pair(listOf(listOf(own) + originFeats.filter { it != own }), null)

        // When
        val actual = offered(backgroundWith("feat: 'srd52:feat/skilled', featOr: origin"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one asking for an origin feat offers every origin feat the rules play`() {
        // Given
        val expected = Pair(listOf(originFeats), null)

        // When
        val actual = offered(backgroundWith("choices: [{ kind: feat, id: wanderer, category: origin }]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one allowing a feat of another category in place of its own gives its own and asks nothing`() {
        // Given
        val expected = Pair(emptyList<List<ContentId>>(), id("srd52:feat/alert"))

        // When
        val actual = offered(backgroundWith("feat: 'srd52:feat/alert', featOr: darkGift"))

        // Then
        assertEquals(expected, actual)
    }
}
