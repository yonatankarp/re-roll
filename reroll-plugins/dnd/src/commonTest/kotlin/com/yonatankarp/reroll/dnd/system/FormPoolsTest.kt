package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An ape in an ape's form (#309 SH2b): the form's Rock (Recharge 6) is counted apart from the ape's own, under
// "form:srd52:monster/ape:recharge:rock", so what one spends the other keeps; and each recharges only as the creature's
// turn starts while it plays that stat block. The ape (19 Hit Points) on 5,1, its turn, and the fighter (Armor Class
// 19) 20 feet south on 5,5, whose turn ending starts the ape's.

private val APE = ActorId("ape")
private val PLAYER = ActorId.PLAYER
private val THE_APE = requireNotNull(ContentId.parse("srd52:monster/ape"))
private val ROCK_AT_THE_FIGHTER = Option.Id("monster:1|player")
private val ITS_OWN_ROCK = Actor.Resource.of("recharge:rock")
private val THE_FORMS_ROCK = Actor.Resource.of("form:srd52:monster/ape:recharge:rock")

/** The ape's form of an ape, until it is ended. */
private val AN_APES_FORM = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), APE, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(THE_APE), emptySet())),
    ActiveEffect.Lasts.UntilEnded,
)

/** The ape (or a creature of [statBlock]), in an ape's form where [inForm], with [spent] spent, facing the fighter. */
private fun theApe(inForm: Boolean, vararg spent: Actor.Resource, statBlock: ContentId = THE_APE): DndState {
    val ape = fighter(APE, Actor.Side.Enemy, hp = 19, effects = listOfNotNull(AN_APES_FORM.takeIf { inForm }), statBlock = statBlock)
    return anArena(ape.copy(spent = Actor.Spent(spent.associateWith { 1 })) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5))
}

/** The monster options the ape is offered on its turn: its Fist at monster:0 doesn't reach the fighter. */
private fun DndState.theApesOptions(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

/** The fighter's turn ends on [faces], starting the ape's: the events and the faces left. */
private fun DndState.theFightersTurnEnds(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return ARENA_RULES.runFrame(DndFrame.EndTurn, atTurnOf(PLAYER), dice).events to dice.left
}

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

class FormPoolsTest {
    @Test
    fun `the ape in an ape's form throws the form's rock, spending the form's use and not its own`() {
        // Given
        val fight = theApe(inForm = true)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(APE, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.ResourceSpent(APE, THE_FORMS_ROCK, 1)),
            reported(APE, KnownAction.Id.Printed(1), 15, 20, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 10, false, false, DamageType.Bludgeoning)),
        )

        // When
        val actual = fight.played(requireNotNull(ARENA_RULES.nextDecision(fight)).answered(ROCK_AT_THE_FIGHTER), 15, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ape's own rock spent still leaves the form's rock offered`() {
        // Given
        val expected = listOf(ROCK_AT_THE_FIGHTER.value)

        // When
        val actual = theApe(inForm = true, ITS_OWN_ROCK).theApesOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the form the ape is offered its own rock, though the form's is spent`() {
        // Given
        val expected = listOf(ROCK_AT_THE_FIGHTER.value)

        // When
        val actual = theApe(inForm = false, THE_FORMS_ROCK).theApesOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the form taken again keeps the rock it spent spent`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theApe(inForm = true, THE_FORMS_ROCK).theApesOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the form the ape's turn starting rolls one d6 for the form's rock and none for its own`() {
        // Given
        val expected = listOf(
            THE_TURN_PASSES,
            Occurrence.Own(DndEvent.ResourceRestored(APE, THE_FORMS_ROCK, DndEvent.ResourceRestored.Restoring.All)),
        ) to listOf(5)

        // When
        val actual = theApe(inForm = true, ITS_OWN_ROCK, THE_FORMS_ROCK).theFightersTurnEnds(6, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ape's own rock and its form's are both the rock, and the form's out of the form nothing`() {
        // Given
        val inForm = theApe(inForm = true).actors.getValue(APE)
        val outOfForm = theApe(inForm = false).actors.getValue(APE)
        val expected = listOf("Rock", "Rock", "Rock", null)

        // When
        val actual = listOf(
            inForm.actionSpending(THE_FORMS_ROCK, ARENA_RULEBOOK),
            inForm.actionSpending(ITS_OWN_ROCK, ARENA_RULEBOOK),
            outOfForm.actionSpending(ITS_OWN_ROCK, ARENA_RULEBOOK),
            outOfForm.actionSpending(THE_FORMS_ROCK, ARENA_RULEBOOK),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior in an ape's form names the form's spent rock the rock`() {
        // Given
        val goblin = theApe(inForm = true, statBlock = GOBLIN_WARRIOR).actors.getValue(APE)
        val expected = "Rock"

        // When
        val actual = goblin.actionSpending(THE_FORMS_ROCK, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest's count of what is spent gives back a form's rock, left or not, and leaves the ape's own to its stat block`() {
        // Given
        val spent = Actor.Spent(mapOf(ITS_OWN_ROCK to 1, THE_FORMS_ROCK to 1))
        val expected = Actor.Spent(mapOf(ITS_OWN_ROCK to 1))

        // When
        val actual = spent.afterRest(Rest.Long, emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior in an ape's form, printing no recharge of its own, rolls one d6 for the form's spent rock`() {
        // Given
        val expected = listOf(
            THE_TURN_PASSES,
            Occurrence.Own(DndEvent.ResourceRestored(APE, THE_FORMS_ROCK, DndEvent.ResourceRestored.Restoring.All)),
        ) to emptyList<Int>()

        // When
        val actual = theApe(inForm = true, THE_FORMS_ROCK, statBlock = GOBLIN_WARRIOR).theFightersTurnEnds(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the form the ape's turn starting rolls nothing for its own spent rock`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(6)

        // When
        val actual = theApe(inForm = true, ITS_OWN_ROCK).theFightersTurnEnds(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the form the ape's turn starting rolls nothing for the form's spent rock`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(6)

        // When
        val actual = theApe(inForm = false, THE_FORMS_ROCK).theFightersTurnEnds(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character in an ape's form rolls for the form's spent rock as its turn starts`() {
        // Given
        val inForm = thePlayer(SRD_FIGHTER).copy(
            effects = listOf(AN_APES_FORM.copy(caster = PLAYER)),
            spent = Actor.Spent(mapOf(THE_FORMS_ROCK to 1)),
        )
        val fight = anArena(fighter(APE, Actor.Side.Enemy, hp = 19, statBlock = THE_APE) to Square(5, 1), inForm to Square(5, 5))
        val expected = listOf(
            THE_TURN_PASSES,
            Occurrence.Own(DndEvent.ResourceRestored(PLAYER, THE_FORMS_ROCK, DndEvent.ResourceRestored.Restoring.All)),
        ) to emptyList<Int>()

        // When
        val dice = ScriptedDice(listOf(6))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, fight, dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
