package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature that drops to 0 Hit Points dies or falls Unconscious, so its Concentration ends there, whatever the damage
// that put it there: damage that asks no Concentration save, as a stat block's sure action's or a spell's darts, ends
// it all the same.

private val PLAYER = ActorId.PLAYER
private val MENDER = ActorId("mender")

/** What the concentrating creatures here keep up. */
private val KEPT_UP: ActiveEffect.Source = ActiveEffect.Source.of("test:effect")

/** The goblin's hold on the wizard, kept up while the goblin concentrates. */
private val THE_GOBLINS_HOLD = ActiveEffect(KEPT_UP, GOBLIN, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.WhileConcentrating)

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private fun endsConcentrationOrHurts(occurrence: Occurrence<DndEvent>): Boolean =
    (occurrence as? Occurrence.Own)?.event.let { it is DndEvent.ConcentrationEnded || it is DndEvent.Damaged }

private fun fallsOrSavesOrEnds(occurrence: Occurrence<DndEvent>): Boolean = when (occurrence) {
    is Occurrence.Told -> occurrence.event is NarrativeEvent.ActorDowned
    is Occurrence.Own -> endsConcentrationOrHurts(occurrence) || occurrence.event is DndEvent.RollReported
}

class DownedConcentrationTest {
    @Test
    fun `a concentrating fighter dropped to 0 by a bolt's darts loses its concentration as it drops`() {
        // Given: the darts deal 3 (5 to 2 Hit Points), then 4 (to 0), and the third is lost
        val fight = anArena(
            fighter(MENDER, Actor.Side.Enemy, hp = 30, statBlock = A_MENDER) to Square(5, 1),
            thePlayer(SRD_FIGHTER, hp = 5).copy(concentratingOn = KEPT_UP) to Square(5, 5),
        )
        val expected = listOf(
            own(DndEvent.Damaged(PLAYER, 3, false, false, DamageType.Force)),
            own(DndEvent.Damaged(PLAYER, 4, false, false, DamageType.Force)),
            own(DndEvent.ConcentrationEnded(PLAYER)),
        )

        // When
        val decision = requireNotNull(ARENA_RULES.nextDecision(fight))
        val actual = fight.played(decision.answered(Option.Id("monster:1|player")), 2, 3, 4).events.filter(::endsConcentrationOrHurts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating fighter dropped to 0 by a bolt that asks a save loses its concentration once after its fall is told and rolls no save`() {
        // Given: the first dart deals 2 of the fighter's 2 Hit Points, the others are lost, and no die is left for a save
        val fight = anArena(
            fighter(MENDER, Actor.Side.Enemy, hp = 30, statBlock = A_MENDER) to Square(5, 1),
            thePlayer(SRD_FIGHTER, hp = 2).copy(concentratingOn = KEPT_UP) to Square(5, 5),
        )
        val expected = listOf(
            own(DndEvent.Damaged(PLAYER, 2, false, false, DamageType.Force)),
            Occurrence.Told(NarrativeEvent.ActorDowned(PLAYER)),
            own(DndEvent.ConcentrationEnded(PLAYER)),
        )

        // When
        val decision = requireNotNull(ARENA_RULES.nextDecision(fight))
        val actual = fight.played(decision.answered(Option.Id("monster:1|player")), 1).events.filter(::fallsOrSavesOrEnds)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin killed by magic missile lets the wizard out of its hold`() {
        // Given: the first dart deals 5 of the goblin's 5 Hit Points, and another goblin fights on
        val fight = anArena(
            thePlayer(SRD_WIZARD).copy(effects = listOf(THE_GOBLINS_HOLD)) to Square(5, 5),
            aGoblin(hp = 5).copy(concentratingOn = KEPT_UP) to Square(5, 1),
            aGoblin(GOBLIN_2) to Square(9, 1),
        )
        val expected = emptyList<ActiveEffect>()

        // When
        val after = fight.played(castingAt(MAGIC_MISSILE_ID, GOBLIN), 4, 4, 4).state
        val actual = after.actors.getValue(PLAYER).effects.filter { it.source == KEPT_UP }

        // Then
        assertEquals(expected, actual)
    }
}
