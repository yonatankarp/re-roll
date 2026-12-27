package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's grapple that restrains its target until the grapple ends (SRD 5.2.1 11-monsters-and-animals.txt
// 13319-13322; Ending a Grapple, 08-rules-glossary.txt 1068-1073): the Restrained comes with the grapple, from the same
// source, so each way the grapple ends ends it too. The constrictor (CrocodileFixture) on 5,4, its turn; the creature
// it holds or hits beside it on 5,5, and the player, when it is another, far off on 20,20.

private val CONSTRICTOR = ActorId("constrictor")
private val PLAYER = ActorId.PLAYER
private val CRUSH = ActiveEffect.Source.ofPrintedGrapple(0)

private fun theConstrictor() = fighter(CONSTRICTOR, Actor.Side.Enemy, hp = 85, statBlock = A_CONSTRICTOR)

// [condition] from the Crush's grapple.
private fun crushing(condition: Condition) = ActiveEffect(CRUSH, CONSTRICTOR, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded)

/** The grapple and the Restrained the Crush leaves. */
private val HELD = listOf(crushing(Condition.Grappled), crushing(Condition.Restrained))

private fun theConstrictorBeside(target: Actor, at: Square = Square(5, 5)): DndState = anArena(
    *listOfNotNull(
        theConstrictor() to Square(5, 4),
        target to at,
        (thePlayer(SRD_FIGHTER) to Square(20, 20)).takeUnless { target.id == PLAYER },
    ).toTypedArray(),
)

// The effects the Crush (or the action at [place]) at [target] leaves, on dice showing a hit and 1 damage.
private fun DndState.crushed(target: ActorId, place: Int = 0): List<ActiveEffect> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:$place|${target.value}")), 19, 1).events
        .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.effect }

// The effects left on the player once the fight is looked at.
private fun DndState.lookedAtLeaving(id: ActorId = PLAYER): List<ActiveEffect> =
    after(ARENA_RULES.runFrame(DndFrame.CheckCombatEnd, this, noDice()).events).actors.getValue(id).effects

// A goblin of the party made up as [statBlock] says.
private fun aGoblinOf(statBlock: ContentId) = Actor(
    ALLY, Actor.Side.Party, 30, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = null, heroicInspiration = false, monster = Monster.Id(statBlock),
)

class GrappledWhileHeldTest {
    @Test
    fun `a hit grapples its target and restrains it with the grapple's own source`() {
        // Given
        val expected = HELD

        // When
        val actual = theConstrictorBeside(thePlayer(SRD_FIGHTER)).crushed(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape from the grapple ends the Restrained too`() {
        // Given
        val fight = theConstrictorBeside(thePlayer(SRD_FIGHTER, effects = HELD))
        val escape = TurnChoice.Escape(CONSTRICTOR, CRUSH, fight.escapeDc(HELD.first(), ARENA_RULEBOOK), present = true)
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, escape), 20).state.actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed escape keeps both`() {
        // Given
        val fight = theConstrictorBeside(thePlayer(SRD_FIGHTER, effects = HELD))
        val escape = TurnChoice.Escape(CONSTRICTOR, CRUSH, fight.escapeDc(HELD.first(), ARENA_RULEBOOK), present = true)
        val expected = HELD

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, escape), 1).state.actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grappler Incapacitated ends the Restrained with the grapple`() {
        // Given
        val stunned = theConstrictor().copy(effects = listOf(given(Condition.Stunned, by = PLAYER)))
        val fight = anArena(stunned to Square(5, 4), thePlayer(SRD_FIGHTER, effects = HELD) to Square(5, 5))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.lookedAtLeaving()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grappler dropped to 0 Hit Points ends the Restrained with the grapple`() {
        // Given
        val fight = anArena(
            theConstrictor().copy(hp = 0) to Square(5, 4), thePlayer(SRD_FIGHTER, effects = HELD) to Square(5, 5), aGoblin() to Square(20, 20),
        )
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.lookedAtLeaving()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the grappler gone from the fight ends the Restrained with the grapple`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, effects = HELD) to Square(5, 5), aGoblin() to Square(20, 20))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.lookedAtLeaving()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at the creature held has Advantage from the tied Restrained, and at one only Grappled has none`() {
        // Given
        val expected = listOf(listOf(3, 15), listOf(3))

        // When
        val actual = listOf(HELD, listOf(crushing(Condition.Grappled))).map { effects ->
            attacked(theConstrictorBeside(thePlayer(SRD_FIGHTER, effects = effects)), CONSTRICTOR, KnownAction.Id.Printed(0), PLAYER, 3, 15).rolls
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving out of the grapple's reach ends the Restrained with it, and within reach keeps both`() {
        // Given
        val expected = listOf(HELD, emptyList())

        // When
        val actual = listOf(Square(5, 6), Square(5, 7)).map { square ->
            theConstrictorBeside(thePlayer(SRD_FIGHTER, effects = HELD), at = square).lookedAtLeaving()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappling another creature lets go of the first and frees it of the Restrained`() {
        // Given
        val fight = anArena(
            theConstrictor() to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
            anAlly().copy(effects = HELD) to Square(4, 5),
        )
        val expected = emptyList<ActiveEffect>() to HELD

        // When
        val actual = fight.played(requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("monster:0|${PLAYER.value}")), 19, 1)
            .state.let { it.actors.getValue(ALLY).effects to it.actors.getValue(PLAYER).effects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target larger than the grapple holds is neither grappled nor restrained`() {
        // Given
        val squeezing = listOf(Condition.Grappled, Condition.Restrained).map { crushing(it).copy(source = ActiveEffect.Source.ofPrintedGrapple(1)) }
        val expected = listOf(squeezing, emptyList())

        // When
        val actual = listOf(Size.Medium, Size.Large).map { size -> theConstrictorBeside(aGoblinOf(aGoblinSized(size))).crushed(ALLY, place = 1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target immune to Grappled is neither, and one immune to Restrained is Grappled only`() {
        // Given
        val expected = listOf(emptyList(), listOf(crushing(Condition.Grappled)))

        // When
        val actual = listOf(Condition.Grappled, Condition.Restrained).map { theConstrictorBeside(aGoblinOf(immuneTo(it))).crushed(ALLY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd roc's Talons restrain the creature they grapple, and an escape ends both`() {
        // Given
        val roc = ActorId("roc")
        val talons = ActiveEffect.Source.ofPrintedGrapple(1)
        val fight = anArena(fighter(roc, Actor.Side.Enemy, hp = 248, statBlock = SRD_ROC) to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 200) to Square(5, 5))
        val expected = listOf(Condition.Grappled, Condition.Restrained) to emptyList<Condition>()

        // When
        val gripped = fight.after(
            fight.hit(roc, KnownAction.Id.Printed(1), PLAYER, false, Edge.None, false, null, null, ARENA_RULEBOOK, ScriptedDice(List(4) { 1 })).events,
        )
        val freed = gripped.played(DndFrame.TakeAction(PLAYER, TurnChoice.Escape(roc, talons, Dc.of(1), present = true)), 20).state
        val actual = listOf(gripped, freed).map { state -> state.actors.getValue(PLAYER).effects.map { (it.what as ActiveEffect.What.Has).condition } }
            .let { it[0] to it[1] }

        // Then
        assertEquals(expected, actual)
    }
}
