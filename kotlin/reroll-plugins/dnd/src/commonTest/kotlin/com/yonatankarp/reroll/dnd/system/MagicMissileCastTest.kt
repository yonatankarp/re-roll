package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Magic Missile: the action and a slot are spent, every dart's creature is chosen at the cast, then each dart
// strikes in turn for 1d4 + 1 Force, and one at a creature an earlier dart dropped is lost on it, since the darts strike
// together; whether the fight is over is looked at once all have struck. Sent at the weakest, the darts are spread at the
// cast among the foes in range and not behind Total Cover, each at the one nearest to dropping once the darts already sent
// at it strike at their average (3.5). The wizard on 5,5; goblin warriors on 5,4 (10 HP) and 6,4 (4 HP).

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
private val HIDE = ActiveEffect.Source.of("tactic:hide")

private fun theWizardFacingTwoGoblins(
    wizard: Actor = aWizard(1),
    goblin: Int = 10,
    hurtGoblin: Int = 4,
    vararg others: Pair<Actor, Square>,
) = anArena(
    wizard to Square(5, 5), aGoblin(hp = goblin) to Square(5, 4), aGoblin(GOBLIN_2, hp = hurtGoblin) to Square(6, 4), *others,
)

/** Each dart's damage as it struck, by whom it struck. */
private fun Played.struck(): List<Pair<ActorId, Int>> = events.filterIsInstance<Occurrence.Own<DndEvent>>()
    .map { it.event }.filterIsInstance<DndEvent.Damaged>().map { it.actor to it.amount }

private fun dart(at: ActorId) = DndFrame.Dart(PLAYER, MAGIC_MISSILE_ID, DndFrame.Dart.Aimed.At(at))

