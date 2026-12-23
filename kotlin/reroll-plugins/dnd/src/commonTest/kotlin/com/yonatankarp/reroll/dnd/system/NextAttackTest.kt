package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An effect on a creature's next attack, as Sap's and Vex's: its attack roll has Disadvantage or Advantage, and the roll
// ends every such effect on it, in the order they came, hit or miss, before ending the target's openings; though not
// while the player is still asked whether to reroll a miss. Keeping that miss spends them then. The fighter on 5,5
// (longsword, +5) and a goblin warrior (scimitar, +4; Armor Class 15) on 5,4.

private val PLAYER = ActorId.PLAYER

private fun ended(on: ActorId, source: String, by: ActorId? = null) =
    Occurrence.Own(DndEvent.EffectEnded(on, ActiveEffect.Source.of(source), by))

private fun theFighter(vararg effects: ActiveEffect, heroicInspiration: Boolean = false) =
    thePlayer(SRD_FIGHTER, effects = effects.toList()).copy(heroicInspiration = heroicInspiration)

private fun swinging(fighter: Actor, goblin: Actor = aGoblin(), vararg faces: Int) =
    attacked(anArena(fighter to Square(5, 5), goblin to Square(5, 4)), PLAYER, LONGSWORD, GOBLIN, *faces)

private fun keeping(fighter: Actor, goblin: Actor = aGoblin()) = TACTIC_RULES.runFrame(
    DndFrame.KeepTheMiss(PLAYER, LONGSWORD, GOBLIN), anArena(fighter to Square(5, 5), goblin to Square(5, 4)), noDice(),
).events

class NextAttackTest {
    @Test
    fun `a sapped goblin attacks with disadvantage, which ends the sap`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(sappedBy(PLAYER))) to Square(5, 4), theFighter() to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS), ended(GOBLIN, "mastery:sap")), listOf(18, 3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sapped goblin that hits still spends the sap`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(sappedBy(PLAYER))) to Square(5, 4), theFighter() to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 16, 20, PLAYER, 19, A_HIT), ended(GOBLIN, "mastery:sap")), listOf(18, 16))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 16)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin sapped between other effects still attacks with disadvantage`() {
        // Given
        val goblin = aGoblin(effects = listOf(aDeafness(), sappedBy(PLAYER), aDeafness(ActorId("another-deafener"))))
        val fight = anArena(goblin to Square(5, 4), theFighter() to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS), ended(GOBLIN, "mastery:sap")), listOf(18, 3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter attacks with advantage, which ends the vex`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT), ended(PLAYER, "mastery:vex")), listOf(3, 15))

        // When
        val actual = swinging(theFighter(vexing(PLAYER)), aGoblin(), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter, the vex after another effect, still attacks with advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT), ended(PLAYER, "mastery:vex")), listOf(3, 15))

        // When
        val actual = swinging(theFighter(aDeafness(), vexing(PLAYER)), aGoblin(), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter that misses spends the vex too`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS), ended(PLAYER, "mastery:vex")), listOf(3, 2))

        // When
        val actual = swinging(theFighter(vexing(PLAYER)), aGoblin(), 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter asked whether to reroll a miss has not spent the vex yet`() {
        // Given
        val fight = anArena(theFighter(vexing(PLAYER), heroicInspiration = true) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS)) to "dnd5.5e:inspiration:player"

        // When
        val result = TACTIC_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(3, 2)))
        val actual = result.events to when (val asked = result.next.single()) {
            is Next.Ask -> asked.decision.id
            is Next.Run -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter both vexing and sapped rolls one d20 and spends both, in the order they came`() {
        // Given
        val expected = Attacked(
            listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS), ended(PLAYER, "mastery:vex"), ended(PLAYER, "mastery:sap")),
            listOf(3),
        )

        // When
        val actual = swinging(theFighter(vexing(PLAYER), sappedBy(GOBLIN)), aGoblin(), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter at a helped goblin spends its vex before the goblin's opening`() {
        // Given
        val expected = Attacked(
            listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT), ended(PLAYER, "mastery:vex"), ended(GOBLIN, "tactic:help", ALLY)),
            listOf(3, 15),
        )

        // When
        val actual = swinging(theFighter(vexing(PLAYER)), aGoblin(effects = listOf(openedBy(ALLY))), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping a miss spends the fighter's vex`() {
        // Given
        val expected = listOf(ended(PLAYER, "mastery:vex"))

        // When
        val actual = keeping(theFighter(vexing(PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping a miss spends the goblin's opening`() {
        // Given
        val expected = listOf(ended(GOBLIN, "tactic:help", ALLY))

        // When
        val actual = keeping(theFighter(), aGoblin(effects = listOf(openedBy(ALLY))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping a miss does not give a hidden fighter away`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = keeping(theFighter(*hiding(PLAYER).toTypedArray()))

        // Then
        assertEquals(expected, actual)
    }
}
