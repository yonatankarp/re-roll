package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.monkPregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.feature.MARTIAL_ARTS
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.UNHURT_GOBLIN
import com.yonatankarp.reroll.dnd.view.choice.smallPrintOf
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Martial Arts on the sheet and under its option (view change A2): its Bonus Unarmed Strike shows the Unarmed Strike's
// bonus and damage as Martial Arts makes it, Dexterity's +3 and the d6. A level 1 monk with a
// dagger, or in leather armour, played as Hollis.

/** The monk played as Hollis, carrying the SRD items [carrying] and nothing else. */
private fun theMonkWith(vararg carrying: String): DndState =
    HOLLIS_CHOSEN.withHollis(build = monkPregen().built(), inventory = Actor.Inventory(carrying.map(::srdItem), emptyList()))

/** The row named [label] among the player's attacks and actions in [state]. */
private fun rowOf(state: DndState, label: String): Sheet.Row = THE_VIEW.party(state).first { it.actor == ActorId.PLAYER }
    .sections.first { it.title == "Attacks and actions" }.rows.first { it.label == label }

class MartialArtsRowTest {
    @Test
    fun `the martial arts row shows the bonus unarmed strike with dexterity and the martial arts die`() {
        // Given
        val expected = "Martial Arts" to "+5, 1d6+3 bludgeoning"

        // When
        val actual = rowOf(theMonkWith("dagger"), "Martial Arts").let { it.label to it.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in armour the row shows the plain unarmed strike`() {
        // Given
        val expected = "+2, 1 bludgeoning"

        // When
        val actual = rowOf(theMonkWith("leather-armor"), "Martial Arts").value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bonus unarmed strike option's small print gives the attack`() {
        // Given
        val strike = TurnChoice.UseFeature(
            ActorId.PLAYER, MARTIAL_ARTS.id, 0, "Martial Arts", TurnChoice.UseFeature.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN),
        )
        // the test words hold no text for Martial Arts, so the attack is all there is
        val expected = "+5 to hit, 1d6+3 bludgeoning damage on a hit."

        // When
        val actual = smallPrintOf(strike, theMonkWith("dagger").fighting(ROADSIDE_FIGHT, "start-0"))

        // Then
        assertEquals(expected, actual)
    }
}
