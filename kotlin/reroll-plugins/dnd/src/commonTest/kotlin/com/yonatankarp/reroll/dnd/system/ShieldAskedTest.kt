package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player hit by an attack roll that Shield would turn is asked whether to cast it, after the roll is reported and
// before anything of the Reaction is spent; a companion casts it unasked (ShieldReactionTest). A goblin warrior's
// scimitar (+4) at the wizard (Armor Class 12) on 5,9 from 5,8.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

private fun theGoblinBeside(wizard: Actor = aWizard(1)): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

private fun DndState.scimitarRolling(vararg faces: Int): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER), this, ScriptedDice(faces.toList()))

private fun SystemResult<DndEvent, DndFrame, DndResume>.asked(): Decision<DndFrame, DndResume> = checkNotNull(offer())

/** The scimitar's hit on the wizard, as it is dealt when let pass. */
private val THE_HIT = DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None)

/** A fighter of the other side mastering a greatsword (+5), on 5,8 beside the wizard. */
private fun theRivalBeside(): DndState {
    val fighter = theFighterMastering("greatsword")
    val rival = Actor(
        RIVAL, Actor.Side.Enemy, fighter.hp, 0, fighter.deathSaves, emptyList(), fighter.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, fighter.inventory, fighter.build, heroicInspiration = false, monster = null,
        pregen = fighter.pregen,
    )
    return anArena(aWizard(1) to Square(5, 9), rival to Square(5, 8))
}

