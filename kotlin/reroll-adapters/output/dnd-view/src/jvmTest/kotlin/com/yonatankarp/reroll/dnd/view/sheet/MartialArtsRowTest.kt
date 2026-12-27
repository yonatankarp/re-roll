package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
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
import com.yonatankarp.reroll.dnd.view.choice.figuresOf
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Martial Arts on the sheet and under its option (view change A2): its Bonus Unarmed Strike shows the Unarmed Strike's
// bonus and damage as Martial Arts makes it, Dexterity's +3 and the d6; while armour, a Shield or a weapon that is no
// Monk weapon bars it, the row is greyed with the first reason of those. A level 1 monk played as Hollis.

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
    fun `in armour the row shows only why, no attack numbers`() {
        // Given
        val expected = Triple("", null, "Not while wearing armour")

        // When
        val actual = rowOf(theMonkWith("leather-armor"), "Martial Arts").let { Triple(it.value, it.detail, it.barred) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter in chain mail keeps its second wind row and what it prints, only the martial arts strike being barred by armour`() {
        // Given
        val expected = Triple("", "No roll needed.", null)

        // When
        val actual = rowOf(HOLLIS_CHOSEN, "Second Wind").let { Triple(it.value, it.detail, it.barred) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk in armour sees the martial arts row greyed, not while wearing armour, before its shield`() {
        // Given
        val expected = "Not while wearing armour"

        // When
        val actual = rowOf(theMonkWith("leather-armor", "shield"), "Martial Arts").barred

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with a shield sees the martial arts row greyed, not while holding a shield, before its weapon`() {
        // Given
        val expected = "Not while holding a Shield"

        // When
        val actual = rowOf(theMonkWith("shield", "longsword"), "Martial Arts").barred

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with a longsword sees the martial arts row greyed, not while wielding a non-monk weapon`() {
        // Given
        val expected = "Not while wielding a non-Monk weapon"

        // When
        val actual = rowOf(theMonkWith("longsword"), "Martial Arts").barred

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with a dagger sees the martial arts row as it is`() {
        // Given
        val expected: String? = null

        // When
        val actual = rowOf(theMonkWith("dagger"), "Martial Arts").barred

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bonus unarmed strike option's columns give the attack`() {
        // Given
        val strike = TurnChoice.UseFeature(
            ActorId.PLAYER, MARTIAL_ARTS.id, 0, "Martial Arts", TurnChoice.UseFeature.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN),
        )
        val expected = ChoiceGroup.Choice.Figures("Martial Arts", "5 ft", ChoiceGroup.Choice.Odds.Bonus(5), "1d6+3 bludgeoning")

        // When
        val actual = figuresOf(strike, theMonkWith("dagger").fighting(ROADSIDE_FIGHT, "start-0"))

        // Then
        assertEquals(expected, actual)
    }
}
