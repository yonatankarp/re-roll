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

// An effect on a creature's next attack, as Sap's, or the attacker's Vex on its target: the attack roll has Disadvantage
// or Advantage, and the roll ends every such effect on the attacker, in the order they came, hit or miss, before ending
// the target's openings, the Vex among them in the order they came on the target; though not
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
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS, setAside = 18), ended(GOBLIN, "mastery:sap")), listOf(18, 3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sapped goblin that hits still spends the sap`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(sappedBy(PLAYER))) to Square(5, 4), theFighter() to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 16, 20, PLAYER, 19, A_HIT, setAside = 18), ended(GOBLIN, "mastery:sap")), listOf(18, 16))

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
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 3, 7, PLAYER, 19, A_MISS, setAside = 18), ended(GOBLIN, "mastery:sap")), listOf(18, 3))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter attacks the goblin it vexed with advantage, which ends the vex`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), ended(GOBLIN, "mastery:vex", PLAYER)), listOf(3, 15))

        // When
        val actual = swinging(theFighter(), aGoblin(effects = listOf(vexing(PLAYER))), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin vexed after another effect still gives the fighter advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), ended(GOBLIN, "mastery:vex", PLAYER)), listOf(3, 15))

        // When
        val actual = swinging(theFighter(), aGoblin(effects = listOf(aDeafness(), vexing(PLAYER))), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that misses the goblin it vexed spends the vex too`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 2), ended(GOBLIN, "mastery:vex", PLAYER)), listOf(3, 2))

        // When
        val actual = swinging(theFighter(), aGoblin(effects = listOf(vexing(PLAYER))), 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexing fighter asked whether to reroll a miss has not spent the vex yet`() {
        // Given
        val fight = anArena(
            theFighter(heroicInspiration = true) to Square(5, 5), aGoblin(effects = listOf(vexing(PLAYER))) to Square(5, 4),
        )
        val expected = listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 2)) to "dnd5.5e:inspiration:player"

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
    fun `a sapped fighter at the goblin it vexed rolls one d20 and spends its sap, then the vex`() {
        // Given
        val expected = Attacked(
            listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS), ended(PLAYER, "mastery:sap"), ended(GOBLIN, "mastery:vex", PLAYER)),
            listOf(3),
        )

        // When
        val actual = swinging(theFighter(sappedBy(GOBLIN)), aGoblin(effects = listOf(vexing(PLAYER))), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at a goblin it vexed and then was helped against spends the vex, then the help`() {
        // Given
        val expected = Attacked(
            listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), ended(GOBLIN, "mastery:vex", PLAYER), ended(GOBLIN, "tactic:help", ALLY)),
            listOf(3, 15),
        )

        // When
        val actual = swinging(theFighter(), aGoblin(effects = listOf(vexing(PLAYER), openedBy(ALLY))), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack at the goblin the fighter vexed has advantage and spends the vex`() {
        // Given
        val fight = anArena(theFighter() to Square(5, 5), aGoblin(effects = listOf(vexing(PLAYER))) to Square(5, 4))
        val dice = ScriptedDice(listOf(3, 15))
        val expected = Attacked(
            listOf(
                Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction)),
                reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3),
                ended(GOBLIN, "mastery:vex", PLAYER),
            ),
            listOf(3, 15),
        )

        // When
        val result = ARENA_RULES.runFrame(
            DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN, opportunity = true, provokedFrom = Square(5, 4)), fight, dice,
        )
        val actual = Attacked(result.events, listOf(3, 15).take(2 - dice.left.size))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a downed goblin it vexed goes to another goblin and spends that one's opening, not the vex`() {
        // Given
        val fight = anArena(
            theFighter() to Square(5, 5),
            aGoblin(effects = listOf(vexing(PLAYER)), hp = 0) to Square(5, 4),
            aGoblin(GOBLIN_2, effects = listOf(openedBy(ALLY))) to Square(6, 4),
        )
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN_2, 15, A_HIT, setAside = 3), ended(GOBLIN_2, "tactic:help", ALLY)), listOf(3, 15))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping a miss spends the fighter's vex`() {
        // Given
        val expected = listOf(ended(GOBLIN, "mastery:vex", PLAYER))

        // When
        val actual = keeping(theFighter(), aGoblin(effects = listOf(vexing(PLAYER))))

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