class ShieldAskedTest {
    @Test
    fun `a hit shield turns asks the wizard, after the roll is reported`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT)) to Question(
            "dnd5.5e:reaction:player:hit", PLAYER, "An attack roll of 14 hits you (AC 12). Use your Reaction?",
            listOf(shieldOption(), TAKE_THE_HIT),
        )

        // When
        val result = fight.scimitarRolling(10)
        val actual = result.events to result.asked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sapped goblin's hit asks the wizard with the sap already spent`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 9), aGoblin(effects = listOf(sappedBy(PLAYER))) to Square(5, 8))
        val expected = listOf(
            reported(GOBLIN, SCIMITAR, 10, 14, PLAYER, 12, A_HIT, setAside = 18),
            Occurrence.Own(DndEvent.EffectEnded(GOBLIN, ActiveEffect.Source.of("mastery:sap"), null)),
        )

        // When
        val actual = fight.scimitarRolling(18, 10).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the offer holds the hit, its total and armor class, and shield at the lowest slot`() {
        // Given
        val fight = theGoblinBeside(aWizard(3, slotsSpent(1 to 4)))
        val expected = ReactionOffer(PLAYER, Trigger.Hit(THE_HIT, 14, 12), listOf(castingShield(2)))

        // When
        val actual = fight.scimitarRolling(10).asked().resume

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit shield cannot turn asks nothing and is dealt`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(THE_HIT))

        // When
        val actual = fight.scimitarRolling(13).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting shield spends the reaction and the slot and wards the wizard, and the hit is not dealt`() {
        // Given
        val fight = theGoblinBeside()
        val asked = fight.scimitarRolling(10).asked()
        val expected = shieldTaken() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = ARENA_RULES.runFrame(asked.answered(shieldOption().id), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the hit deals it and spends nothing`() {
        // Given
        val fight = theGoblinBeside()
        val asked = fight.scimitarRolling(10).asked()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf<Next<DndFrame, DndResume>>(Next.Run(THE_HIT))

        // When
        val result = ARENA_RULES.runFrame(asked.answered(TAKE_THE_HIT.id), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a greatsword hit turned by shield is followed by its mastery, as a miss is`() {
        // Given
        val fight = theRivalBeside()
        val rolled = MASTERY_RULES.runFrame(DndFrame.AttackRoll(RIVAL, swinging("greatsword"), PLAYER), fight, ScriptedDice(listOf(10)))
        val asked = checkNotNull(rolled.offer())
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.MasteryMiss(RIVAL, swinging("greatsword"), PLAYER)))

        // When
        val actual = MASTERY_RULES.runFrame(asked.answered(shieldOption().id), fight.after(rolled.events), noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer not offered is refused`() {
        // Given
        val asked = theGoblinBeside().scimitarRolling(10).asked()
        val expected = "Not a Reaction offered: reroll"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { asked.resume.answered(MissedAttack.REROLL.id) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy casts shield, and plays it for a bot that plays sensibly`() {
        // Given
        val fight = theGoblinBeside()
        val asked = fight.scimitarRolling(10).asked()
        val expected = shieldOption().id to shieldOption().id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield cast at one goblin's hit still wards the wizard at a second goblin's attack that round`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 9), aGoblin() to Square(5, 8), aGoblin(GOBLIN_2) to Square(4, 8))
        val asked = fight.scimitarRolling(10).asked()
        val shielded = fight.after(ARENA_RULES.runFrame(asked.answered(shieldOption().id), fight, noDice()).events)
        val expected = listOf(reported(GOBLIN_2, SCIMITAR, 12, 16, PLAYER, 17, A_MISS)) to null

        // When
        val second = ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN_2, SCIMITAR, PLAYER), shielded, ScriptedDice(listOf(12)))
        val actual = second.events to second.offer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard who took one hit is asked again at the next, its reaction kept`() {
        // Given
        val fight = theGoblinBeside()
        val asked = fight.scimitarRolling(10).asked()
        val letPass = ARENA_RULES.runFrame(asked.answered(TAKE_THE_HIT.id), fight, noDice())
        val hit = ARENA_RULES.runFrame((letPass.next.single() as Next.Run).frame, fight.after(letPass.events), ScriptedDice(listOf(3)))
        val afterTheHit = fight.after(letPass.events + hit.events)
        val expected = listOf(shieldOption(), TAKE_THE_HIT)

        // When
        val actual = afterTheHit.scimitarRolling(10).asked().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `either answer to shield at an opportunity attack lets the wizard finish walking away`() {
        // Given
        val walk = DndFrame.Move(PLAYER, Square(5, 11))
        val moved = Occurrence.Own(DndEvent.Moved(PLAYER, Square(5, 11), 10, through("5,9 4,10 5,11")))
        val expected = mapOf(
            shieldOption().id to (shieldTaken() + moved),
            TAKE_THE_HIT.id to listOf(Occurrence.Own(DndEvent.Damaged(PLAYER, 5, critical = false, massive = false, type = DamageType.Slashing)), moved),
        )

        // When
        val actual = expected.keys.associateWith { answer ->
            theGoblinBeside().walkedAnswering(walk, answer, 10, 3).filter { it.isWardDamageOrMove() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown dagger shield is asked about lands once, after the answer, with the miss or after the hit`() {
        // Given
        val thrower = thePlayer(SRD_WIZARD)
        val rival = Actor(
            RIVAL, Actor.Side.Enemy, thrower.hp, 0, thrower.deathSaves, emptyList(), thrower.exhaustion, Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, thrower.inventory, thrower.build, heroicInspiration = false, monster = null,
            pregen = thrower.pregen,
        )
        val fight = anArena(aWizard(1) to Square(5, 9), rival to Square(5, 8))
        val thrown: Next<DndFrame, DndResume> = Next.Run(DndFrame.ThrowWeapon(RIVAL, srdItem("dagger"), PLAYER))
        val rolled = ARENA_RULES.runFrame(DndFrame.AttackRoll(RIVAL, THROWN_DAGGER, PLAYER), fight, ScriptedDice(listOf(10, 10)))
        val asked = rolled.asked()
        val hit = ((asked.resume as ReactionOffer).trigger as Trigger.Hit).hit
        val expected = Triple(listOf<Next<DndFrame, DndResume>>(Next.Ask(asked)), listOf(thrown), listOf(Next.Run(hit), thrown))

        // When
        val after = fight.after(rolled.events)
        val actual = Triple(
            rolled.next,
            ARENA_RULES.runFrame(asked.answered(shieldOption().id), after, noDice()).next,
            ARENA_RULES.runFrame(asked.answered(TAKE_THE_HIT.id), after, noDice()).next,
        )

        // Then
        assertEquals(expected, actual)
    }
}

/**
 * The [first] frame run on dice showing [faces], as the engine runs the frames it leads to, each Reaction offer answered
 * by [answer]: everything that happened, in turn.
 */
private fun DndState.walkedAnswering(first: DndFrame, answer: Option.Id, vararg faces: Int): List<Occurrence<DndEvent>> {
    val dice = ScriptedDice(faces.toList())
    var now = this
    val happened = mutableListOf<Occurrence<DndEvent>>()
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        happened += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> frames.addFirst(next.decision.answered(answer))
            }
        }
    }
    return happened
}

private fun Occurrence<DndEvent>.isWardDamageOrMove(): Boolean = (this as? Occurrence.Own)?.event.let { event ->
    event is DndEvent.Moved || event is DndEvent.Damaged || event is DndEvent.EffectAdded || event is DndEvent.ResourceSpent ||
        (event is DndEvent.BudgetSpent && event.actor == PLAYER)
}