class MagicMissileCastTest {
    @Test
    fun `casting it at a goblin spends the action, then a level 1 slot, and sends three darts there`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT) to
            List(3) { Next.Run(dart(GOBLIN)) } + Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(PLAYER))

        // When
        val result = ARENA_RULES.runFrame(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN), fight, ScriptedDice(emptyList()))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each dart deals 1d4 plus 1`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(GOBLIN to 2, GOBLIN to 3, GOBLIN to 4)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN), 1, 2, 3).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a level 2 slot it spends that slot and sends four darts`() {
        // Given
        val fight = theWizardFacingTwoGoblins(aWizard(3))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(2), THE_TURNS_SLOT) to List(4) { Next.Run(dart(GOBLIN)) }

        // When
        val result = ARENA_RULES.runFrame(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN, slot = 2), fight, ScriptedDice(emptyList()))
        val actual = result.events to result.next.take(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts sent at the weakest are all aimed at the cast, before any die is rolled`() {
        // Given: two darts at the hurt goblin would on average leave it 0.5 Hit Points, so the third goes to the other
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(dart(GOBLIN_2), dart(GOBLIN_2), dart(GOBLIN)).map { Next.Run(it) } +
            Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(PLAYER))

        // When
        val cast = castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints)
        val actual = ARENA_RULES.runFrame(cast, fight, ScriptedDice(emptyList())).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart sent at the weakest stays on the goblin the cast chose though an earlier dart dropped it`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(GOBLIN_2 to 4, GOBLIN to 5)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 3, 4, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two darts on average drop a goblin on 7 hit points, so the third dart sent at the weakest goes to the other`() {
        // Given
        val fight = theWizardFacingTwoGoblins(hurtGoblin = 7)
        val expected = listOf(dart(GOBLIN_2), dart(GOBLIN_2), dart(GOBLIN)).map { Next.Run(it) }

        // When
        val cast = castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints)
        val actual = ARENA_RULES.runFrame(cast, fight, ScriptedDice(emptyList())).next.take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `four darts at the weakest with a level 2 slot`() {
        // Given
        val fight = theWizardFacingTwoGoblins(aWizard(3))
        val expected = listOf(GOBLIN_2 to 5, GOBLIN to 2, GOBLIN to 2)

        // When
        val actual =
            fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints, slot = 2), 4, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of goblins with equal hit points the first in the initiative order is the weakest`() {
        // Given
        val fight = theWizardFacingTwoGoblins(goblin = 4)
        val expected = listOf(GOBLIN to 2, GOBLIN to 2, GOBLIN_2 to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart sent at the weakest passes over the goblin that has the wizard charmed`() {
        // Given
        val charmed = aWizard(1).copy(effects = listOf(given(Condition.Charmed, by = GOBLIN_2)))
        val fight = theWizardFacingTwoGoblins(charmed)
        val expected = listOf(GOBLIN to 2, GOBLIN to 2, GOBLIN to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts picked one by one strike in the order picked`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val picked = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN_2, GOBLIN, GOBLIN_2))
        val expected = listOf(GOBLIN_2 to 2, GOBLIN to 3, GOBLIN_2 to 4)

        // When
        val actual = fight.played(picked, 1, 2, 3).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart at a goblin an earlier dart dropped goes to no other goblin, its damage lost`() {
        // Given: a third goblin, with 6 Hit Points, on 4,4, last in the order
        val fight = theWizardFacingTwoGoblins(others = arrayOf(aGoblin(GOBLIN_3, hp = 6) to Square(4, 4)))
        val picked = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN_2, GOBLIN_2, GOBLIN))
        val expected = listOf(GOBLIN_2 to 5, GOBLIN to 2)

        // When
        val actual = fight.played(picked, 4, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every dart after the first at a goblin it drops is lost, with other goblins standing`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val picked = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN_2, GOBLIN_2, GOBLIN_2))
        val expected = listOf(GOBLIN_2 to 5)

        // When
        val actual = fight.played(picked, 4, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in fog a dart sent at the weakest passes over the goblin the party does not see`() {
        // Given: the weakest goblin in the dark room's darkness, in the open but unseen
        val fight = aFoggedFight(
            aWizard(1) to Square(2, 3), aGoblin(hp = 3) to Square(2, 6), aGoblin(GOBLIN_2, hp = 6) to Square(2, 2),
            aGoblin(GOBLIN_3) to Square(3, 2), rows = THE_DARK_ROOM,
        )
        val expected = listOf(GOBLIN_2 to 2, GOBLIN_2 to 2, GOBLIN_3 to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart sent at the weakest passes over a goblin beyond the spell's 120 feet`() {
        // Given: a goblin at 1 Hit Point 125 feet off
        val fight = anArena(
            aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 1) to Square(5, 30),
            terrain = openGround(40, 40),
        )
        val expected = listOf(GOBLIN to 2, GOBLIN to 2, GOBLIN to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart sent at the weakest reaches a goblin 120 feet off`() {
        // Given
        val fight = anArena(
            aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 1) to Square(5, 29),
            terrain = openGround(40, 40),
        )
        val expected = listOf(GOBLIN_2 to 2, GOBLIN to 2, GOBLIN to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts left once the last goblin drops strike nothing and roll nothing`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin(hp = 3) to Square(5, 4))
        val expected = listOf(GOBLIN to 5)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN), 4).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting it gives the wizard's hiding away before the darts strike`() {
        // Given
        val fight = theWizardFacingTwoGoblins(aWizard(1).copy(effects = hiding(PLAYER)))
        val expected = listOf(
            THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, Occurrence.Own(DndEvent.EffectEnded(PLAYER, HIDE, null)),
        )

        // When
        val actual = ARENA_RULES.runFrame(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN), fight, ScriptedDice(emptyList())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting it ends what a spell cast ends on the wizard`() {
        // Given
        val veiled = ActiveEffect(
            ActiveEffect.Source.of("test:veil"), GOBLIN, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded,
            endedBy = setOf(Deed.SpellCast),
        )
        val fight = theWizardFacingTwoGoblins(aWizard(1).copy(effects = listOf(veiled)))
        val expected = listOf(THE_ACTION_SPENT, slotSpent(1), THE_TURNS_SLOT, Occurrence.Own(DndEvent.EffectRanOut(PLAYER, veiled)))

        // When
        val actual = ARENA_RULES.runFrame(castingSpell(MAGIC_MISSILE_ID, AT_THE_GOBLIN), fight, ScriptedDice(emptyList())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart's damage drops a goblin as any damage does`() {
        // Given
        val fight = theWizardFacingTwoGoblins()
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN_2, 5, critical = false, massive = false, type = DamageType.Force)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN_2)),
        )

        // When
        val actual = fight.played(dart(GOBLIN_2), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart at a goblin already down rolls nothing`() {
        // Given
        val fight = theWizardFacingTwoGoblins(goblin = 0, hurtGoblin = 0)
        val expected = Played(emptyList(), fight)

        // When
        val actual = fight.played(dart(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart sent at the weakest passes over a goblin behind total cover`() {
        // Given
        val fight = anArena(
            aWizard(1) to Square(1, 2), aGoblin(hp = 3) to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 8),
            terrain = A_WALL_BETWEEN,
        )
        val expected = listOf(GOBLIN_2 to 2, GOBLIN_2 to 2, GOBLIN_2 to 2)

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 1, 1).struck()

        // Then
        assertEquals(expected, actual)
    }
}
