package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TOKENS
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SHEET_PORTRAIT = "books/assets/a-book/hollis.webp"

// A sheet carries the portrait the content shows its hero's pregen by, and none where the content has none for it.
class SheetPictureTest {
    private val pregen = requireNotNull(HOLLIS_CHOSEN.actors.getValue(ActorId.PLAYER).pregen).content.toString()

    private fun viewWith(portraits: Map<String, String>) = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, portraits = portraits))

    @Test
    fun `the hero's sheet shows the portrait of the pregen he plays as`() {
        // Given
        val expected = PicturePath.of(SHEET_PORTRAIT)

        // When
        val actual = viewWith(mapOf(pregen to SHEET_PORTRAIT)).party(HOLLIS_CHOSEN).single().picture

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no portrait for his pregen, or another's only, the hero's sheet has no picture`() {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(THE_VIEW, viewWith(mapOf("srd52:pregen/rogue" to SHEET_PORTRAIT))).map { it.party(HOLLIS_CHOSEN).single().picture }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with no portrait is shown as the content shows a hero of their first class and species, and their own portrait over it`() {
        // Given
        val build = requireNotNull(HOLLIS_CHOSEN.actors.getValue(ActorId.PLAYER).build)
        val hero = build.levels.first().characterClass.id.content.toString() to build.species.id.toString()
        val expected = listOf(PicturePath.of("fighter.webp"), PicturePath.of(SHEET_PORTRAIT))

        // When
        val actual = listOf(emptyMap(), mapOf(pregen to SHEET_PORTRAIT)).map { portraits ->
            DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, portraits = portraits, classPictures = mapOf(hero to "fighter.webp"))).party(HOLLIS_CHOSEN).single().picture
        }

        // Then
        assertEquals(expected, actual)
    }
}
