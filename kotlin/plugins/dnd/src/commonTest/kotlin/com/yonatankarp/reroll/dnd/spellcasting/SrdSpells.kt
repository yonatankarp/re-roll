package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.content.ContentId

// The spell attacks of plugins/rules/srd52/spells/core.yaml that the cleric and wizard pregens know through level 3:
// level, damage on a hit, a cantrip's dice added at each tier, range, and a levelled spell's dice added for each level
// of a higher slot.

fun spellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/$name")))

/** The id of a spell made up for a test. */
fun testSpellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("test:spell/$name")))

/** A made-up cantrip of [dice] Fire that adds [upgrade] at each tier, out to 120 feet. */
fun aMadeUpCantrip(name: String, dice: String, upgrade: String) = Spell(
    testSpellId(name), Spell.Level.of(0), DiceExpression.of(dice), DamageType.Fire, DiceExpression.of(upgrade), 120,
)

val FIRE_BOLT = Spell(
    spellId("fire-bolt"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire, DiceExpression.of("1d10"),
    range = 120,
)
val RAY_OF_FROST = Spell(
    spellId("ray-of-frost"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Cold, DiceExpression.of("1d8"),
    range = 60,
)
val GUIDING_BOLT = Spell(
    spellId("guiding-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120,
    upcast = DiceExpression.of("1d6"),
)
val ACID_ARROW = Spell(
    spellId("acid-arrow"), Spell.Level.of(2), DiceExpression.of("4d4"), DamageType.Acid, null, range = 90,
    upcast = DiceExpression.of("1d4"),
)

/** Guiding Bolt made up with 1d8 more for each higher slot level, unlike its d6s. */
val ODD_BOLT = Spell(
    testSpellId("odd-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120,
    upcast = DiceExpression.of("1d8"),
)

/** Guiding Bolt made up with nothing more for a higher slot. */
val FLAT_BOLT =
    Spell(testSpellId("flat-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120)
