package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stat block's shapes as state (ChangerFixture): the changer on 5,1, its turn, the fighter beside it on 5,2. In its
// true shape it claws for 1d4 + 2; in its bear shape it mauls for 2d8 + 2, so shifting gains it damage.

private val CHANGER = ActorId("changer")
private val PLAYER = ActorId.PLAYER
private val TO_BEAR = Option.Id("monster:2|changer")
private val TO_TRUE = Option.Id("monster:3|changer")
private val CLAW = Option.Id("monster:0|player")
private val MAUL = Option.Id("monster:1|player")

/** The changer in its shape named [name], from its Shape-Shift printed at [place]. */
private fun inShape(name: String, place: Int = 2) =
    ActiveEffect(ActiveEffect.Source.ofPrinted(place), CHANGER, ActiveEffect.What.Changes(Modifier.Shape(name)), ActiveEffect.Lasts.UntilEnded)

private fun theChanger(shape: ActiveEffect? = null, statBlock: ContentId = A_CHANGER, hp: Int = 30) =
    fighter(CHANGER, Actor.Side.Enemy, hp = hp, statBlock = statBlock, effects = listOfNotNull(shape))

private fun theChangerBesideTheFighter(changer: Actor = theChanger()): DndState =
    anArena(changer to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 2))

private fun DndState.answering(answer: Option.Id, vararg faces: Int): List<DndEvent> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(answer), *faces).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

private fun DndState.chosen(): Option.Id = ARENA_RULES.policy(requireNotNull(ARENA_RULES.nextDecision(this)), this, noDice())

class ShapeShiftTest {
    @Test
    fun `a changer whose bear shape deals more shifts into it first`() {
        // Given
        val expected = TO_BEAR

        // When
        val actual = theChangerBesideTheFighter().chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer whose shifts take its action claws instead`() {
        // Given
        val expected = CLAW

        // When
        val actual = theChangerBesideTheFighter(theChanger(statBlock = A_SLOW_CHANGER)).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shift spends the bonus action and leaves the bear shape from the shift until it is ended`() {
        // Given
        val expected = listOf(DndEvent.BudgetSpent(CHANGER, Actor.Budget.Part.BonusAction), DndEvent.EffectAdded(CHANGER, inShape("bear")))

        // When
        val actual = theChangerBesideTheFighter().answering(TO_BEAR).take(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its bear shape the changer is offered its maul and the shift back, not its claw or the shift into the bear`() {
        // Given
        val expected = listOf(MAUL.value, TO_TRUE.value)

        // When
        val actual = theChangerBesideTheFighter(theChanger(inShape("bear"))).offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its bear shape the changer is large and walks and climbs as the bear`() {
        // Given
        val expected = Triple(Size.Large, 40, 30)

        // When
        val bear = theChanger(inShape("bear")).statBlock(ARENA_RULEBOOK)
        val actual = Triple(bear.size, bear.speed, bear.speeds[Monster.Movement.Climb])

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the maul rolls its attack die and then its two damage dice in turn`() {
        // Given: 15 on the d20 hits the fighter, then 3 and 5 on the d8s, plus 2
        val expected = listOf(DndEvent.Damaged(PLAYER, 10, false, false, DamageType.Bludgeoning))

        // When
        val actual = theChangerBesideTheFighter(theChanger(inShape("bear"))).answering(MAUL, 15, 3, 5).filterIsInstance<DndEvent.Damaged>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shifting back to its true shape ends the bear shape and takes none`() {
        // Given
        val expected = listOf(DndEvent.EffectEnded(CHANGER, ActiveEffect.Source.ofPrinted(2), CHANGER))

        // When
        val actual = theChangerBesideTheFighter(theChanger(inShape("bear"))).answering(TO_TRUE)
            .filter { it is DndEvent.EffectEnded || it is DndEvent.EffectAdded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer dying in its bear shape is back in its true shape`() {
        // Given
        val fight = theChangerBesideTheFighter(theChanger(inShape("bear"), hp = 4))
        val killed = DndEvent.Damaged(CHANGER, 4, false, false, DamageType.Slashing)
        val expected = listOf(killed, DndEvent.EffectEnded(CHANGER, ActiveEffect.Source.ofPrinted(2), CHANGER))

        // When
        val actual = fight.formsSettled(SystemResult(listOf(Occurrence.Own(killed))))
            .events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer stunned in its bear shape stays in it`() {
        // Given
        val fight = theChangerBesideTheFighter(theChanger(inShape("bear")))
        val stunned: Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectAdded(CHANGER, given(Condition.Stunned, by = PLAYER)))
        val expected = listOf(stunned)

        // When
        val actual = fight.formsSettled(SystemResult(listOf(stunned))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its bear shape the changer's size, which a grapple and a shove read, is large`() {
        // Given
        val expected = Size.Large

        // When
        val actual = theChanger(inShape("bear")).size(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in the changer's form is offered its claw and no shift, the changer's shapes being none of its own`() {
        // Given
        val form = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(A_CHANGER), emptySet())),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = anArena(aGoblin(effects = listOf(form)) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 2))
        val expected = listOf(CLAW.value)

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer in a shape its stat block does not print is refused`() {
        // Given
        val expected = "changer's stat block prints no shape wolf"

        // When
        val actual = assertFailsWith<Refusal> { theChanger(inShape("wolf")).knownActions(ARENA_RULEBOOK) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer keeps its own hit point maximum in its bear shape`() {
        // Given: the 30 Hit Points its stat block prints
        val expected = 30

        // When
        val actual = theChanger(inShape("bear")).maxHp(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
