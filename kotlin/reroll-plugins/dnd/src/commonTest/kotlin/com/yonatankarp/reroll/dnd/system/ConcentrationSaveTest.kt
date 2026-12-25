package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.turnPassed
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Keeping Concentration on Bless through a goblin's hits: the cleric (Constitution +2) on 5,5 has blessed itself and its
// ally on 6,5, and the goblin on 5,4 hits it with its shortbow (1d6 + 2).

private val PLAYER = ActorId.PLAYER

/** The cleric concentrating on the Bless it cast in the first round on itself and its ally, on the goblin's turn. */
private fun aBlessedClericHitByAGoblin(cleric: Actor = aCleric(1), round: Int = 1): DndState = anArena(
    cleric.copy(effects = blessedBy(PLAYER), concentratingOn = BLESSING) to Square(5, 5),
    anAlly().copy(effects = blessedBy(PLAYER)) to Square(6, 5),
    aGoblin() to Square(5, 4),
).atTurnOf(GOBLIN, round)

private val THE_HIT = DndFrame.ApplyHit(GOBLIN, GOBLIN_SHORTBOW, PLAYER, critical = false, edge = Edge.None)

private fun theClericTaking(damage: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(PLAYER, damage, false, false, DamageType.Piercing))

private fun theClericSaving(natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(PLAYER, Ability.Constitution, 10, natural, total))

private val CONCENTRATION_LOST: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationEnded(PLAYER))

class ConcentrationSaveTest {
    @Test
    fun `a hit on the concentrating cleric is followed by its constitution save before the fight is looked at`() {
        // Given
        val fight = aBlessedClericHitByAGoblin()
        val expected = listOf(DndFrame.ConcentrationSave(PLAYER, Dc.of(10)), DndFrame.CheckCombatEnd)

        // When
        val actual = ARENA_RULES.runFrame(THE_HIT, fight, ScriptedDice(listOf(3))).next.map {
            when (it) {
                is Next.Run -> it.frame
                is Next.Ask -> error("A hit asks nothing")
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a cleric concentrating on nothing is followed only by the fight being looked at`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), anAlly() to Square(6, 5), aGoblin() to Square(5, 4)).atTurnOf(GOBLIN)
        val expected = listOf(DndFrame.CheckCombatEnd)

        // When
        val actual = ARENA_RULES.runFrame(THE_HIT, fight, ScriptedDice(listOf(3))).next.map {
            when (it) {
                is Next.Run -> it.frame
                is Next.Ask -> error("A hit asks nothing")
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric keeps concentration with its bless die on the save`() {
        // Given
        val fight = aBlessedClericHitByAGoblin()
        val expected = listOf(theClericTaking(5), theClericSaving(9, 13))

        // When
        val actual = fight.played(THE_HIT, 3, 9, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric saving at exactly 10 keeps concentration`() {
        // Given
        val fight = aBlessedClericHitByAGoblin()
        val expected = listOf(theClericTaking(5), theClericSaving(6, 10))

        // When
        val actual = fight.played(THE_HIT, 3, 6, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric one short of 10 loses concentration`() {
        // Given
        val fight = aBlessedClericHitByAGoblin()
        val expected = listOf(theClericTaking(5), theClericSaving(6, 9), CONCENTRATION_LOST)

        // When
        val actual = fight.played(THE_HIT, 3, 6, 1).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `losing concentration ends bless on its ally too`() {
        // Given
        val fight = aBlessedClericHitByAGoblin()
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.played(THE_HIT, 3, 5, 1).state.actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops the cleric ends its concentration with no save`() {
        // Given
        val fight = aBlessedClericHitByAGoblin(aCleric(1).copy(hp = 2))
        val expected = listOf(
            theClericTaking(7), Occurrence.Told(NarrativeEvent.ActorDowned(PLAYER)),
            CONCENTRATION_LOST,
        )

        // When
        val actual = fight.played(THE_HIT, 5).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric concentrating on nothing makes no save`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), anAlly() to Square(6, 5), aGoblin() to Square(5, 4)).atTurnOf(GOBLIN)
        val expected = listOf(theClericTaking(5))

        // When
        val actual = fight.played(THE_HIT, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save's dc is half the damage, rounded down, from 10 to 30`() {
        // Given
        val table = listOf(1 to 10, 2 to 10, 19 to 10, 20 to 10, 21 to 10, 22 to 11, 23 to 11, 59 to 29, 60 to 30, 61 to 30, 62 to 30, 100 to 30)
        val expected = table.map { (_, dc) -> Dc.of(dc) }

        // When
        val actual = table.map { (damage, _) -> concentrationDc(damage) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless runs out as the clerics turn starts in the eleventh round`() {
        // Given
        val fight = aBlessedClericHitByAGoblin(round = 10)
        val expected = emptyList<ActiveEffect>() to emptyList<ActiveEffect>()

        // When
        val after = fight.turnPassed()
        val actual = after.actors.getValue(PLAYER).effects to after.actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless still holds as the goblins turn starts in the tenth round`() {
        // Given
        val fight = aBlessedClericHitByAGoblin(round = 10).atTurnOf(ALLY, 10)
        val expected = blessedBy(PLAYER)

        // When
        val actual = fight.turnPassed().actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless cast in the second round runs out a minute on, in the twelfth`() {
        // Given
        val fight = anArena(aCleric(1) to Square(5, 5), anAlly() to Square(6, 5), aGoblin() to Square(5, 4)).atTurnOf(PLAYER, 2)
        val expected = blessedBy(PLAYER, ActiveEffect.RunsOut(PLAYER, 12))

        // When
        val actual = fight.played(DndFrame.CastAt(PLAYER, BLESS_ID, null, listOf(PLAYER))).state.actors.getValue(PLAYER).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save against 40 damage asks a concentration save at dc 20`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(PLAYER, Dc.of(20))))

        // When
        val actual = aGoblinsSaveAgainst(thePlayerPlaying(aFighterWith(), hp = 60), mapOf(DamageType.Fire to 40)).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save against 30 fire a concentrating hero resists asks the dc of the 15 it takes`() {
        // Given
        val resisting = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Fire)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val hero = thePlayerPlaying(aFighterWith(), hp = 60).copy(effects = listOf(resisting))
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(PLAYER, Dc.of(10))))

        // When
        val actual = aGoblinsSaveAgainst(hero, mapOf(DamageType.Fire to 30)).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the concentration save comes before the flight a failed save's rider leaves`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(PLAYER, Dc.of(10))), Next.Run(DndFrame.FleeFrom(PLAYER, GOBLIN)))

        // When
        val actual = aGoblinsSaveAgainst(
            thePlayerPlaying(aFighterWith(), hp = 60), mapOf(DamageType.Psychic to 5),
            DISSONANT_WHISPERS.id, Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction,
        ).next

        // Then
        assertEquals(expected, actual)
    }
}

// What follows the goblin's Wisdom save at DC 12 against [rolled] damage, halved on a success, that [target], on 5,5 and
// concentrating on Bless, fails on a d20 of 2, with [spell]'s [rider] on a failure.
private fun aGoblinsSaveAgainst(
    target: Actor,
    rolled: Map<DamageType, Int>,
    spell: Spell.Id? = null,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider? = null,
): Stepped {
    val state = anArena(aGoblin() to Square(5, 1), target.copy(concentratingOn = BLESSING) to Square(5, 5))
    return state.savedAgainst(
        state.actors.getValue(GOBLIN), Ability.Wisdom, rolled, SavedDamage.Half, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(2)),
        spell, rider, dc = Dc.of(12),
    )
}
