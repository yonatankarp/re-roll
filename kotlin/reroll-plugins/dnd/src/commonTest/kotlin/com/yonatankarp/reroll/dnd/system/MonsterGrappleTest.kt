package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block action printed to grapple (the grappler, CrocodileFixture) leaves the creature it hits Grappled by its
// monster, escaped against the DC the stat block prints and held as far as the action reaches. The grappler on 5,4,
// its turn; the creature it attacks beside it on 5,5, and the player, when it is another, far off on 20,20.

private val GRAPPLER = ActorId("grappler")
private val PLAYER = ActorId.PLAYER
private val BITE_HOLD = ActiveEffect.Source.ofPrintedGrapple(0)
private val TENTACLE_HOLD = ActiveEffect.Source.ofPrintedGrapple(1)

private fun theGrappler() = fighter(GRAPPLER, Actor.Side.Enemy, hp = 85, statBlock = A_GRAPPLER)

private fun hold(source: ActiveEffect.Source, by: ActorId = GRAPPLER) =
    ActiveEffect(source, by, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded)

// The grappler beside the player on 5,5 and an ally on 4,5 it holds by [source].
private fun theGrapplerHoldingTheAlly(source: ActiveEffect.Source): DndState = anArena(
    theGrappler() to Square(5, 4),
    thePlayer(SRD_FIGHTER) to Square(5, 5),
    anAlly().copy(effects = listOf(hold(source))) to Square(4, 5),
)

private fun theGrapplerBeside(target: Actor): DndState = anArena(
    *listOfNotNull(
        theGrappler() to Square(5, 4),
        target to Square(5, 5),
        (thePlayer(SRD_FIGHTER) to Square(20, 20)).takeUnless { target.id == PLAYER },
    ).toTypedArray(),
)

// The effects the grappler's [action] at [target] leaves, on dice showing [faces].
private fun DndState.grappledBy(action: Int, target: ActorId, vararg faces: Int): List<DndEvent.EffectAdded> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:$action|${target.value}")), *faces).events
        .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.EffectAdded }

// The grapples the grappler's [action] at [target] adds and ends, on dice showing a hit and 1 damage.
private fun DndState.holdsChangedBy(action: Int, target: ActorId): List<DndEvent> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:$action|${target.value}")), 19, 1).events
        .mapNotNull { (it as? Occurrence.Own)?.event?.takeIf { event -> event is DndEvent.EffectAdded || event is DndEvent.EffectEnded } }

// The player's escapes offered on its turn, held as [effects] say, beside the grappler.
private fun escapesOffered(vararg effects: ActiveEffect): List<String> = anArena(
    thePlayer(SRD_FIGHTER, effects = effects.toList()) to Square(5, 5),
    theGrappler() to Square(5, 4),
).let { requireNotNull(ARENA_RULES.nextDecision(it)).options.map { it.label }.filter { it.startsWith("Escape") } }

private fun DndState.lookedAt() = ARENA_RULES.runFrame(DndFrame.CheckCombatEnd, this, noDice()).events

