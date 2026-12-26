package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Invisibility with no roll and no save (`kind: automatic`, `applyCondition`): the Invisible condition
// held with Concentration for whole minutes, given to the monster itself or one of its side, ended by the deeds `endsOn`
// names. The made-up Fade below, after a Claw at place 0.

private const val INVISIBLE = "kind: applyCondition, condition: invisible, endsOn: spell, duration: { concentration: true, minutes: 60 }, " +
    "repeatSave: false, endsOnDamage: false"

private fun aFade(targeting: String = "{ self: true }", effect: String = INVISIBLE) =
    "{ name: Fade, activation: { cost: [bonusAction], targeting: $targeting, resolution: { kind: automatic, damage: [], effects: [{ $effect }] } } }"

private fun readWith(action: String) = aMonsterWith("actions: [$A_CLAW, $action]")

private fun givenBy(action: String): Monster.SureAction.Does.Gives? = readWith(action).monster.sureAction(1)?.does as? Monster.SureAction.Does.Gives

private fun toldOf(action: String) = readWith(action).notPlayed.map { it.at }

private fun at(key: String) = "actions.1.activation.$key"

class MonsterInvisibilityReadTest {
    @Test
    fun `invisibility on itself plays with its minutes and every deed the spell's ends on, told of nothing`() {
        // Given
        val expected = listOf(null, Condition.Invisible, 60, setOf(Deed.AttackRoll, Deed.DamageDealt, Deed.SpellCast), true, emptyList<NotPlayedYet>())

        // When
        val read = readWith(aFade())
        val gives = read.monster.sureAction(1)?.does as? Monster.SureAction.Does.Gives
        val actual = listOf(gives?.feet, gives?.condition, gives?.minutes, gives?.endedBy, read.monster.sureAction(1)?.bonusAction, read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `invisibility given by touch reaches one of its side within 5 feet`() {
        // Given
        val expected = 5

        // When
        val actual = givenBy(aFade(targeting = "{ creatures: 1, range: touch, side: ally }"))?.feet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `invisibility ending on an attack ends on the attack roll alone, and one naming no ending on no deed`() {
        // Given
        val expected = listOf(setOf(Deed.AttackRoll), emptySet())

        // When
        val actual = listOf(
            INVISIBLE.replace("endsOn: spell", "endsOn: attack"),
            INVISIBLE.replace("endsOn: spell, ", ""),
        ).map { givenBy(aFade(effect = it))?.endedBy }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece a sure invisibility does not play is told where it stands and leaves the action out`() {
        // Given
        val effect = "resolution.effects.0"
        val cases = listOf(
            INVISIBLE.replace("endsOn: spell", "endsOn: action") to at("$effect.endsOn"),
            INVISIBLE.replace("condition: invisible", "condition: stunned") to at("$effect.condition"),
            INVISIBLE.replace("{ concentration: true, minutes: 60 }", "{ minutes: 60 }") to at("$effect.duration"),
            INVISIBLE.replace("repeatSave: false", "repeatSave: true") to at("$effect.repeatSave"),
            "$INVISIBLE, hpAtMost: 150" to at("$effect.hpAtMost"),
        )
        val expected = cases.map { true to null }

        // When
        val actual = cases.map { (written, place) -> (place in toldOf(aFade(effect = written))) to givenBy(aFade(effect = written)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `invisibility at a foe, or at another of its side but never itself, is told by its targeting`() {
        // Given
        val expected = listOf(true to null, true to null)

        // When
        val actual = listOf(
            "{ creatures: 1, range: 30, side: enemy }",
            "{ creatures: 1, range: touch, side: ally, notSelf: true }",
        ).map { (at("targeting") in toldOf(aFade(targeting = it))) to givenBy(aFade(targeting = it)) }

        // Then
        assertEquals(expected, actual)
    }
}
