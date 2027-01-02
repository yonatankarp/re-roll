package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Surprise: the story catches one side unaware in the party's next fight, and that side rolls Initiative with
// Disadvantage. The roadside fight on d20s showing the faces given in turn: the player rolls first, then the two
// goblins (Initiative +2 each). The fighter adds +3, the wizard +4.

private val PLAYER = ActorId.PLAYER

/** [this] run once the story has caught [caught] unaware. */
private fun DndState.surprising(caught: Actor.Side) =
    after(THE_RULES.applyEffect(DndEffect.Surprise(caught), this, noDice()).events)

/** The roadside fight begun from [this] run on d20s showing [faces]: the state after, and the d20s it took. */
private fun DndState.begun(vararg faces: Int): Pair<DndState, List<Dice.Roll>> {
    val dice = ScriptedDice(faces.toList())
    val begun = after(THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, this, dice).events)
    return begun to faces.take(faces.size - dice.left.size).map(::d20)
}

/** The order the roadside fight begins in from [this] run on d20s showing [faces], and the d20s it took. */
private fun DndState.initiative(vararg faces: Int): Pair<List<ActorId>?, List<Dice.Roll>> =
    begun(*faces).let { (state, rolls) -> state.combat?.order to rolls }

private fun theFighter(vararg conditions: Condition) =
    aRunAs(SRD_FIGHTER).withPlayer { it.copy(effects = conditions.map(::conditioned)) }

private val THE_FACES = intArrayOf(15, 4, 12, 9, 7, 3)

private val THE_WIZARDS_FACES = intArrayOf(3, 18, 2, 11, 6, 5)

class SurpriseTest {
    @Test
    fun `the story catching a side unaware sets the surprise for the next fight`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.SurpriseSet(Actor.Side.Enemy)))

        // When
        val actual = THE_RULES.applyEffect(DndEffect.Surprise(Actor.Side.Enemy), theFighter(), noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party caught unaware rolls initiative with disadvantage`() {
        // Given: the fighter keeps 4 of 15 and 4; the goblins roll 12 and 9
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = theFighter().surprising(Actor.Side.Party).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `goblins caught unaware roll initiative with disadvantage`() {
        // Given: the fighter rolls 15; the goblins keep 4 of 4 and 12, and 7 of 9 and 7
        val expected =
            listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12), d20(9), d20(7))

        // When
        val actual = theFighter().surprising(Actor.Side.Enemy).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter caught unaware rolls one d20, its advantage and disadvantage cancelling`() {
        // Given
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = theFighter(Condition.Invisible).surprising(Actor.Side.Party).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter outlined rolls one d20, as being invisible does nothing for it`() {
        // Given
        val outlined = aRunAs(SRD_FIGHTER).withPlayer { it.copy(effects = outlinedBy() + conditioned(Condition.Invisible)) }
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = outlined.initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned fighter caught unaware still rolls two d20s and keeps the lower`() {
        // Given
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = theFighter(Condition.Stunned).surprising(Actor.Side.Party).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned fighter keeps the lower d20 though only the goblins are caught unaware`() {
        // Given: the fighter keeps 4 of 15 and 4; the goblins keep 9 of 12 and 9, and 3 of 7 and 3
        val expected = listOf(ROADSIDE_GOBLIN_1, PLAYER, ROADSIDE_GOBLIN_2) to
            listOf(d20(15), d20(4), d20(12), d20(9), d20(7), d20(3))

        // When
        val actual = theFighter(Condition.Stunned).surprising(Actor.Side.Enemy).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter keeps the higher d20 while the goblins caught unaware keep the lower`() {
        // Given: the fighter keeps 15 of 15 and 4; the goblins keep 9 of 12 and 9, and 3 of 7 and 3
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2) to
            listOf(d20(15), d20(4), d20(12), d20(9), d20(7), d20(3))

        // When
        val actual = theFighter(Condition.Invisible).surprising(Actor.Side.Enemy).initiative(*THE_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard rolls one d20 when the goblins are caught unaware`() {
        // Given: the wizard's 3 makes 7; the goblins keep 2 of 18 and 2, and 6 of 11 and 6
        val wizard = aRunAs(SRD_WIZARD).surprising(Actor.Side.Enemy)
        val expected = listOf(ROADSIDE_GOBLIN_2, PLAYER, ROADSIDE_GOBLIN_1) to
            listOf(d20(3), d20(18), d20(2), d20(11), d20(6))

        // When
        val actual = wizard.initiative(*THE_WIZARDS_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard caught unaware rolls two d20s while the goblins roll one each`() {
        // Given: the wizard keeps 3 of 3 and 18; the goblins roll 2 and 11
        val wizard = aRunAs(SRD_WIZARD).surprising(Actor.Side.Party)
        val expected = listOf(ROADSIDE_GOBLIN_2, PLAYER, ROADSIDE_GOBLIN_1) to
            listOf(d20(3), d20(18), d20(2), d20(11))

        // When
        val actual = wizard.initiative(*THE_WIZARDS_FACES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the surprise is spent once the fight begins`() {
        // Given
        val expected = null

        // When
        val actual = theFighter().surprising(Actor.Side.Party).begun(*THE_FACES).first.surprise

        // Then
        assertEquals(expected, actual)
    }
}
