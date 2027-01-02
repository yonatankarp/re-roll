package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.conditionFrom
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The checks of a guided creature, the made-up fighter of HandyFixture: 1d4 rolled after the d20 and added to its checks
// with the skill guided, and to no other roll. Wisdom +1 and proficiency +2 make its Perception +3. The scripted dice
// show the d20s first, then the d4; a die left over was never rolled.

private val RELIABLE = Feature(
    featureId("reliable-talent"), "Reliable Talent", listOf(Passive.CheckFloor(D20Face.of(10))), null, emptyList(),
)
private val NOTHING_SPECIAL = Feature(featureId("plain"), "Plain", emptyList(), null, emptyList())
private val ANOTHER_CASTER = ActorId("c9")
private val PERCEPTION_AT_15 = DndCheck.OfSkill(Skill.Perception, Dc.of(15))
private val WISDOM_AT_15 = DndCheck.OfAbility(Ability.Wisdom, Dc.of(15))

private fun aFighterUnder(vararg effects: ActiveEffect, feature: Feature = NOTHING_SPECIAL): DndState =
    aFighterWith(feature).withPlayer { it.copy(effects = effects.toList()) }

class GuidanceRollTest {
    @Test
    fun `guidance adds a d4 rolled after the d20 to a check with its skill`() {
        // Given
        val expected = rolled(PERCEPTION_AT_15, natural = 8, total = 14)

        // When
        val actual = checkedOn(aFighterUnder(guidedIn(Skill.Perception)), PERCEPTION_AT_15, 8, 3).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guidance in another skill adds nothing and rolls nothing`() {
        // Given
        val expected = rolled(PERCEPTION_AT_15, natural = 8, total = 11) to listOf(d20(8))

        // When
        val actual = checkedOn(aFighterUnder(guidedIn(Skill.Stealth)), PERCEPTION_AT_15, 8, 3).let { it.events.first() to it.rolls }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check of an ability alone gains nothing from guidance`() {
        // Given
        val expected = rolled(WISDOM_AT_15, natural = 8, total = 9) to listOf(d20(8))

        // When
        val actual = checkedOn(aFighterUnder(guidedIn(Skill.Perception)), WISDOM_AT_15, 8, 3).let { it.events.first() to it.rolls }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two casters' guidance in one skill adds one d4`() {
        // Given
        val guided = aFighterUnder(guidedIn(Skill.Perception), guidedIn(Skill.Perception, ANOTHER_CASTER))
        val expected = rolled(PERCEPTION_AT_15, natural = 8, total = 14)

        // When
        val actual = checkedOn(guided, PERCEPTION_AT_15, 8, 3, 4).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two casters' guidance in two skills adds to a check with either`() {
        // Given
        val guided = aFighterUnder(guidedIn(Skill.Stealth), guidedIn(Skill.Perception, ANOTHER_CASTER))
        val expected = rolled(PERCEPTION_AT_15, natural = 8, total = 14)

        // When
        val actual = checkedOn(guided, PERCEPTION_AT_15, 8, 3).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under bless and guidance only guidance adds to a check`() {
        // Given
        val guided = aFighterUnder(*blessedBy(ANOTHER_CASTER).toTypedArray(), guidedIn(Skill.Perception))
        val expected = rolled(PERCEPTION_AT_15, natural = 8, total = 14)

        // When
        val actual = checkedOn(guided, PERCEPTION_AT_15, 8, 3, 4).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage both d20s are rolled before the d4`() {
        // Given
        val poisoned = aFighterUnder(conditionFrom(Condition.Poisoned), guidedIn(Skill.Perception))
        val expected = rolled(PERCEPTION_AT_15, natural = 4, total = 9, setAside = 12)

        // When
        val actual = checkedOn(poisoned, PERCEPTION_AT_15, 12, 4, 2).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 4 that counts as 10 gains the d4 too`() {
        // Given
        val reliable = aFighterUnder(guidedIn(Skill.Perception), feature = RELIABLE)
        val expected = rolled(PERCEPTION_AT_15, natural = 4, total = 15, counted = 10)

        // When
        val actual = checkedOn(reliable, PERCEPTION_AT_15, 4, 2).events.first()

        // Then
        assertEquals(expected, actual)
    }
}
