package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A level two Fighter's Tactical Mind: a failed check gets 1d10 more for a use of Second Wind, when a 10 could make it,
// and the use is kept when the check still fails. The fighter's Perception is +3, here against DC 15.

private val PERCEPTION_AT_15 = DndCheck.OfSkill(Skill.Perception, Dc.of(15))

private val A_USE_SPENT = Occurrence.Own(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.of("second-wind"), 1))

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

/** The fighter pregen playing [build], having spent [spent], before its scenes. */
private fun theFighter(build: CharacterBuild = A_LEVEL_TWO_FIGHTER, spent: Actor.Spent = Actor.Spent.Nothing): DndState =
    aRunAs(SRD_FIGHTER).withPlayer { it.copy(build = build, spent = spent) }

/** What [check] came to in [state] on dice showing [faces] in turn, and the faces left unrolled. */
private data class Rescued(val outcome: Outcomes.Key, val events: List<Occurrence<DndEvent>>, val left: List<Int>)

private fun rescued(state: DndState, check: DndCheck, vararg faces: Int): Rescued {
    val dice = ScriptedDice(faces.toList())
    val result = THE_RULES.resolveCheck(check, state, dice)
    return Rescued(result.outcome, result.events, dice.left)
}

class TacticalMindTest {
    @Test
    fun `a failed check gets the d10 added and spends a use of second wind when it now succeeds`() {
        // Given
        val expected = Rescued(SUCCESS, listOf(A_USE_SPENT, rolled(PERCEPTION_AT_15, natural = 5, total = 17)), emptyList())

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 5, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check the d10 brings just to the dc succeeds`() {
        // Given
        val expected = Rescued(SUCCESS, listOf(A_USE_SPENT, rolled(PERCEPTION_AT_15, natural = 5, total = 15)), emptyList())

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 5, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that still fails keeps the d10 in its total and the use of second wind`() {
        // Given
        val expected = Rescued(FAILURE, listOf(rolled(PERCEPTION_AT_15, natural = 5, total = 11), GM_OPPORTUNITY), emptyList())

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no d10 is rolled for a check a 10 could not make`() {
        // Given
        val expected = Rescued(FAILURE, listOf(rolled(PERCEPTION_AT_15, natural = 1, total = 4), GM_OPPORTUNITY), listOf(10))

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 1, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the d10 is rolled for a check a 10 would just make`() {
        // Given
        val expected = Rescued(SUCCESS, listOf(A_USE_SPENT, rolled(PERCEPTION_AT_15, natural = 2, total = 15)), emptyList())

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 2, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that succeeds rolls no d10`() {
        // Given
        val expected = Rescued(SUCCESS, listOf(rolled(PERCEPTION_AT_15, natural = 12, total = 15)), listOf(10))

        // When
        val actual = rescued(theFighter(), PERCEPTION_AT_15, 12, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses of second wind spent a failed check stays failed`() {
        // Given
        val spent = usesSpent("second-wind" to 2)
        val expected = Rescued(FAILURE, listOf(rolled(PERCEPTION_AT_15, natural = 5, total = 8), GM_OPPORTUNITY), listOf(9))

        // When
        val actual = rescued(theFighter(spent = spent), PERCEPTION_AT_15, 5, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use of second wind left a failed check is still rescued`() {
        // Given
        val spent = usesSpent("second-wind" to 1)
        val expected = Rescued(SUCCESS, listOf(A_USE_SPENT, rolled(PERCEPTION_AT_15, natural = 5, total = 17)), emptyList())

        // When
        val actual = rescued(theFighter(spent = spent), PERCEPTION_AT_15, 5, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level one fighter has no tactical mind`() {
        // Given
        val levelOne = aRunAs(SRD_FIGHTER)
        val expected = Rescued(FAILURE, listOf(rolled(PERCEPTION_AT_15, natural = 5, total = 8), GM_OPPORTUNITY), listOf(9))

        // When
        val actual = rescued(levelOne, PERCEPTION_AT_15, 5, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain strength check is rescued too`() {
        // Given
        val strength = DndCheck.OfAbility(Ability.Strength, Dc.of(12))
        val expected = Rescued(SUCCESS, listOf(A_USE_SPENT, rolled(strength, natural = 3, total = 12)), emptyList())

        // When
        val actual = rescued(theFighter(), strength, 3, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check in a fight is rescued, the use spent before the roll is reported`() {
        // Given: the fighter hides from a blinded goblin, its Stealth in chain mail at Disadvantage, keeping 4 of 4 and 6
        val hider = thePlayer(SRD_FIGHTER).copy(build = A_LEVEL_TWO_FIGHTER)
        val blinded = aGoblin(effects = listOf(given(Condition.Blinded, by = ActorId.PLAYER)))
        val fight = anArena(hider to Square(5, 5), blinded to Square(5, 4))
        val hiding = DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Hide(TurnChoice.Spending.Action))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), A_USE_SPENT,
            rolled(DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth), natural = 4, total = 15, dc = 15),
        )

        // When
        val actual = TACTIC_RULES.runFrame(hiding, fight, ScriptedDice(listOf(4, 6, 10))).events.take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping a grapple is rescued`() {
        // Given: the goblin's grapple is escaped with Athletics (+5) against DC 9
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN))).copy(build = A_LEVEL_TWO_FIGHTER)
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val escaping = TurnChoice.Escape(GOBLIN, ActiveEffect.Source.of("tactic:grapple"), Dc.of(9), present = true)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), A_USE_SPENT,
            rolled(ESCAPED_WITH_ATHLETICS, natural = 3, total = 17, dc = 9),
        )

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.TakeAction(ActorId.PLAYER, escaping), fight, ScriptedDice(listOf(3, 9)))
            .events.take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising a dying ally is rescued`() {
        // Given: the fighter's Medicine is +1, against DC 10
        val helper = thePlayer(SRD_FIGHTER).copy(build = A_LEVEL_TWO_FIGHTER)
        val fight = anArena(helper to Square(5, 5), anAlly(hp = 0) to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), A_USE_SPENT,
            rolled(DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Medicine), natural = 2, total = 11, dc = 10),
        )

        // When
        val actual = TACTIC_RULES.runFrame(
            DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Stabilise(ALLY)), fight, ScriptedDice(listOf(2, 8)),
        ).events.take(3)

        // Then
        assertEquals(expected, actual)
    }
}
