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
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.conditionFrom
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The Champion's Remarkable Athlete at Fighter level 3: Advantage on Initiative and on Athletics checks. The fighter's
// Athletics is +5 and its Initiative +3; each goblin on the road adds +2 to its Initiative.

private val PLAYER = ActorId.PLAYER

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

private fun theFighter(build: CharacterBuild = A_LEVEL_THREE_FIGHTER, vararg conditions: Condition): DndState =
    aRunAs(SRD_FIGHTER).withPlayer { it.copy(build = build, effects = conditions.map(::conditionFrom)) }

/** What [check] came to in [state] on dice showing [faces] in turn, and the faces left unrolled. */
private data class Made(val outcome: Outcomes.Key, val events: List<Occurrence<DndEvent>>, val left: List<Int>)

private fun made(state: DndState, check: DndCheck, vararg faces: Int): Made {
    val dice = ScriptedDice(faces.toList())
    val result = THE_RULES.resolveCheck(check, state, dice)
    return Made(result.outcome, result.events, dice.left)
}

/** The order the roadside fight begins in from [state] on d20s showing [faces] in turn, and the faces left unrolled. */
private fun initiativeOn(state: DndState, vararg faces: Int): Pair<List<ActorId>?, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val begun = state.after(THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, state, dice).events)
    return begun.combat?.order to dice.left
}

class RemarkableAthleteTest {
    @Test
    fun `the champion's athletics check keeps the higher of two d20s, the higher rolled second`() {
        // Given
        val expected = Made(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 15, total = 20, setAside = 3)), emptyList())

        // When
        val actual = made(theFighter(), ATHLETICS_TO_FORCE_THE_DOOR, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's athletics check keeps the higher of two d20s, the higher rolled first`() {
        // Given
        val expected = Made(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 15, total = 20, setAside = 3)), emptyList())

        // When
        val actual = made(theFighter(), ATHLETICS_TO_FORCE_THE_DOOR, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned champion's athletics check rolls one d20, its advantage cancelled`() {
        // Given: the 3 fails, and Tactical Mind's d10 of 1 still leaves it short
        val expected = Made(FAILURE, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 3, total = 9), GM_OPPORTUNITY), emptyList())

        // When
        val actual = made(theFighter(A_LEVEL_THREE_FIGHTER, Condition.Poisoned), ATHLETICS_TO_FORCE_THE_DOOR, 3, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's acrobatics check has no advantage`() {
        // Given
        val acrobatics = DndCheck.OfSkill(Skill.Acrobatics, Dc.of(13))
        val expected = Made(FAILURE, listOf(rolled(acrobatics, natural = 3, total = 5), GM_OPPORTUNITY), emptyList())

        // When
        val actual = made(theFighter(), acrobatics, 3, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion's plain strength check has no advantage`() {
        // Given
        val strength = DndCheck.OfAbility(Ability.Strength, Dc.of(13))
        val expected = Made(FAILURE, listOf(rolled(strength, natural = 3, total = 7), GM_OPPORTUNITY), emptyList())

        // When
        val actual = made(theFighter(), strength, 3, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two fighter's athletics check has no advantage`() {
        // Given
        val expected = Made(FAILURE, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 3, total = 9), GM_OPPORTUNITY), emptyList())

        // When
        val actual = made(theFighter(A_LEVEL_TWO_FIGHTER), ATHLETICS_TO_FORCE_THE_DOOR, 3, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion rolls initiative with advantage, keeping the higher rolled second`() {
        // Given
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to emptyList<Int>()

        // When
        val actual = initiativeOn(theFighter(), 2, 18, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion rolls initiative with advantage, keeping the higher rolled first`() {
        // Given
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to emptyList<Int>()

        // When
        val actual = initiativeOn(theFighter(), 18, 2, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two fighter rolls one d20 for initiative`() {
        // Given
        val expected = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to emptyList<Int>()

        // When
        val actual = initiativeOn(theFighter(A_LEVEL_TWO_FIGHTER), 2, 18, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the champion escapes a grapple with athletics at advantage`() {
        // Given: the goblin's grapple against DC 9; the higher d20 makes it, so no d10 is rolled
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN))).copy(build = A_LEVEL_THREE_FIGHTER)
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val escaping = TurnChoice.Escape(GOBLIN, ActiveEffect.Source.of("tactic:grapple"), Dc.of(9), present = true)
        val dice = ScriptedDice(listOf(3, 4, 9))
        val expected = rolled(ESCAPED_WITH_ATHLETICS, natural = 4, total = 9, dc = 9, setAside = 3) to listOf(9)

        // When
        val actual = TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, escaping), fight, dice).events[1] to dice.left

        // Then
        assertEquals(expected, actual)
    }
}

