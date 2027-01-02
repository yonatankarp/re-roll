package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A monk of Dexterity 16 hit by the goblin (DodgeFixture) at Monk 12, with Deflect Attacks (granted at 3, against
// Bludgeoning, Piercing or Slashing), and at Monk 13, with Deflect Energy too, which gives Deflect Attacks' cut against
// any type in its place. The cut, 1d10 plus the Dexterity modifier, 3, and the Monk level, comes off the attack's total
// damage against the monk: on a hit of Slashing and Fire, the Fire too.

private val PLAYER = ActorId.PLAYER

private val MONK: ContentId = requireNotNull(ContentId.parse("srd52:class/monk"))

private val DEFLECT_ATTACKS: Feature.Id = featureId("deflect-attacks")

private val THE_CUT = Amount(
    Amount.Rolled(DiceExpression.of("1d10"), null),
    Formula(0, listOf(Formula.Term.AbilityMod(Ability.Dexterity), Formula.Term.ClassLevel(MONK, Formula.Term.ClassLevel.Portion.Whole, 1)), null),
)

private val DEFLECTING = Feature(
    DEFLECT_ATTACKS, "Deflect Attacks",
    listOf(Passive.CutsAHit(THE_CUT, setOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing))), null, emptyList(),
)

private val DEFLECT_ENERGY = Feature(
    featureId("deflect-energy"), "Deflect Energy", listOf(Passive.ReplacesACut(DEFLECT_ATTACKS, Passive.CutsAHit(THE_CUT, emptySet()))), null, emptyList(),
)

private val A_MONK = characterClass(MONK.toString(), grants = mapOf(Level.of(3) to listOf(DEFLECTING), Level.of(13) to listOf(DEFLECT_ENERGY)))

/** A monk granted Uncanny Dodge beside Deflect Attacks at 3. */
private val A_DODGING_MONK = characterClass(
    MONK.toString(),
    grants = mapOf(Level.of(3) to listOf(Feature(UNCANNY_DODGE, "Uncanny Dodge", listOf(Passive.HalvesAHit), null, emptyList()), DEFLECTING)),
)

/** The [monk] at [level], struck by [goblin]. */
private fun theMonkAt(level: Int, goblin: Actor = aGoblin(hp = 30), monk: CharacterClass = A_MONK) = theGoblinStriking(
    thePlayerPlaying(
        buildOf(abilityScores(10, 14, 12, 10, 14, 10), SOLDIER, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1), levels(monk, level)).built(),
    ).copy(hp = 40),
    goblin,
)

private fun part(type: DamageType, amount: Int) = Trigger.DamageRolled.Part(type, amount)

/** What the monk is offered on [parts] of the goblin's hit, the damage dealt (parts cut to nothing left out), and the faces left undrawn. */
private data class Outcome(val offered: List<Option.Id>, val dealt: List<Pair<Int, DamageType?>>, val left: List<Int>)

/** The goblin's hit of [parts] offered to the monk in [fight], deflected where it is offered, on dice showing [faces]. */
private fun struck(fight: DndState, vararg parts: Trigger.DamageRolled.Part, faces: List<Int>): Outcome {
    val dice = ScriptedDice(faces)
    val trigger = Trigger.DamageRolled(PLAYER, GOBLIN, parts.toList(), theScimitarHitting())
    val asked = RIDER_RULES.runFrame(DndFrame.OfferReaction(trigger), fight, dice)
    val offered = asked.asked?.options?.map { it.id }.orEmpty()
    val landed = if (asked.asked == null) asked else RIDER_RULES.runFrame(DndFrame.React(PLAYER, Reaction.Feature(DEFLECT_ATTACKS), trigger), fight, dice)
    val dealt = landed.own.filterIsInstance<DndEvent.Damaged>().filter { it.amount > 0 }.map { it.amount to it.type }
    return Outcome(offered, dealt, dice.left)
}

private val DEFLECT_OR_TAKE = listOf(Option.Id("feature:$DEFLECT_ATTACKS"), Option.Id("decline"))

class DeflectEnergyTest {
    @Test
    fun `at monk 12 a slashing and fire hit is deflected, the cut taken off the fire too`() {
        // Given: 6 Slashing and 20 Fire, cut by 1, 3 and 12: 16, all the Slashing and 10 of the Fire
        val expected = Outcome(DEFLECT_OR_TAKE, listOf(10 to DamageType.Fire), emptyList())

        // When
        val actual = struck(theMonkAt(12), part(DamageType.Slashing, 6), part(DamageType.Fire, 20), faces = listOf(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at monk 12 a fire and slashing hit is deflected for its slashing, the cut taken off the fire first`() {
        // Given: 20 Fire and 6 Slashing, cut by 1, 3 and 12: 16, all of it off the Fire
        val expected = Outcome(DEFLECT_OR_TAKE, listOf(4 to DamageType.Fire, 6 to DamageType.Slashing), emptyList())

        // When
        val actual = struck(theMonkAt(12), part(DamageType.Fire, 20), part(DamageType.Slashing, 6), faces = listOf(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at monk 13 a slashing and fire hit is offered deflect attacks once, its cut taken once`() {
        // Given: cut by 1, 3 and 13: 17, all the Slashing and 11 of the Fire
        val expected = Outcome(DEFLECT_OR_TAKE, listOf(9 to DamageType.Fire), emptyList())

        // When
        val actual = struck(theMonkAt(13), part(DamageType.Slashing, 6), part(DamageType.Fire, 20), faces = listOf(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at monk 12 a fire hit alone is offered nothing and lands as rolled`() {
        // Given
        val expected = Outcome(emptyList(), listOf(20 to DamageType.Fire), emptyList())

        // When
        val actual = struck(theMonkAt(12), part(DamageType.Fire, 20), faces = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at monk 13 a fire hit alone is offered deflect attacks and cut`() {
        // Given: cut by 1, 3 and 13: 17
        val expected = Outcome(DEFLECT_OR_TAKE, listOf(3 to DamageType.Fire), emptyList())

        // When
        val actual = struck(theMonkAt(13), part(DamageType.Fire, 20), faces = listOf(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk that can't see the goblin is still offered deflect attacks`() {
        // Given: the goblin Invisible; 6 Slashing cut by 1, 3 and 12: 16, all of it
        val fight = theMonkAt(12, aGoblin(hp = 30, effects = listOf(given(Condition.Invisible, GOBLIN))))
        val expected = Outcome(DEFLECT_OR_TAKE, emptyList(), emptyList())

        // When
        val actual = struck(fight, part(DamageType.Slashing, 6), faces = listOf(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with uncanny dodge too who deflects the hit takes the cut, not half`() {
        // Given: 30 Slashing cut by 1, 3 and 3: 7, where halving would leave 15
        val expected = listOf(23 to DamageType.Slashing)

        // When
        val actual = struck(theMonkAt(3, monk = A_DODGING_MONK), part(DamageType.Slashing, 30), faces = listOf(1)).dealt

        // Then
        assertEquals(expected, actual)
    }
}
