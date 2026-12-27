package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action at one foe (the saver, SaverFixture): its damage rolled once, then the foe's save against
// the DC printed, a failure taking all of it and a success half of it, rounded down, or none. The saver on 5,1, its
// turn, and the fighter 20 feet south on 5,5 unless a test puts it elsewhere.

private val SAVER = ActorId("saver")
private val PLAYER = ActorId.PLAYER
private val LASH = Option.Id("monster:1|player")
private val SPARK = Option.Id("monster:2|player")
private val SPARKS_USE = Actor.Resource.of(THE_SPARKS_USE.name)

private fun theSaver(sparkSpent: Boolean = false, budget: Actor.Budget = Actor.Budget.Whole, statBlock: ContentId = A_SAVER) =
    fighter(SAVER, Actor.Side.Enemy, hp = 30, statBlock = statBlock, budget = budget).copy(spent = if (sparkSpent) Actor.Spent(mapOf(SPARKS_USE to 1)) else Actor.Spent.Nothing)

private fun theSaverFacing(
    fighter: Actor = thePlayer(SRD_FIGHTER),
    at: Square = Square(5, 5),
    sparkSpent: Boolean = false,
    ground: com.yonatankarp.reroll.dnd.grid.ground.Terrain = openGround(30, 30),
    statBlock: ContentId = A_SAVER,
): DndState = anArena(theSaver(sparkSpent, statBlock = statBlock) to Square(5, 1), fighter to at, terrain = ground)

// The events of the saver's [answer], on dice showing [faces].
private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events

// The saver's choices against the player, by their answers.
private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun theFightersBonus(ability: Ability) = thePlayer(SRD_FIGHTER).saveBonus(ability, ARENA_RULEBOOK)

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private val THE_ACTION_SPENT = own(DndEvent.BudgetSpent(SAVER, Actor.Budget.Part.Action))

