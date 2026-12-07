package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.kernel.content.ContentId

// The spell attacks of plugins/rules/srd52/spells/core.yaml that the cleric and wizard pregens know through level 3:
// level, damage on a hit, and a cantrip's dice added at each tier. A higher slot's dice are not here.

fun spellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/$name")))

/** The id of a spell made up for a test. */
fun testSpellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("test:spell/$name")))

/** A made-up cantrip of [dice] Fire that adds [upgrade] at each tier. */
fun aMadeUpCantrip(name: String, dice: String, upgrade: String) =
    Spell(testSpellId(name), Spell.Level.of(0), DiceExpression.of(dice), DamageType.Fire, DiceExpression.of(upgrade))

val FIRE_BOLT = Spell(
    spellId("fire-bolt"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire, DiceExpression.of("1d10"),
)
val RAY_OF_FROST = Spell(
    spellId("ray-of-frost"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Cold, DiceExpression.of("1d8"),
)
val GUIDING_BOLT = Spell(spellId("guiding-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null)
val ACID_ARROW = Spell(spellId("acid-arrow"), Spell.Level.of(2), DiceExpression.of("4d4"), DamageType.Acid, null)
