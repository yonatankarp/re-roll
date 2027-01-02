package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.spellcasting.FIREBALL
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Damage that comes by no hit and no spell's save calls for a save to keep Concentration too: DC 10, or half the damage
// when that is more (0970-concentration.md). The dart, the half of a missed cantrip, the graze, the acid at the end of a
// turn, an object's burst, a fit of laughter and a monster's sure bolt each hurt a creature concentrating on a Hold.

private val PLAYER = ActorId.PLAYER
private val HOLD = ActiveEffect.Source.of("test:spell/hold")

private fun Actor.holding() = copy(concentratingOn = HOLD)

private fun keeping(creature: ActorId, dc: Int = 10) = DndFrame.ConcentrationSave(creature, Dc.of(dc))

/** The saves to keep Concentration [frame] leaves to make, on dice showing [faces]. */
private fun DndState.savesToKeepConcentration(frame: DndFrame, vararg faces: Int, rules: DndSystem = ARENA_RULES): List<DndFrame> =
    rules.runFrame(frame, this, ScriptedDice(faces.toList())).next.runs().filterIsInstance<DndFrame.ConcentrationSave>()

private fun List<Next<DndFrame, DndResume>>.runs(): List<DndFrame> = filterIsInstance<Next.Run<DndFrame>>().map { it.frame }

private val A_DART = DndFrame.Dart(PLAYER, MAGIC_MISSILE_ID, DndFrame.Dart.Aimed.At(GOBLIN))

/** A crate of 1 Hit Point on 5,4 that bursts 10 feet out: a Dexterity save against DC 15, or [dice] of Lightning. */
private fun aBurstingCrate(dice: DiceExpression) = MapObject(
    THE_CRATE, setOf(Square(5, 4)), 15, 1, emptySet(), emptySet(), emptySet(), null, false,
    MapObject.Burst(10, Ability.Dexterity, Dc.of(15), dice, DamageType.Lightning, half = false),
)

/** The fighter on 5,5 beside a crate bursting for [dice], the goblin [goblin] on 7,4. */
private fun besideTheCrate(fighter: Actor, goblin: Actor, dice: DiceExpression = DiceExpression(2, Die.D6)): DndState =
    anArenaWith(listOf(Combat.Thing(aBurstingCrate(dice), 1)), fighter to Square(5, 5), goblin to Square(7, 4))

private val MENDER = ActorId("mender")
private val BOLTING = DndFrame.TakeAction(MENDER, TurnChoice.Use(KnownAction.Id.Printed(1), PLAYER, thePlayer(SRD_FIGHTER).looks(ARENA_RULEBOOK)))

/** The mender printed as [statBlock], its turn, 20 feet from the fighter concentrating at [hp] Hit Points. */
private fun aMenderFacingAConcentratingFighter(statBlock: ContentId, hp: Int = 50): DndState =
    anArena(fighter(MENDER, Actor.Side.Enemy, hp = 30, statBlock = statBlock) to Square(5, 1), thePlayer(SRD_FIGHTER, hp = hp).holding() to Square(5, 5))

private val SMASHING = DndFrame.TakeAction(PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE))

class EveryDamageTestsConcentrationTest {
    @Test
    fun `each dart of magic missile calls for a save of its own, before the next dart strikes`() {
        // Given: three darts of 2, 3 and 4 at the goblin, its saves showing 20, 20 and 20
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin(hp = 50).holding() to Square(5, 4))
        val expected = listOf("hurt 2", "save", "hurt 3", "save", "hurt 4", "save")

