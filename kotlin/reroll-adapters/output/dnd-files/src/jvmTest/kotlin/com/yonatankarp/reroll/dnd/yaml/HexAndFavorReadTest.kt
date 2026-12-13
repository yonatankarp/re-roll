package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A curse read from a spell, as Hex's: a mark held with Concentration and the abilities it may hinder, each a
// Disadvantage on one ability's checks under the option of the ability's own name, and its move with the Bonus Action
// to whom the spell reaches, Hex's on a later turn than its bearer dropped on (any other on any turn). A favor, as Divine Favor's: dice the bearer's own weapon hits deal more for whole minutes,
// on its caster alone. Any other shape is told.

private const val CURSE = "dealtBy: caster, damage: { amount: { dice: 1d6 }, type: necrotic }"

private const val HELD = "{ concentration: true, minutes: 60 }"

private const val AT_A_FOE = "targeting: { creatures: 1, range: 90, side: enemy }"

private fun hindering(ability: String, option: String = ability, on: String = "checks") =
    "{ kind: modifier, option: $option, duration: $HELD, modifier: { kind: disadvantage, on: $on, ability: ${ability.take(3).lowercase()} } }"

private fun curseEffects(vararg hindrances: String) =
    "{ kind: modifier, duration: $HELD, modifier: { kind: hitDamage, $CURSE } }" + hindrances.joinToString("") { ", $it" }

private fun aCurseWith(effects: String, lasting: String? = null) = aSpellWith(
    "level: 1, duration: $HELD, activation: { cost: [bonusAction, slot], $AT_A_FOE, resolution: { kind: automatic, damage: [], " +
        "effects: [$effects] } }" + lasting?.let { ", lasting: $it" }.orEmpty(),
)

private fun aMoveOf(effects: String, cost: String = "[bonusAction]") =
    "{ cost: $cost, remark: true, $AT_A_FOE, resolution: { kind: automatic, damage: [], effects: [$effects] } }"

private fun aFavorWith(duration: String, dealt: String = "dealtBy: bearer, weaponOnly: true") = aSpellWith(
    "level: 1, duration: $duration, activation: { cost: [bonusAction, slot], targeting: { self: true }, resolution: { kind: automatic, " +
        "damage: [], effects: [{ kind: modifier, duration: $duration, modifier: { kind: hitDamage, $dealt, damage: { amount: { dice: 1d4 }, type: radiant } } }] } }",
)

private val A_CURSE = Spell.Resolution.Automatic.Mark(DiceExpression.of("1d6"), DamageType.Necrotic, listOf(Ability.Strength, Ability.Dexterity))

class HexAndFavorReadTest {
    @Test
    fun `hex curses one foe within ninety feet with 1d6 necrotic and any of the six abilities hindered, and moves on a later turn`() {
        // Given
        val expected = listOf(
            "gives", Spell.Side.Foes, List(4) { Spell.Targets.Creatures(1) },
            Spell.Resolution.Automatic.Mark(DiceExpression.of("1d6"), DamageType.Necrotic, Ability.entries, moves = true, laterTurn = true),
        )

        // When
        val actual = shipped<SpellEntry>("srd52:spell/hex").spell?.let { seen(it).resolves }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine favor favors its caster alone with 1d4 radiant for a minute`() {
        // Given
        val expected = listOf(
            "gives", Spell.Side.Itself, List(4) { Spell.Targets.Creatures(1) }, Spell.Resolution.Automatic.Favor(DiceExpression.of("1d4"), DamageType.Radiant, 1),
        )

        // When
        val actual = shipped<SpellEntry>("srd52:spell/divine-favor").spell?.let { seen(it).resolves }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse hindering strength or dexterity plays with the two to pick from`() {
        // Given
        val expected = A_CURSE

        // When
        val actual = aCurseWith(curseEffects(hindering("Strength"), hindering("Dexterity"))).spell?.let { seen(it).resolves.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hindrance under the name of another ability is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aCurseWith(curseEffects(hindering("Strength", option = "Might"))).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hindrance given beside the curse under no option is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aCurseWith(
            curseEffects("{ kind: modifier, duration: $HELD, modifier: { kind: disadvantage, on: checks, ability: str } }"),
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage on attacks is told at what it is on`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.1.modifier.on", "attacks")) to null

        // When
        val actual = aCurseWith(curseEffects(hindering("Strength", on = "attacks"))).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disadvantage on every check is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.1.modifier", "disadvantage")) to null

        // When
        val actual = aCurseWith(
            curseEffects("{ kind: modifier, option: Strength, duration: $HELD, modifier: { kind: disadvantage, on: checks } }"),
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse moved with the bonus action as it was cast moves`() {
        // Given
        val expected = A_CURSE.copy(moves = true)
        val effects = curseEffects(hindering("Strength"), hindering("Dexterity"))

        // When
        val actual = aCurseWith(effects, aMoveOf(effects)).spell?.let { seen(it).resolves.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move spending a slot is told and the curse stays put`() {
        // Given
        val effects = curseEffects(hindering("Strength"), hindering("Dexterity"))
        val expected = listOf(NotPlayedYet("lasting", "lasting")) to A_CURSE

        // When
        val actual = aCurseWith(effects, aMoveOf(effects, cost = "[bonusAction, slot]")).let {
            it.notPlayed.drop(2) to it.spell?.let { spell -> seen(spell).resolves.last() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move leaving another curse is told and the curse stays put`() {
        // Given
        val effects = curseEffects(hindering("Strength"), hindering("Dexterity"))
        val expected = listOf(NotPlayedYet("lasting", "lasting")) to A_CURSE

        // When
        val actual = aCurseWith(effects, aMoveOf(curseEffects(hindering("Strength")))).let {
            it.notPlayed.drop(2) to it.spell?.let { spell -> seen(spell).resolves.last() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action while it lasts that moves nothing is told whole`() {
        // Given
        val effects = curseEffects(hindering("Strength"), hindering("Dexterity"))
        val expected = listOf(NotPlayedYet("lasting", "lasting")) to A_CURSE

        // When
        val actual = aCurseWith(effects, "{ cost: [bonusAction], $AT_A_FOE, resolution: { kind: automatic, damage: [], effects: [$effects] } }").let {
            it.notPlayed.drop(2) to it.spell?.let { spell -> seen(spell).resolves.last() }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor held with concentration is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aFavorWith(HELD).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor on every hit, not weapons alone, is told at weapon only`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects.0.modifier.weaponOnly", "weaponOnly")) to null

        // When
        val actual = aFavorWith("{ minutes: 1 }", dealt = "dealtBy: bearer").let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hindrance lasting otherwise than the curse is told at the effects`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.effects", "effects")) to null

        // When
        val actual = aCurseWith(
            curseEffects("{ kind: modifier, option: Strength, duration: { minutes: 1 }, modifier: { kind: disadvantage, on: checks, ability: str } }"),
        ).let { it.notPlayed.drop(2) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
