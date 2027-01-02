package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a Ranger's and a Champion's later features still do in a form, by what the form keeps: Survivor's Advantage on
// Death Saving Throws and its 20 from an 18, Foe Slayer's d10 for Hunter's Mark, Tireless' level of Exhaustion off a
// Short Rest and Colossus Slayer's d8 on a wounded foe. The druid of the forms' fixtures, each given as a class feature,
// in the SRD wolf's form, keeping what Wild Shape keeps (its mind, features and proficiencies) or its mind and
// proficiencies alone. It has nothing that adds to its saves, so a Death Saving Throw totals its d20.

private val PLAYER = ActorId.PLAYER

private val KEEPING_NO_FEATURES = setOf(Kept.Mind, Kept.Proficiencies)

private fun aClassFeature(name: String, passive: Passive) = Feature(featureId("test-$name"), name, listOf(passive), null, emptyList())

/** The druid in the wolf's form, keeping [keeps], its class giving [feature]. */
private fun theDruidKnowing(feature: Feature, keeps: Set<Kept>, hp: Int = THE_DRUID.maxHp): Actor =
    theDruidIn(WOLF_FORM, keeps = keeps, hp = hp, build = aDruid(others = listOf(feature)))

/** The dying druid's Death Saving Throw on the dice named. */
private fun theDeathSaveOf(druid: Actor, vararg faces: Int): List<Occurrence<DndEvent>> =
    druid.deathSaving(DndState(listOf(druid)), ScriptedDice(faces.toList()), FORMS_RULEBOOK)

private val ADVANTAGED_DEATH_SAVES = aClassFeature("steady-breath", Passive.DeathSaveAdvantage)

private val TWENTY_FROM_EIGHTEEN = aClassFeature("last-stand", Passive.DeathSaveTwenty(D20Face.of(18)))

/** The marks the druid leaves on a goblin it marked with Hunter's Mark's d6. */
private fun theMarksLeftBy(druid: Actor): List<Modifier.Marked> = aGoblin(effects = listOf(MARKED_BY_THE_RANGER)).marksBy(druid)

/** The changes of Exhaustion as the druid, with 2 levels of it, finishes a Short Rest alone. */
private fun theExhaustionEasedOf(keeps: Set<Kept>): List<Occurrence<DndEvent>> {
    val run = aRunAs(SRD_FIGHTER).withPlayer { it.copy(build = aDruid(others = listOf(TIRELESS)), exhaustion = Actor.Exhaustion.of(2)).inAWolfsForm(keeps) }
    return run.running(DndFrame.FinishRest(Rest.Short, run.restStart()), rules = ARENA_RULES).events.filter { (it as? Occurrence.Own)?.event is DndEvent.ExhaustionChanged }
}

/** The extra dice the druid's longsword hit deals a goblin at 3 of its 10 Hit Points. */
private fun theDiceOnAWoundedGoblinBy(druid: Actor): DiceExpression? = woundedFoeDamage(druid, LONGSWORD, aGoblin(hp = 3), FORMS_RULEBOOK)

class FormKeptRangerAndSurvivorFeaturesTest {
    @Test
    fun `the druid wild shaped into a wolf rolls a death save with advantage, a 3 and a 15 counting the 15`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(15), 15, setAside = face(3))))

        // When
        val actual = theDeathSaveOf(theDruidKnowing(ADVANTAGED_DEATH_SAVES, WILD_SHAPED, hp = 0), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features rolls a death save on one die, the 3`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(3), 3)))

        // When
        val actual = theDeathSaveOf(theDruidKnowing(ADVANTAGED_DEATH_SAVES, KEEPING_NO_FEATURES, hp = 0), 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf counts an 18 on a death save as a 20`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(20), 20, natural = face(18))))

        // When
        val actual = theDeathSaveOf(theDruidKnowing(TWENTY_FROM_EIGHTEEN, WILD_SHAPED, hp = 0), 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features counts an 18 on a death save as an 18`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.DeathSaveRolled(PLAYER, face(18), 18)))

        // When
        val actual = theDeathSaveOf(theDruidKnowing(TWENTY_FROM_EIGHTEEN, KEEPING_NO_FEATURES, hp = 0), 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf marks with foe slayer's d10`() {
        // Given
        val expected = listOf(Modifier.Marked(DiceExpression.of("1d10"), DamageType.Force))

        // When
        val actual = theMarksLeftBy(theDruidKnowing(FOE_SLAYER, WILD_SHAPED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features marks with hunter's mark's own d6`() {
        // Given
        val expected = listOf(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force))

        // When
        val actual = theMarksLeftBy(theDruidKnowing(FOE_SLAYER, KEEPING_NO_FEATURES))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf loses a level of exhaustion as a short rest ends`() {
        // Given
        val expected = listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, -1)))

        // When
        val actual = theExhaustionEasedOf(WILD_SHAPED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features loses no exhaustion as a short rest ends`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theExhaustionEasedOf(KEEPING_NO_FEATURES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid wild shaped into a wolf deals colossus slayer's d8 more on a wounded goblin`() {
        // Given
        val expected = DiceExpression.of("1d8")

        // When
        val actual = theDiceOnAWoundedGoblinBy(theDruidKnowing(COLOSSUS_SLAYER, WILD_SHAPED))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the druid in a wolf's form keeping no features deals nothing more on a wounded goblin`() {
        // Given
        val expected: DiceExpression? = null

        // When
        val actual = theDiceOnAWoundedGoblinBy(theDruidKnowing(COLOSSUS_SLAYER, KEEPING_NO_FEATURES))

        // Then
        assertEquals(expected, actual)
    }
}
