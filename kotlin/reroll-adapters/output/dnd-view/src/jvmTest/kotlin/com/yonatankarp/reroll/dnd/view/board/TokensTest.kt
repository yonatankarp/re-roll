package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TOKENS
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "plugins/adventures/goblin-ambush/assets/goblin-warrior.webp"

// A fighter's token on the board is its monster's picture, as the content draws it, and the kind of creature the
// party first sees is that monster by its name and picture; a character has neither, nor has a monster drawn by none.
class TokensTest {
    private val drawn = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS)
    private val undrawn = WordsOf(SHIPPED_NAMES)
    private val unnamed = WordsOf(emptyMap(), tokens = SHIPPED_TOKENS)

    private fun actorsByName() = THE_ROADSIDE.actors.keys.sortedBy { it.value }

    @Test
    fun `each goblin warrior is drawn by the goblin warrior's picture, and the hero by none`() {
        // Given
        val ids = actorsByName()
        val expected = ids.associateWith { if (it == ActorId.PLAYER) null else PicturePath.of(WARRIOR) }

        // When
        val actual = ids.associateWith { drawn.tokenOf(THE_ROADSIDE.actors.getValue(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin warrior is first seen as a goblin warrior, and the hero as no kind at all`() {
        // Given
        val ids = actorsByName()
        val expected = ids.associateWith { if (it == ActorId.PLAYER) null else Combat.Fighter.Kind("Goblin Warrior", PicturePath.of(WARRIOR)) }

        // When
        val actual = ids.associateWith { drawn.kindOf(THE_ROADSIDE.actors.getValue(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster the content draws no picture for has no token and no kind`() {
        // Given
        val goblin = THE_ROADSIDE.actors.values.first { it.monster != null }
        val expected = null to null

        // When
        val actual = undrawn.tokenOf(goblin) to undrawn.kindOf(goblin)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster the content names not keeps its token but has no kind`() {
        // Given
        val goblin = THE_ROADSIDE.actors.values.first { it.monster != null }
        val expected = PicturePath.of(WARRIOR) to null

        // When
        val actual = unnamed.tokenOf(goblin) to unnamed.kindOf(goblin)

        // Then
        assertEquals(expected, actual)
    }
}
