package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.values
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A druid's numbers in a form (#238 SH3): a dwarf druid of level 5 (Strength 8, Dexterity 12, Constitution 14,
// Intelligence 10, Wisdom 16, Charisma 10; proficiency bonus 3; proficient in Intelligence and Wisdom saves), whose
// class feature resists Fire and sees 30 feet in the dark, in the fighter's chain mail with its shield, given a form
// directly. The SRD's wolf: Armor Class 12, Strength 14, Dexterity 15, Constitution 12, Intelligence 3, Wisdom 12,
// Charisma 6, proficiency bonus 2, Speed 40 feet, a Bite of +4, its senses not printed here.

private val THE_WOLF = Monster.Id(SRD_WOLF)
private val THE_SWARM = Monster.Id(A_SWARM)
private val DEXTERITY_SAVER = Monster.Id(testMonster("dexterity-saving"))
private val POISON_PROOF = Monster.Id(immuneTo(Condition.Poisoned))
private val DARK_SEER = Monster.Id(testMonster("darkvision"))

/**
 * The forms the druid takes: the wolf, the swarm of rats, a goblin proficient in Dexterity saves, one immune to
 * Poisoned and one printing Darkvision 60 ft.
 */
private val FORMS_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + SENSING_GOBLINS + listOf(THE_WOLF, THE_SWARM, DEXTERITY_SAVER, POISON_PROOF)
                .associateWith { requireNotNull(ARENA_RULEBOOK.monster(it)) },
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

private val HIDE_OF_EMBERS = Feature(
    featureId("test-hide-of-embers"), "Hide of Embers", listOf(Passive.Resistance(DamageType.Fire), Passive.Darkvision(30)), null, emptyList(),
)

private val A_DRUID = buildOf(
    base = abilityScores(8, 12, 14, 10, 16, 10),
    levels = levels(
        characterClass(
            "srd52:class/druid", savingThrows = setOf(Ability.Intelligence, Ability.Wisdom),
            grants = mapOf(Level.of(1) to listOf(HIDE_OF_EMBERS)),
        ),
        5,
    ),
    species = DWARF,
).built()

/** What Wild Shape keeps: the druid's mind, its features and its proficiencies. */
private val WILD_SHAPED = setOf(Kept.Mind, Kept.Features, Kept.Proficiencies)

/** The druid at [hp] in the fighter's gear, in [form], keeping [keeps]. */
private fun theDruidIn(form: Monster.Id, keeps: Set<Kept> = WILD_SHAPED, hp: Int = A_DRUID.maxHp): Actor {
    val effect = ActiveEffect(
        ActiveEffect.Source.of("test:effect"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Form(form, keeps)),
        ActiveEffect.Lasts.UntilEnded,
    )
    return thePlayer(SRD_FIGHTER).copy(build = A_DRUID, hp = hp, effects = listOf(effect))
}

class FormNumbersTest {
    @Test
    fun `a druid in a wolf's form has the wolf's armor class, not its chain mail and shield's`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = 12

        // When
        val actual = druid.armorClass(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form knows the wolf's bite and none of its weapons`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = listOf(KnownAction.Id.Printed(0) to 4)

        // When
        val actual = druid.knownActions(FORMS_RULEBOOK).map { it.id to it.attack.bonus }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a swarm's form at 10 hit points is bloodied by its own maximum and bites with one die`() {
        // Given: the swarm's own maximum is 14, so 10 is not Bloodied by it; the druid's is above 20.
        val druid = theDruidIn(THE_SWARM, hp = 10)
        val expected = DiceExpression(1, Die.D4)

        // When
        val actual = druid.knownActions(FORMS_RULEBOOK).single().attack.damage.single().amount.diceFor(druid.numbers(FORMS_RULEBOOK))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form walks at the wolf's 40 feet`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = 40

        // When
        val actual = druid.walkingSpeed(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its mind has the wolf's strength, dexterity and constitution and its own mind`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = listOf(14, 15, 12, 10, 16, 10)

        // When
        val actual = druid.numbers(FORMS_RULEBOOK).abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping nothing has the wolf's mind too`() {
        // Given
        val druid = theDruidIn(THE_WOLF, keeps = emptySet())
        val expected = listOf(14, 15, 12, 3, 12, 6)

        // When
        val actual = druid.numbers(FORMS_RULEBOOK).abilities.values()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form grapples at the wolf's DC`() {
        // Given: 8, the wolf's Strength modifier of 2 and its proficiency bonus of 2.
        val druid = theDruidIn(THE_WOLF)
        val expected = Dc.of(12)

        // When
        val actual = druid.unarmedDc(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features resists fire by its class feature and not poison by its dwarf traits`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = listOf(true, false)

        // When
        val actual = listOf(DamageType.Fire, DamageType.Poison).map { druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no features resists neither fire nor poison`() {
        // Given
        val druid = theDruidIn(THE_WOLF, keeps = emptySet())
        val expected = listOf(false, false)

        // When
        val actual = listOf(DamageType.Fire, DamageType.Poison).map { druid.damageResponse(FORMS_RULEBOOK).resistsOrIsImmuneTo(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin immune to the poisoned condition is immune to it`() {
        // Given
        val druid = theDruidIn(POISON_PROOF)
        val expected = true

        // When
        val actual = druid.immuneTo(Condition.Poisoned, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its features sees 30 feet in the dark by its class feature, not 120 by its dwarf traits`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = Senses(30, 0, 0)

        // When
        val actual = druid.senses(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in the form of a goblin printing darkvision 60 feet sees that far, beyond its class feature's 30`() {
        // Given
        val druid = theDruidIn(DARK_SEER)
        val expected = Senses(60, 0, 0)

        // When
        val actual = druid.senses(FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping its proficiencies saves on wisdom with its own modifier and proficiency bonus`() {
        // Given: Wisdom 16's 3 and its proficiency bonus of 3, over the wolf's 1.
        val druid = theDruidIn(THE_WOLF)
        val expected = 6

        // When
        val actual = druid.saveBonus(Ability.Wisdom, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form keeping no proficiencies saves on wisdom with its modifier alone`() {
        // Given: its mind kept, Wisdom 16's 3, over the wolf's 1.
        val druid = theDruidIn(THE_WOLF, keeps = setOf(Kept.Mind))
        val expected = 3

        // When
        val actual = druid.saveBonus(Ability.Wisdom, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a dexterity-saving goblin's form saves on dexterity with the goblin's higher bonus`() {
        // Given: the goblin's Dexterity 15's 2 and its proficiency bonus of 2, over the druid's own 2 from that score.
        val druid = theDruidIn(DEXTERITY_SAVER)
        val expected = 4

        // When
        val actual = druid.saveBonus(Ability.Dexterity, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid in a wolf's form checks strength with the wolf's strength`() {
        // Given
        val druid = theDruidIn(THE_WOLF)
        val expected = 2

        // When
        val actual = druid.checkBonus(Ability.Strength, null, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
