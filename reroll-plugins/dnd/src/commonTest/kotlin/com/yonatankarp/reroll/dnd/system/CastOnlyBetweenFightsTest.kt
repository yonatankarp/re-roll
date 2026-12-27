package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.A_LONG_PRAYER
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell cast only between fights, as one too long to cast in a fight: it is offered between a scene's choices where
// the scene leaves time to rest, heals there as any heal does, and is never cast in a fight.

/** The cleric pregen at level 1 knowing [A_LONG_PRAYER] in place of Guiding Bolt, hurt to [hp]. */
private fun aClericKnowingTheLongPrayer(hp: Int = 3): DndState =
    aRunAs(SRD_CLERIC).withPlayerAt(hp, build = clericPregen(1, levelled = listOf(BLESS, CURE_WOUNDS, HEALING_WORD, A_LONG_PRAYER)).built())

/** The cleric's three heals: Cure Wounds, Healing Word and the long prayer. */
private val HEALS = setOf(CURE_WOUNDS.id, HEALING_WORD.id, A_LONG_PRAYER.id)

/** Which of the cleric's [HEALS] [this] run's player is offered on its turn in a fight. */
private fun DndState.healsCastInAFight(): List<Spell.Id> =
    player.spellChoices(emptyList(), this, SRD_RULEBOOK).filterIsInstance<TurnChoice.Cast>().map { it.spell }.distinct().filter { it in HEALS }

class CastOnlyBetweenFightsTest {
    @Test
    fun `a hurt cleric is offered the long prayer between fights only where the scene leaves time to rest`() {
        // Given
        val expected = listOf(
            "cast:player:srd52:spell/cure-wounds" to false,
            "cast:player:srd52:spell/healing-word" to false,
            "cast:player:srd52:spell/long-prayer" to true,
        )

        // When
        val actual = aClericKnowingTheLongPrayer().castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight the hurt cleric casts its other heals and never the long prayer`() {
        // Given
        val run = aClericKnowingTheLongPrayer()
        val skirmish = aSkirmish(run.player)
        val expected = listOf(CURE_WOUNDS.id, HEALING_WORD.id)

        // When
        val actual = skirmish.healsCastInAFight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast between fights the long prayer heals the hurt cleric`() {
        // Given
        val run = aClericKnowingTheLongPrayer()
        // 2d8 rolled as 1 and 3, and the cleric's Wisdom modifier of +3.
        val expected = run.player.hp + 7

        // When
        val cast = run.after(run.applying(DndEffect.CastBetween(ActorId.PLAYER, A_LONG_PRAYER.id, ritual = false), ScriptedDice(listOf(1, 3))).events)
        val actual = cast.player.hp

        // Then
        assertEquals(expected, actual)
    }
}
