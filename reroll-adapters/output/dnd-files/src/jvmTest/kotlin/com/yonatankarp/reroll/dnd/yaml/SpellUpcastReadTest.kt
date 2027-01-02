package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a higher slot adds that the rules read: targets to a save at one foe and rays to a spell attack's darts, each
// level; and a flat bonus alone to what a gift raises, as Aid's Hit Points.
class SpellUpcastReadTest {
    @Test
    fun `a save at one foe strikes one more creature for each higher slot`() {
        // Given
        val expected = listOf(1, 2, 3, 4).map(Spell.Targets::Creatures)

        // When
        val actual = aSpellWith(
            "level: 1, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], $ONE_FOE, " +
                "resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d8 }, type: psychic }] } }",
        ).spell?.let { seen(it).resolves[4] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save in an area adds no target and is told what a slot adds`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel", "addTargets")) to true

        // When
        val actual = aSpellWith(
            "level: 1, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], " +
                "targeting: { area: { shape: sphere, radius: 10 }, range: 60, side: enemy, choice: true }, " +
                "resolution: { kind: save, ability: dex, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 2d8 }, type: fire }] } }",
        ).let { it.notPlayed to (it.spell != null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack's darts gain a ray for each higher slot`() {
        // Given
        val expected = listOf(3, 4, 5)

        // When
        val actual = aSpellWith(
            "level: 2, duration: instantaneous, upcast: { perSlotLevel: { addTargets: 1 } }, activation: { cost: [action, slot], $ONE_FOE, " +
                "projectiles: 3, $A_SPELL_ATTACK }",
        ).spell?.let { (seen(it).resolves[8] as List<*>).take(3) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack's darts gain a ray and each ray a die for each higher slot`() {
        // Given
        val expected = Triple(emptyList<NotPlayedYet>(), listOf(3, 4, 11), listOf("1d10", "2d10", "9d10"))

        // When
        val actual = aSpellWith(
            "level: 1, duration: instantaneous, upcast: { perSlotLevel: [{ addTargets: 1 }, { addDice: 1d10 }] }, " +
                "activation: { cost: [action, slot], $ONE_FOE, projectiles: 3, $A_SPELL_ATTACK }",
        ).let { read ->
            val above = listOf(0, 1, 8)
            val attack = read.spell?.resolves as? Spell.Resolution.Attack
            Triple(
                read.notPlayed, above.map { read.spell?.beamsAt(CantripTier.at(Level.of(1)), it) },
                above.map { slot -> attack?.damageWith(slot)?.amount?.diceFor(ACreature)?.let { "${it.count}d${it.die.sides}" } },
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus alone raises a gift's hit points for each higher slot`() {
        // Given
        val expected = Spell.Resolution.Automatic.Toughness(5, upcast = 5)

        // When
        val actual = aSpellWith(
            "level: 2, duration: { minutes: 480 }, upcast: { perSlotLevel: { addBonus: 5 } }, activation: { cost: [action, slot], " +
                "targeting: { creatures: 3, range: 30, side: ally }, resolution: { kind: automatic, effects: [" +
                "{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, duration: { minutes: 480 } }, " +
                "{ kind: heal, amount: { bonus: { base: 5 } } }] } }",
        ).spell?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus added only every so many levels is told and the spell plays without it`() {
        // Given
        val expected = listOf(NotPlayedYet("upcast.perSlotLevel.every", "every")) to Spell.Resolution.Automatic.Toughness(5)

        // When
        val actual = aSpellWith(
            "level: 2, duration: { minutes: 480 }, upcast: { perSlotLevel: { addBonus: 5, every: 2 } }, activation: { cost: [action, slot], " +
                "targeting: { creatures: 3, range: 30, side: ally }, resolution: { kind: automatic, effects: [" +
                "{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, duration: { minutes: 480 } }, " +
                "{ kind: heal, amount: { bonus: { base: 5 } } }] } }",
        ).let { it.notPlayed to it.spell?.let { spell -> seen(spell).resolves[3] } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bonuses added in two steps add up`() {
        // Given
        val expected = Spell.Resolution.Automatic.Toughness(5, upcast = 7)

        // When
        val actual = aSpellWith(
            "level: 2, duration: { minutes: 480 }, upcast: { perSlotLevel: [{ addBonus: 5 }, { addBonus: 2 }] }, activation: { cost: [action, slot], " +
                "targeting: { creatures: 3, range: 30, side: ally }, resolution: { kind: automatic, effects: [" +
                "{ kind: modifier, modifier: { kind: bonus, to: maxHp, amount: { bonus: { base: 5 } } }, duration: { minutes: 480 } }, " +
                "{ kind: heal, amount: { bonus: { base: 5 } } }] } }",
        ).spell?.let { seen(it).resolves[3] }

        // Then
        assertEquals(expected, actual)
    }
}
