package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Searching: the action is spent, then one Wisdom (Perception) check against the lowest Stealth total among the foes
// that hid; each foe whose total it reaches is found, in the fight's order, and its Hide's effects end. Either way the
// searcher is done with it, as with an attack. The searcher on 5,5 and the goblins from 20,20 on, on d20s showing the
// faces given. The fighter adds +3 to Perception, the cleric +5, a goblin warrior its Wisdom's -1.

private val PLAYER = ActorId.PLAYER
private val HIDE = ActiveEffect.Source.of("tactic:hide")

private fun done(by: ActorId) = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(by)))

private fun aGoblinHiddenAt(stealth: Int, id: ActorId = GOBLIN) = aGoblin(id, effects = hiding(id, stealth))

/** The [searcher] on 5,5 facing [foes] from 20,20 along the diagonal. */
private fun facing(vararg foes: Actor, searcher: Actor = thePlayer(SRD_FIGHTER)) =
    anArena(searcher to Square(5, 5), *foes.mapIndexed { place, foe -> foe to Square(20 + place, 20 + place) }.toTypedArray())

private fun DndState.searchedBy(searcher: ActorId, vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(searcher, TurnChoice.Search), this, ScriptedDice(faces.toList()))
        .let { it.events to it.next }

private fun spentAction(by: ActorId) = Occurrence.Own(DndEvent.BudgetSpent(by, Actor.Budget.Part.Action))

private fun perception(by: ActorId, natural: Int, total: Int, dc: Int, setAside: Int? = null) =
    Occurrence.Own(DndEvent.RollReported(by, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), WITH_PERCEPTION), setAside?.let(::face)))

private val WITH_PERCEPTION = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Perception)

private fun found(foe: ActorId) = Occurrence.Own(DndEvent.EffectEnded(foe, HIDE, null))

