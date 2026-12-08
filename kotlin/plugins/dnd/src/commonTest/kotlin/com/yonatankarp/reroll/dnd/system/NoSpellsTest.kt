package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// An effect that bars spells, as Rage's: a creature under it is offered no spell on its turn, neither one cast nor a
// spell attack, cantrips included. The cleric and the wizard pregens beside a goblin.

private val BARRED = ActiveEffect(
    RAGE_SOURCE, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
)

/** The spells offered on the turn of [pregen] beside a goblin, with [effects] on it. */
private fun spellsOffered(pregen: Pregen, vararg effects: ActiveEffect): List<String> =
    anArena(thePlayer(pregen, effects.toList()) to Square(5, 5), aGoblin() to Square(5, 4)).offeredTurn()
        .map { it.id.value }.filter { it.startsWith("spell:") }

class NoSpellsTest {
    @Test
    fun `a cleric barred from spells is offered none`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = spellsOffered(SRD_CLERIC, BARRED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric barred among other effects is offered none`() {
        // Given
        val dodging = ActiveEffect(
            ActiveEffect.Source.of("tactic:dodge"), ActorId.PLAYER, ActiveEffect.What.Took(Tactic.Dodge), ActiveEffect.Lasts.UntilCastersNextTurn,
        )
        val expected = emptyList<String>()

        // When
        val actual = spellsOffered(SRD_CLERIC, BLESSED_BY_A_CLERIC, BARRED, dodging)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard barred from spells is offered no spell attack`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = spellsOffered(SRD_WIZARD, BARRED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard not barred is offered its spells`() {
        // Given
        val expected = listOf(
            "spell:srd52:spell/fire-bolt|goblin", "spell:srd52:spell/ray-of-frost|goblin",
        )

        // When
        val actual = spellsOffered(SRD_WIZARD).take(expected.size)

        // Then
        assertEquals(expected, actual)
    }
}
