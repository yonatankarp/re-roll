package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight row's aim: whom or how it is aimed, in the words its label already gives after the action's name, on each
// row whose name another row of the turn shares, so rows alike tell apart; none on a row its name tells apart. Corin
// Vale's turn at the roadside.

private val MAGIC_MISSILE = spellId("magic-missile")
private val AT_THE_FIRST_GOBLIN = TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_1, UNHURT_GOBLIN)
private val DARTS_TO_CHOOSE = TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3))
private val SCROLL = srdItem("spell-scroll-magic-missile")

/** Each row of [choices] drawn in Corin's turn, by its label, with its aim. */
private fun aimsOf(vararg choices: TurnChoice): List<Pair<String, String?>> =
    drawn(*choices, state = corinAtTheRoadside()).flatMap(ChoiceGroup::choices).filter { it.figures != null }.map { it.label to it.figures?.aim }

class FightRowAimTest {
    @Test
    fun `magic missiles three ways are each aimed as their labels say`() {
        // Given
        val expected = listOf(
            "Magic Missile: Goblin Warrior 1 (unhurt)" to "Goblin Warrior 1 (unhurt)",
            "Magic Missile: choose where 3 go" to "choose where 3 go",
            "Magic Missile: lowest HP first" to "lowest HP first",
        )

        // When
        val actual = aimsOf(
            TurnChoice.Cast(MAGIC_MISSILE, AT_THE_FIRST_GOBLIN),
            TurnChoice.Cast(MAGIC_MISSILE, DARTS_TO_CHOOSE),
            TurnChoice.Cast(MAGIC_MISSILE, TurnChoice.Cast.Aim.LowestHitPoints),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell scroll read two ways is aimed apart`() {
        // Given
        val expected = listOf("Goblin Warrior 1 (unhurt)", "lowest HP first")

        // When
        val actual = aimsOf(
            TurnChoice.Read(SCROLL, "Spell Scroll (Magic Missile)", AT_THE_FIRST_GOBLIN),
            TurnChoice.Read(SCROLL, "Spell Scroll (Magic Missile)", TurnChoice.Cast.Aim.LowestHitPoints),
        ).map { it.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor on each of two creatures is aimed at each by the words of its label`() {
        // Given
        val choices = arrayOf(
            TurnChoice.Cast(spellId("mage-armor"), TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(8))),
            TurnChoice.Cast(spellId("mage-armor"), AT_THE_FIRST_GOBLIN),
        )

        // When
        val actual = aimsOf(*choices)

        // Then: each aim is its label after the spell's name, and the two differ
        assertEquals(actual.map { (label, _) -> label.substringAfter("Mage Armor: ") }, actual.map { it.second })
        assertEquals(2, actual.mapNotNull { it.second }.distinct().size)
    }

    @Test
    fun `two attacks alike are aimed at their foes and a row its name tells apart has no aim`() {
        // Given
        val dagger = KnownAction.Id.Wielded(srdItem("dagger"))
        val expected = listOf(
            "Dagger: Goblin Warrior 1 (unhurt)" to "Goblin Warrior 1 (unhurt)",
            "Dagger: Goblin Warrior 2 (unhurt)" to "Goblin Warrior 2 (unhurt)",
            "Fire Bolt: Goblin Warrior 1 (unhurt)" to null,
        )

        // When
        val actual = aimsOf(
            TurnChoice.Use(dagger, ROADSIDE_GOBLIN_1, UNHURT_GOBLIN),
            TurnChoice.Use(dagger, ROADSIDE_GOBLIN_2, UNHURT_GOBLIN),
            TurnChoice.Use(KnownAction.Id.Cast(spellId("fire-bolt")), ROADSIDE_GOBLIN_1, UNHURT_GOBLIN),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slots row is named apart, so it has no aim`() {
        // Given
        val expected = listOf("Goblin Warrior 1 (unhurt)", "lowest HP first", null)

        // When
        val actual = aimsOf(
            TurnChoice.Cast(MAGIC_MISSILE, AT_THE_FIRST_GOBLIN),
            TurnChoice.Cast(MAGIC_MISSILE, TurnChoice.Cast.Aim.LowestHitPoints),
            TurnChoice.Cast(MAGIC_MISSILE, TurnChoice.Cast.Aim.LowestHitPoints, Spell.Level.of(2)),
        ).map { it.second }

        // Then
        assertEquals(expected, actual)
    }
}
