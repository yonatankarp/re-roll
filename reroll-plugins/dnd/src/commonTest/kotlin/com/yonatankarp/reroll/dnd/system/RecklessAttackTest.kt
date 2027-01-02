package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Reckless Attack, decided before the first attack roll of the barbarian's turn: from that roll until its next turn
// starts, its attack rolls with Strength have Advantage, and so do attack rolls against it. Its longsword adds 5
// (Strength 17, proficiency 2), its shortbow 3 (Dexterity 13); the goblin's Armor Class is 15 and its Scimitar adds 4
// against the barbarian's 15 in scale mail.

private val PLAYER = ActorId.PLAYER

/** The d20s [attacker]'s attack with [action] rolls at [target] in [fight]: two under Advantage or Disadvantage, else one. */
private fun rolledIn(fight: DndState, attacker: ActorId, action: KnownAction.Id, target: ActorId) =
    attacked(fight, attacker, action, target, 2, 3).rolls

class RecklessAttackTest {
    @Test
    fun `a level two barbarian may decide to attack recklessly before its first attack roll`() {
        // Given
        val expected = listOf("feature:srd52:feature/rage:0|player", RECKLESS_OPTION)

        // When
        val actual = featuresOffered(aGoblinBesideTheRecklessBarbarian())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that spent its bonus action alone may still decide to attack recklessly`() {
        // Given
        val expected = listOf(RECKLESS_OPTION)

        // When
        val actual = featuresOffered(aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(budget = BONUS_ACTION_SPENT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with its bonus action alone left may still decide to attack recklessly`() {
        // Given
        val expected = true

        // When
        val actual = RECKLESS_OPTION in featuresOffered(aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(budget = ACTION_SPENT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with nothing left to attack with is not asked`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = featuresOffered(aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(budget = ACTION_AND_BONUS_ACTION_SPENT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that decided once this turn is not asked again`() {
        // Given
        val expected = listOf("feature:srd52:feature/rage:0|player")

        // When
        val actual = featuresOffered(aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that made an attack roll this turn may no longer decide`() {
        // Given
        val expected = listOf("feature:srd52:feature/rage:0|player")

        // When
        val actual = featuresOffered(aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(FIRST_ATTACK_ROLLED)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `deciding costs nothing and leaves only its mark`() {
        // Given
        val expected = listOf(marked(RECKLESS)) to listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val actual = aGoblinBesideTheRecklessBarbarian().running(DndFrame.TakeAction(PLAYER, ATTACKING_RECKLESSLY)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `deciding does not give a hidden barbarian away`() {
        // Given
        val hidden = aRecklessBarbarian().let { it.copy(effects = it.effects + hiding(PLAYER)) }
        val expected = listOf(marked(RECKLESS))

        // When
        val actual = aGoblinBesideTheRecklessBarbarian(hidden).running(DndFrame.TakeAction(PLAYER, ATTACKING_RECKLESSLY)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the deciding strength attack rolls with advantage and is marked as the first`() {
        // Given: 4 and 12 on the two d20s, 12 kept, plus 5 against the goblin's Armor Class of 15
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS))
        val expected = Attacked(
            listOf(marked(FIRST_ATTACK_ROLLED), reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT, setAside = 4)),
            listOf(4, 12),
        )

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 4, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a first attack made without deciding rolls one d20 and is marked all the same`() {
        // Given
        val expected = Attacked(
            listOf(marked(FIRST_ATTACK_ROLLED), reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS)), listOf(4),
        )

        // When
        val actual = attacked(aGoblinBesideTheRecklessBarbarian(), PLAYER, LONGSWORD, GOBLIN, 4, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later attack of the turn is not marked again`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS, FIRST_ATTACK_ROLLED))
        val expected = listOf(reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT, setAside = 4))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 4, 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian without the feature marks no attack roll`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS))

        // When
        val actual = attacked(aGoblinBesideTheBarbarian(), PLAYER, LONGSWORD, GOBLIN, 4, 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reckless barbarian's dexterity attack has no advantage`() {
        // Given: the goblin stands out of its reach, so the shortbow has no Disadvantage either
        val fight = anArena(aRecklessBarbarian(RECKLESS) to Square(5, 5), aGoblin(hp = 30) to Square(5, 15))
        val expected = listOf(2)

        // When
        val actual = rolledIn(fight, PLAYER, SHORTBOW, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reckless barbarian's unarmed strike has advantage`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS))
        val expected = listOf(2, 3)

        // When
        val actual = rolledIn(fight, PLAYER, KnownAction.Id.UnarmedStrike, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger a reckless barbarian throws by its strength has advantage`() {
        // Given: the goblin 15 feet off, since a throw with a foe beside the thrower has Disadvantage
        val barbarian = aRecklessBarbarian(RECKLESS).copy(inventory = Actor.Inventory(listOf(srdItem("dagger")), emptyList()))
        val fight = anArena(barbarian to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = listOf(2, 3)

        // When
        val actual = rolledIn(fight, PLAYER, THROWN_DAGGER, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a barbarian that attacked recklessly has advantage`() {
        // Given: 2 and 9 on the two d20s, 9 kept, plus 4 against the barbarian's Armor Class of 15
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS, FIRST_ATTACK_ROLLED)).onTurnOf(GOBLIN)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 9, 13, PLAYER, 15, A_MISS, setAside = 2))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 2, 9).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a barbarian that decided and has not attacked yet has no advantage`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS))
        val expected = listOf(2)

        // When
        val actual = rolledIn(fight, GOBLIN, SCIMITAR, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a barbarian that attacked without deciding has no advantage`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(FIRST_ATTACK_ROLLED)).onTurnOf(GOBLIN)
        val expected = listOf(2)

        // When
        val actual = rolledIn(fight, GOBLIN, SCIMITAR, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that attacked recklessly keeps its advantage on another's turn`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS, FIRST_ATTACK_ROLLED)).onTurnOf(GOBLIN)
        val expected = listOf(2, 3)

        // When
        val actual = rolledIn(fight, PLAYER, LONGSWORD, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that decided and never attacked has no advantage on another's turn`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS)).onTurnOf(GOBLIN)
        val expected = listOf(2)

        // When
        val actual = rolledIn(fight, PLAYER, LONGSWORD, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll on another's turn leaves the next turn's first roll to decide on`() {
        // Given
        val fight = aGoblinBesideTheRecklessBarbarian().onTurnOf(GOBLIN)
        val expected = listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 4, 12).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `recklessness is over as the barbarian's next turn starts`() {
        // Given
        val reckless = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS, FIRST_ATTACK_ROLLED)).onTurnOf(GOBLIN)
        val expected = listOf(2)

        // When
        val actual = rolledIn(reckless.after(listOf(Occurrence.Own(DndEvent.TurnAdvanced))), GOBLIN, SCIMITAR, PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