class MonsterGrappleTest {
    @Test
    fun `a hit of an action printed to grapple leaves its target grappled by the monster`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, hold(BITE_HOLD)))

        // When
        val actual = theGrapplerBeside(thePlayer(SRD_FIGHTER)).grappledBy(0, PLAYER, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss grapples nothing`() {
        // Given
        val expected = emptyList<DndEvent.EffectAdded>()

        // When
        val actual = theGrapplerBeside(thePlayer(SRD_FIGHTER)).grappledBy(0, PLAYER, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit of an action printed without a grapple grapples nothing`() {
        // Given
        val expected = emptyList<DndEvent.EffectAdded>()

        // When
        val actual = theGrapplerBeside(thePlayer(SRD_FIGHTER)).grappledBy(2, PLAYER, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to being grappled is not grappled`() {
        // Given
        val immune = Actor(
            ALLY, Actor.Side.Party, 30, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = null, heroicInspiration = false, monster = Monster.Id(immuneTo(Condition.Grappled)),
        )
        val expected = emptyList<DndEvent.EffectAdded>()

        // When
        val actual = theGrapplerBeside(immune).grappledBy(0, ALLY, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature the action holds already is not grappled again`() {
        // Given
        val expected = emptyList<DndEvent.EffectAdded>()

        // When
        val actual = theGrapplerBeside(thePlayer(SRD_FIGHTER, effects = listOf(hold(BITE_HOLD)))).grappledBy(0, PLAYER, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature another action holds is grappled by this one too`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, hold(TENTACLE_HOLD)))

        // When
        val actual = theGrapplerBeside(thePlayer(SRD_FIGHTER, effects = listOf(hold(BITE_HOLD)))).grappledBy(1, PLAYER, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that kills grapples nothing`() {
        // Given
        val dying = theGrapplerBeside(anAlly(hp = 0, failures = 2))
        val expected = emptyList<DndEvent.EffectAdded>()

        // When
        val actual = dying.hit(GRAPPLER, KnownAction.Id.Printed(0), ALLY, false, Edge.None, false, null, ARENA_RULEBOOK, ScriptedDice(listOf(1)))
            .events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.EffectAdded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that holds one creature at a time lets go of the one it held as it grapples another`() {
        // Given
        val fight = theGrapplerHoldingTheAlly(TENTACLE_HOLD)
        val expected = listOf(
            DndEvent.EffectEnded(ALLY, TENTACLE_HOLD, GRAPPLER),
            DndEvent.EffectAdded(PLAYER, hold(TENTACLE_HOLD)),
        )

        // When
        val actual = fight.holdsChangedBy(1, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that holds one creature at a time keeps a hold another action made`() {
        // Given
        val fight = theGrapplerHoldingTheAlly(BITE_HOLD)
        val expected = listOf(DndEvent.EffectAdded(PLAYER, hold(TENTACLE_HOLD)))

        // When
        val actual = fight.holdsChangedBy(1, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that holds one creature at a time keeps the hold another of its kind made`() {
        // Given
        val other = ActorId("grappler-2")
        val fight = anArena(
            theGrappler() to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
            anAlly().copy(effects = listOf(hold(TENTACLE_HOLD, by = other))) to Square(4, 5),
            fighter(other, Actor.Side.Enemy, hp = 85, statBlock = A_GRAPPLER) to Square(3, 5),
        )
        val expected = listOf(DndEvent.EffectAdded(PLAYER, hold(TENTACLE_HOLD)))

        // When
        val actual = fight.holdsChangedBy(1, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action that holds any number keeps the one it held as it grapples another`() {
        // Given
        val fight = theGrapplerHoldingTheAlly(BITE_HOLD)
        val expected = listOf(DndEvent.EffectAdded(PLAYER, hold(BITE_HOLD)))

        // When
        val actual = fight.holdsChangedBy(0, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops its target still grapples it`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(ALLY, hold(BITE_HOLD)))

        // When
        val actual = theGrapplerBeside(anAlly(hp = 1)).grappledBy(0, ALLY, 19, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each printed grapple is escaped against the DC its action prints`() {
        // Given
        val expected = listOf(
            "Escape grappler's grapple (Athletics or Acrobatics, DC 15)",
            "Escape grappler's grapple (Athletics or Acrobatics, DC 13)",
        )

        // When
        val actual = escapesOffered(hold(BITE_HOLD), hold(TENTACLE_HOLD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple no printed action made is escaped against the grappler's Strength and proficiency`() {
        // Given
        val expected = listOf("Escape grappler's grapple (Athletics or Acrobatics, DC 16)")

        // When
        val actual = escapesOffered(grappledBy(GRAPPLER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an escape from a printed grapple checks against the printed DC`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, effects = listOf(hold(BITE_HOLD))) to Square(5, 5), theGrappler() to Square(5, 4))
        val expected = listOf(DndEvent.RollReported.Against.Check(Dc.of(15), DndEvent.RollReported.Against.Check.Made.ToEscape(Skill.Athletics)))
        val escape = TurnChoice.Escape(GRAPPLER, BITE_HOLD, Dc.of(1), present = true)

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, escape), 10).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printed grapple comes from the Grapple tactic, as its effect is named`() {
        // Given
        val expected = ActiveEffect.Source.Origin.Tactic("grapple")

        // When
        val actual = BITE_HOLD.origin

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printed grapple holds as far as its action reaches`() {
        // Given
        val fight = anArena(theGrappler() to Square(5, 4), thePlayer(SRD_FIGHTER, effects = listOf(hold(TENTACLE_HOLD))) to Square(5, 6))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printed grapple ends farther off than its action reaches`() {
        // Given
        val fight = anArena(theGrappler() to Square(5, 4), thePlayer(SRD_FIGHTER, effects = listOf(hold(TENTACLE_HOLD))) to Square(5, 7))
        val expected = listOf(Occurrence.Own(DndEvent.EffectEnded(PLAYER, TENTACLE_HOLD, GRAPPLER)))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printed grapple of a 5-foot action ends 10 feet off`() {
        // Given
        val fight = anArena(theGrappler() to Square(5, 4), thePlayer(SRD_FIGHTER, effects = listOf(hold(BITE_HOLD))) to Square(5, 6))
        val expected = listOf(Occurrence.Own(DndEvent.EffectEnded(PLAYER, BITE_HOLD, GRAPPLER)))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printed grapple ends when its grappler is Incapacitated`() {
        // Given
        val stunned = theGrappler().copy(effects = listOf(given(Condition.Stunned, by = PLAYER)))
        val fight = anArena(stunned to Square(5, 4), thePlayer(SRD_FIGHTER, effects = listOf(hold(BITE_HOLD))) to Square(5, 5))
        val expected = listOf(Occurrence.Own(DndEvent.EffectEnded(PLAYER, BITE_HOLD, GRAPPLER)))

        // When
        val actual = fight.lookedAt()

        // Then
        assertEquals(expected, actual)
    }
}