        // When
        val actual = fight.played(castingSpell(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.LowestHitPoints), 1, 20, 2, 20, 3, 20).events
            .mapNotNull { (it as? Occurrence.Own)?.event }.mapNotNull { event ->
                when (event) {
                    is DndEvent.Damaged -> "hurt ${event.amount}"
                    is DndEvent.RollReported -> "save"
                    else -> null
                }
            }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart at a goblin not concentrating calls for no save`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = emptyList<DndFrame>()

        // When
        val actual = fight.savesToKeepConcentration(A_DART, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart that drops a concentrating goblin ends its concentration with no roll`() {
        // Given: 2 Force at a goblin of 2 Hit Points, and no die left for a save
        val fight = anArena(aWizard(1) to Square(5, 5), aGoblin(hp = 2).holding() to Square(5, 4))
        val expected = listOf(DndEvent.ConcentrationEnded(GOBLIN))

        // When
        val actual = fight.played(A_DART, 1).events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.ConcentrationEnded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half the damage of an evoker's missed cantrip calls for the save before the fight is looked at`() {
        // Given: 7 Fire, halved to 3
        val fight = anArena(anEvoker() to Square(5, 5), aGoblin().holding() to Square(5, 4))
        val expected = listOf(keeping(GOBLIN), DndFrame.CheckCombatEnd)

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ApplyMiss(PLAYER, CAST_FIRE_BOLT, GOBLIN), fight, ScriptedDice(listOf(7))).next.runs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missed cantrip whose half comes to nothing calls for no save`() {
        // Given: 1 Fire, halved to 0
        val fight = anArena(anEvoker() to Square(5, 5), aGoblin().holding() to Square(5, 4))
        val expected = emptyList<DndFrame>()

        // When
        val actual = fight.savesToKeepConcentration(DndFrame.ApplyMiss(PLAYER, CAST_FIRE_BOLT, GOBLIN), 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a greatsword's graze calls for the save before the fight is looked at`() {
        // Given
        val fight = aFighterWithA("greatsword", aGoblin().holding())
        val expected = listOf(keeping(GOBLIN), DndFrame.CheckCombatEnd)

        // When
        val actual = fight.masteryOfTheMiss(swinging("greatsword")).second.runs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid at the end of its turn calls for the save before the fight is looked at`() {
        // Given: the goblin's turn ending, 2d4 of Acid showing 3 and 3
        val goblin = aGoblin(effects = listOf(acidFrom())).holding()
        val fight = anArena(aWizard(1) to Square(5, 5), goblin to Square(5, 2), index = 1)
        val expected = listOf(keeping(GOBLIN), DndFrame.CheckCombatEnd)

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TurnEndDamage(GOBLIN, ACID_BURNING), fight, ScriptedDice(listOf(3, 3))).next.runs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each creature a bursting crate hurts saves, in the order it hurt them, before the smasher's turn goes on`() {
        // Given: an attack of 15 and 2, 2d6 showing 3 and 3, both Dexterity saves failed on 1
        val fight = besideTheCrate(thePlayer(SRD_FIGHTER).holding(), aGoblin(hp = 50).holding())
        val expected = listOf(keeping(PLAYER), keeping(GOBLIN)) + DONE_ACTING.runs()

        // When
        val actual = TACTIC_RULES.runFrame(SMASHING, fight, ScriptedDice(listOf(15, 2, 3, 3, 1, 1))).next.runs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that saves against the burst and takes nothing makes no save to keep concentration`() {
        // Given: the fighter fails on 1, the goblin saves on 20 and takes nothing of a burst that isn't halved
        val fight = besideTheCrate(thePlayer(SRD_FIGHTER).holding(), aGoblin(hp = 50).holding())
        val expected = listOf<DndFrame>(keeping(PLAYER))

        // When
        val actual = fight.savesToKeepConcentration(SMASHING, 15, 2, 3, 3, 1, 20, rules = TACTIC_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst of 23 calls for a save against half of it, rounded down`() {
        // Given: 4d6 showing 6, 6, 6 and 5, the fighter not concentrating
        val fight = besideTheCrate(thePlayer(SRD_FIGHTER, hp = 50), aGoblin(hp = 50).holding(), DiceExpression(4, Die.D6))
        val expected = listOf<DndFrame>(keeping(GOBLIN, dc = 11))

        // When
        val actual = fight.savesToKeepConcentration(SMASHING, 15, 2, 6, 6, 6, 5, 1, 1, rules = TACTIC_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of two types from one failed save calls for one save, against half of them together`() {
        // Given: 20 Fire and 10 Radiant in one instance, the goblin's save against them failed on 1
        val fight = anArena(aWizardOnlyKnowing(FIREBALL, 5, 30) to Square(5, 5), aGoblin(hp = 200).holding() to Square(5, 2))
        val burning = DndFrame.SavesAgainst(
            PLAYER, FIREBALL.id, mapOf(DamageType.Fire to 20, DamageType.Radiant to 10), listOf(GOBLIN), emptyList(),
        )
        val expected = listOf<DndFrame>(keeping(GOBLIN, dc = 15))

        // When
        val actual = fight.savesToKeepConcentration(burning, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster's one sure dart calls for the save before its turn goes on`() {
        // Given
        val fight = aMenderFacingAConcentratingFighter(A_ONE_DART_MENDER)
        val expected = listOf(keeping(PLAYER)) + doneActing(MENDER).runs()

        // When
        val actual = ARENA_RULES.runFrame(BOLTING, fight, ScriptedDice(listOf(2))).next.runs()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two sure darts at the same fighter call for a save each`() {
        // Given
        val fight = aMenderFacingAConcentratingFighter(A_TWO_DART_MENDER)
        val expected = listOf<DndFrame>(keeping(PLAYER), keeping(PLAYER))

        // When
        val actual = fight.savesToKeepConcentration(BOLTING, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first of two sure darts dropping a concentrating fighter ends its concentration with no roll`() {
        // Given: 3 Force at a fighter of 3 Hit Points, and no die left for the second dart or a save
        val fight = aMenderFacingAConcentratingFighter(A_TWO_DART_MENDER, hp = 3)
        val expected = listOf(DndEvent.ConcentrationEnded(PLAYER))

        // When
        val actual = fight.played(DndFrame.SureDone(MENDER, KnownAction.Id.Printed(1), PLAYER), 2).events
            .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.ConcentrationEnded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fit of laughter calls for a save of its own beside the one for the damage that set it off`() {
        // Given: 2d4 of Acid showing 1 and 1, the save against laughing failed on 5, 1d10 of Psychic showing 2
        val fight = aSickFighter(1, infected(HOWLS)).fighting(ROADSIDE_FIGHT, "start-0", RULES_WITH_DISEASES)
            .withPlayer { it.copy(effects = listOf(acidFrom(ROADSIDE_GOBLIN_1))).holding() }
        val expected = listOf<DndFrame>(keeping(PLAYER), keeping(PLAYER))

        // When
        val actual = fight.savesToKeepConcentration(DndFrame.TurnEndDamage(PLAYER, ACID_BURNING), 1, 1, 5, 2, rules = RULES_WITH_DISEASES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage whose laughter is held off calls for one save`() {
        // Given: the save against laughing made on 20
        val fight = aSickFighter(1, infected(HOWLS)).fighting(ROADSIDE_FIGHT, "start-0", RULES_WITH_DISEASES)
            .withPlayer { it.copy(effects = listOf(acidFrom(ROADSIDE_GOBLIN_1))).holding() }
        val expected = listOf<DndFrame>(keeping(PLAYER))

        // When
        val actual = fight.savesToKeepConcentration(DndFrame.TurnEndDamage(PLAYER, ACID_BURNING), 1, 1, 20, rules = RULES_WITH_DISEASES)

        // Then
        assertEquals(expected, actual)
    }
}