class SearchTakenTest {
    @Test
    fun `the fighter meeting the goblin's stealth total finds it`() {
        // Given
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 14, 17, 17), found(GOBLIN)) to done(PLAYER)

        // When
        val actual = facing(aGoblinHiddenAt(17)).searchedBy(PLAYER, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter falling short leaves the goblin hidden, its action spent all the same`() {
        // Given
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 13, 16, 17)) to done(PLAYER)

        // When
        val actual = facing(aGoblinHiddenAt(17)).searchedBy(PLAYER, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the check is against the lowest total when it comes first, and finds only the goblins it reaches`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(17, GOBLIN), aGoblinHiddenAt(21, GOBLIN_2))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 16, 19, 17), found(GOBLIN)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 16)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the check is against the lowest total when it comes last`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(21, GOBLIN), aGoblinHiddenAt(17, GOBLIN_2))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 16, 19, 17), found(GOBLIN_2)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 16)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a high enough check finds every goblin that hid, in the fight's order`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(21, GOBLIN), aGoblinHiddenAt(17, GOBLIN_2))
        val expected =
            listOf(spentAction(PLAYER), perception(PLAYER, 20, 23, 17), found(GOBLIN), found(GOBLIN_2)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lowest of three totals first sets the dc`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(18, GOBLIN), aGoblinHiddenAt(20, GOBLIN_2), aGoblinHiddenAt(19, GOBLIN_3))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 17, 20, 18)) +
            listOf(found(GOBLIN), found(GOBLIN_2), found(GOBLIN_3)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lowest of three totals in the middle sets the dc, and the highest stays hidden`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(20, GOBLIN), aGoblinHiddenAt(18, GOBLIN_2), aGoblinHiddenAt(21, GOBLIN_3))
        val expected =
            listOf(spentAction(PLAYER), perception(PLAYER, 17, 20, 18), found(GOBLIN), found(GOBLIN_2)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the lowest of three totals last sets the dc`() {
        // Given
        val goblins = listOf(aGoblinHiddenAt(20, GOBLIN), aGoblinHiddenAt(19, GOBLIN_2), aGoblinHiddenAt(18, GOBLIN_3))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 17, 20, 18)) +
            listOf(found(GOBLIN), found(GOBLIN_2), found(GOBLIN_3)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the one goblin that hid among three sets the dc with its own total`() {
        // Given
        val goblins = listOf(aGoblin(GOBLIN), aGoblinHiddenAt(16, GOBLIN_2), aGoblin(GOBLIN_3))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 15, 18, 16), found(GOBLIN_2)) to done(PLAYER)

        // When
        val actual = facing(*goblins.toTypedArray()).searchedBy(PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that hid is neither the dc nor found`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly().copy(effects = hiding(ALLY, 15)) to Square(6, 6),
            aGoblinHiddenAt(17) to Square(20, 20),
        )
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 14, 17, 17), found(GOBLIN)) to done(PLAYER)

        // When
        val actual = fight.searchedBy(PLAYER, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a helped fighter searches with advantage, which ends the help`() {
        // Given
        val helped = thePlayer(SRD_FIGHTER, effects = listOf(helpedWithChecksBy(ALLY)))
        val expected = listOf(
            spentAction(PLAYER), perception(PLAYER, 14, 17, 17, setAside = 3),
            Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:help"), null)), found(GOBLIN),
        ) to done(PLAYER)

        // When
        val actual = facing(aGoblinHiddenAt(17), searcher = helped).searchedBy(PLAYER, 3, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned fighter searches with disadvantage`() {
        // Given
        val poisoned = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 9, 12, 17, setAside = 18)) to done(PLAYER)

        // When
        val actual = facing(aGoblinHiddenAt(17), searcher = poisoned).searchedBy(PLAYER, 18, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric adds its wisdom and proficiency to perception`() {
        // Given
        val expected = listOf(spentAction(PLAYER), perception(PLAYER, 12, 17, 17), found(GOBLIN)) to done(PLAYER)

        // When
        val actual = facing(aGoblinHiddenAt(17), searcher = thePlayer(SRD_CLERIC)).searchedBy(PLAYER, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin finds the rogue with its wisdom's modifier alone`() {
        // Given
        val fight = anArena(aGoblin() to Square(20, 20), thePlayer(SRD_ROGUE, effects = hiding(PLAYER, 19)) to Square(5, 5))
        val expected = listOf(spentAction(GOBLIN), perception(GOBLIN, 20, 19, 19), found(PLAYER)) to done(GOBLIN)

        // When
        val actual = fight.searchedBy(GOBLIN, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one short of the rogue's total leaves it hidden`() {
        // Given
        val fight = anArena(aGoblin() to Square(20, 20), thePlayer(SRD_ROGUE, effects = hiding(PLAYER, 19)) to Square(5, 5))
        val expected = listOf(spentAction(GOBLIN), perception(GOBLIN, 19, 18, 19)) to done(GOBLIN)

        // When
        val actual = fight.searchedBy(GOBLIN, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with a level of exhaustion falls short where it would have found the rogue`() {
        // Given
        val fight = anArena(
            aGoblin(exhaustion = 1) to Square(20, 20), thePlayer(SRD_ROGUE, effects = hiding(PLAYER, 19)) to Square(5, 5),
        )
        val expected = listOf(spentAction(GOBLIN), perception(GOBLIN, 20, 17, 19)) to done(GOBLIN)

        // When
        val actual = fight.searchedBy(GOBLIN, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin found keeps its other effects but is neither invisible nor hidden`() {
        // Given
        val prone = given(Condition.Prone, by = PLAYER)
        val fight = facing(aGoblin(effects = hiding(GOBLIN, 17) + prone))
        val expected = listOf(prone) to null

        // When
        val after = fight.after(fight.searchedBy(PLAYER, 14).first)
        val actual = after.actors.getValue(GOBLIN).let { it.effects to it.hiddenAt }

        // Then
        assertEquals(expected, actual)
    }
}
