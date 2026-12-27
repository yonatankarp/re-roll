package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Invisibility, given with no roll and no save (the veiler, VeilFixture): its Fade on itself, its Veil on
// one of its side, each held with its Concentration and ended right after the one who has it does a deed that ends it.
// The veiler on 5,1, its turn, and the fighter beside it on 5,2 unless a test puts it elsewhere.

private val VEILER = ActorId("veiler")
private val FRIEND = ActorId("friend")
private val PLAYER = ActorId.PLAYER
private val CLAW = Option.Id("monster:0|player")
private val FADE = Option.Id("monster:1|veiler")
private val VEIL_FRIEND = Option.Id("monster:2|friend")
private val SPARK = Option.Id("monster:3|player")
private val GUST = Option.Id("monster:4|player")
private val CLOAK_FRIEND = Option.Id("monster:5|friend")

// Something that bars the veiler from spells, as a failed save against Befuddlement does.
private val BARRED = ActiveEffect(ActiveEffect.Source.of("test:befuddled"), PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded)

// The fade's Invisibility on the veiler, as its Fade leaves it in the fight's first round: 60 minutes are 600 rounds.
private val FADED = ActiveEffect(
    ActiveEffect.Source.ofPrinted(1), VEILER, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(VEILER, 601), endedBy = THE_FADES_ENDINGS,
)

// Something on the veiler that the deeds [endedBy] end.
private fun endedOnlyBy(vararg endedBy: Deed) = ActiveEffect(
    ActiveEffect.Source.of("test:veil"), FRIEND, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded,
    endedBy = endedBy.toSet(),
)

private fun theVeiler(effects: List<ActiveEffect> = emptyList(), concentratingOn: ActiveEffect.Source? = null) =
    fighter(VEILER, Actor.Side.Enemy, hp = 30, statBlock = A_VEILER, effects = effects).copy(concentratingOn = concentratingOn)

private fun theVeilerFacing(veiler: Actor = theVeiler(), at: Square = Square(5, 2), friendAt: Square = Square(6, 1)): DndState =
    anArena(veiler to Square(5, 1), thePlayer(SRD_FIGHTER) to at, fighter(FRIEND, Actor.Side.Enemy, hp = 30, statBlock = A_VEILER) to friendAt)

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<DndEvent> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun DndState.chosen(): Option.Id = ARENA_RULES.policy(requireNotNull(ARENA_RULES.nextDecision(this)), this, noDice())

class MonsterInvisibilityTest {
    @Test
    fun `a fade makes the veiler itself invisible while it keeps concentration, for an hour of rounds`() {
        // Given
        val expected = listOf(
            DndEvent.BudgetSpent(VEILER, Actor.Budget.Part.BonusAction),
            DndEvent.ConcentrationStarted(VEILER, ActiveEffect.Source.ofPrinted(1)),
            DndEvent.EffectAdded(VEILER, FADED),
        )

        // When
        val actual = theVeilerFacing().answering(FADE).take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a veil reaches one of its side within 5 feet and none beyond`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(Square(6, 1), Square(7, 1)).map { VEIL_FRIEND.value in theVeilerFacing(friendAt = it).offered() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the claw an invisible veiler makes ends its invisibility right after the roll`() {
        // Given
        val expected = listOf(DndEvent.RollReported::class, DndEvent.EffectRanOut::class)

        // When
        val events = theVeilerFacing(theVeiler(listOf(FADED))).answering(CLAW, 15, 3, 2)
        val actual = events.filter { it is DndEvent.RollReported || it is DndEvent.EffectRanOut }.map { it::class }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a claw an invisible veiler misses with still ends its invisibility`() {
        // Given
        val expected = listOf(AttackOutcome.Miss, true)

        // When
        val events = theVeilerFacing(theVeiler(listOf(FADED))).answering(CLAW, 3, 2)
        val outcome = (events.filterIsInstance<DndEvent.RollReported>().first().against as? DndEvent.RollReported.Against.Attack)?.outcome
        val actual = listOf(outcome, DndEvent.EffectRanOut(VEILER, FADED) in events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the claw ends every effect on the veiler that an attack roll ends`() {
        // Given
        val other = endedOnlyBy(Deed.AttackRoll)
        val expected = listOf(true, true)

        // When
        val events = theVeilerFacing(theVeiler(listOf(FADED, other))).answering(CLAW, 15, 3, 2)
        val actual = listOf(DndEvent.EffectRanOut(VEILER, FADED) in events, DndEvent.EffectRanOut(VEILER, other) in events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the claw an invisible veiler makes still has advantage`() {
        // Given
        val expected = true

        // When
        val roll = theVeilerFacing(theVeiler(listOf(FADED))).answering(CLAW, 15, 3, 2).filterIsInstance<DndEvent.RollReported>().first()
        val actual = roll.setAside != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell it casts and the damage it deals each end only what they end`() {
        // Given
        val cases = listOf(
            Triple(SPARK, Deed.SpellCast, true),
            Triple(SPARK, Deed.AttackRoll, false),
            Triple(GUST, Deed.DamageDealt, true),
            Triple(GUST, Deed.SpellCast, false),
        )
        val expected = cases.map { it.third }

        // When
        val actual = cases.map { (action, deed, _) ->
            val effect = endedOnlyBy(deed)
            DndEvent.EffectRanOut(VEILER, effect) in theVeilerFacing(theVeiler(listOf(effect))).answering(action, 3, 3, 3, 3)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cloak, a spell, is offered to a veiler free to cast and to none barred from spells`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(emptyList(), listOf(BARRED)).map { CLOAK_FRIEND.value in theVeilerFacing(theVeiler(it)).offered() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cloaking its friend is a spell cast, so it ends what a spell cast ends on the veiler`() {
        // Given
        val expected = true

        // When
        val effect = endedOnlyBy(Deed.SpellCast)
        val actual = DndEvent.EffectRanOut(VEILER, effect) in theVeilerFacing(theVeiler(listOf(effect))).answering(CLOAK_FRIEND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the veiler fades with its bonus action before it attacks`() {
        // Given
        val expected = FADE

        // When
        val actual = theVeilerFacing().chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible veiler veils its friend only when nothing of its reaches a foe`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(Square(5, 20), Square(5, 2)).map { theVeilerFacing(theVeiler(listOf(FADED)), at = it).chosen() == VEIL_FRIEND }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the veiler gives no invisibility while it holds concentration on something else`() {
        // Given
        val expected = listOf(false, false)

        // When
        val veiler = theVeiler(concentratingOn = ActiveEffect.Source.of("test:held"))
        val actual = listOf(theVeilerFacing(veiler), theVeilerFacing(veiler, at = Square(5, 20))).map { it.chosen() == FADE || it.chosen() == VEIL_FRIEND }

        // Then
        assertEquals(expected, actual)
    }
}