class MonsterSaveActionTest {
    @Test
    fun `a legendary saver's lash that the fighter fails spends none of the saver's legendary resistance`() {
        // Given
        val wisdom = theFightersBonus(Ability.Wisdom)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Wisdom, 13, 2, 2 + wisdom)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Psychic)),
        ) to 3

        // When
        val fight = theSaverFacing(statBlock = A_LEGENDARY_SAVER)
        val events = fight.answering(LASH, 3, 4, 2)
        val actual = events to fight.after(events).actors.getValue(SAVER).legendaryResistanceLeft(ARENA_RULEBOOK, null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save takes all the damage rolled`() {
        // Given
        val wisdom = theFightersBonus(Ability.Wisdom)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Wisdom, 13, 2, 2 + wisdom)),
            own(DndEvent.Damaged(PLAYER, 7, false, false, DamageType.Psychic)),
        )

        // When
        val actual = theSaverFacing().answering(LASH, 3, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a successful save takes half the damage, rounded down`() {
        // Given
        val wisdom = theFightersBonus(Ability.Wisdom)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(aSave(PLAYER, Ability.Wisdom, 13, 20, 20 + wisdom)),
            own(DndEvent.Damaged(PLAYER, 3, false, false, DamageType.Psychic)),
        )

        // When
        val actual = theSaverFacing().answering(LASH, 3, 4, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a successful save against an action printing none on a success takes no damage, its use spent`() {
        // Given
        val dexterity = theFightersBonus(Ability.Dexterity)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(DndEvent.ResourceSpent(SAVER, SPARKS_USE, 1)),
            own(aSave(PLAYER, Ability.Dexterity, 15, 20, 20 + dexterity)),
        )

        // When
        val actual = theSaverFacing().answering(SPARK, 2, 3, 4, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save takes each type of damage printed, each rolled once`() {
        // Given
        val dexterity = theFightersBonus(Ability.Dexterity)
        val expected = listOf(
            THE_ACTION_SPENT,
            own(DndEvent.ResourceSpent(SAVER, SPARKS_USE, 1)),
            own(aSave(PLAYER, Ability.Dexterity, 15, 1, 1 + dexterity)),
            own(DndEvent.Damaged(PLAYER, 5, false, false, DamageType.Lightning)),
            own(DndEvent.Damaged(PLAYER, 4, false, false, DamageType.Thunder)),
        )

        // When
        val actual = theSaverFacing().answering(SPARK, 2, 3, 4, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed foe fails a dexterity save without a roll`() {
        // Given
        val expected = listOf(
            THE_ACTION_SPENT,
            own(DndEvent.ResourceSpent(SAVER, SPARKS_USE, 1)),
            own(DndEvent.Damaged(PLAYER, 5, false, false, DamageType.Lightning)),
            own(DndEvent.Damaged(PLAYER, 4, false, false, DamageType.Thunder)),
        )

        // When
        val actual = theSaverFacing(thePlayer(SRD_FIGHTER, listOf(given(Condition.Paralyzed, by = SAVER)))).answering(SPARK, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover from the monster adds 2 to a dexterity save`() {
        // Given
        val dexterity = theFightersBonus(Ability.Dexterity)
        val expected = own(aSave(PLAYER, Ability.Dexterity, 15, 10, 10 + dexterity + 2))

        // When
        val actual = theSaverFacing(ground = groundWith(half = setOf(Square(5, 4)))).answering(SPARK, 2, 3, 4, 10)[2]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each save action is offered at a foe it sees within its feet`() {
        // Given
        val expected = listOf("monster:1|player", "monster:2|player")

        // When
        val actual = theSaverFacing().offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action is not offered at a foe beyond its feet`() {
        // Given
        val expected = listOf("monster:1|player")

        // When
        val actual = theSaverFacing(at = Square(5, 10)).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no save action is offered at a foe the monster does not see, though the claw beside it is`() {
        // Given
        val expected = listOf("monster:0|player")

        // When
        val actual = theSaverFacing(thePlayer(SRD_FIGHTER, listOf(given(Condition.Invisible, by = PLAYER))), at = Square(5, 2)).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action that prints no sight of its target is offered at a foe the monster does not see`() {
        // Given
        val expected = listOf("monster:0|player", "monster:1|player", "monster:2|player")

        // When
        val unseen = thePlayer(SRD_FIGHTER, listOf(given(Condition.Invisible, by = PLAYER)))
        val actual = theSaverFacing(unseen, at = Square(5, 2), statBlock = A_SIGHTLESS_SAVER).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no save action is offered at a foe behind total cover`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theSaverFacing(ground = groundWith(walls = squaresOfRow(3, 0, 29))).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action of limited use with its use spent is not offered`() {
        // Given
        val expected = listOf("monster:1|player")

        // When
        val actual = theSaverFacing(sparkSpent = true).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no save action is offered once the monster's action is spent`() {
        // Given
        val expected = emptyList<String>()

        // When
        val spent = Actor.Budget(action = false, bonusAction = true, reaction = true)
        val actual = anArena(theSaver(budget = spent) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5)).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save that drops the last foe standing defeats the party once the action is done`() {
        // Given
        val expected = true

        // When
        val events = theSaverFacing(thePlayer(SRD_FIGHTER, hp = 1)).answering(LASH, 3, 4, 2)
        val actual = events.any { (it as? Occurrence.Told)?.event == NarrativeEvent.PartyDefeated }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent save action comes back on its recharge number as the monster's turn starts`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), theSaver(sparkSpent = true) to Square(5, 1))
        val expected = own(DndEvent.ResourceRestored(SAVER, SPARKS_USE, DndEvent.ResourceRestored.Restoring.All))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.EndTurn, fight, ScriptedDice(listOf(5))).events

        // Then
        assertEquals(true, expected in actual)
    }

    @Test
    fun `a spent save action stays spent on a roll below its recharge number`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), theSaver(sparkSpent = true) to Square(5, 1))
        val expected = false

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.EndTurn, fight, ScriptedDice(listOf(4))).events
            .any { (it as? Occurrence.Own)?.event is DndEvent.ResourceRestored }

        // Then
        assertEquals(expected, actual)
    }
}
