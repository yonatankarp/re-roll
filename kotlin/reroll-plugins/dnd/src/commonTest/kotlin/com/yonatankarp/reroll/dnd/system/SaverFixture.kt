package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A stat block made up to force saves, as SRD 5.2.1 prints a save action: Armor Class 13, 30 Hit Points, a Multiattack
// of two Claws (+5, 5 feet, 1d4 + 2 Slashing) at monster:0, a Lash at monster:1 (Wisdom save DC 13, one creature it sees
// within 60 feet, 2d6 Psychic, half on a success) it can use every turn, and a Spark at monster:2 (Recharge 5-6:
// Dexterity save DC 15, one creature it sees within 30 feet, 2d6 Lightning and 1d6 Thunder, none on a success).
// The spell saver is the same with its Lash a spell its Spellcasting casts, and the legendary saver the same with
// Legendary Resistance (3/Day). Nothing here reads the other fixture files.

/** The id of the stat block made up to force saves. */
val A_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/saver"))

/** The id of the saver whose Lash is a spell. */
val A_SPELL_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/spell-saver"))

/** The id of the saver with Legendary Resistance (3/Day). */
val A_LEGENDARY_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/legendary-saver"))

/** The pool the Spark's use is counted in. */
val THE_SPARKS_USE: Pool = Pool.of("recharge:spark")

/** The stat blocks made up to force saves, by their ids. */
val SAVERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_SAVER) to aSaver(lashIsASpell = false),
    Monster.Id(A_SPELL_SAVER) to aSaver(lashIsASpell = true),
    Monster.Id(A_LEGENDARY_SAVER) to aSaver(lashIsASpell = false, legendaryResistance = Monster.LegendaryResistance(3)),
)

private fun aSaver(lashIsASpell: Boolean, legendaryResistance: Monster.LegendaryResistance? = null) = Monster(
    13, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 2,
    listOf(
        action("Claw", 5, 5, printed("1d4", 2, DamageType.Slashing)),
        Monster.SaveAction(
            "Lash", 60, Monster.Save(Ability.Wisdom, Dc.of(13), listOf(printed("2d6", null, DamageType.Psychic)), halved = true),
            spell = lashIsASpell,
        ),
        Monster.SaveAction(
            "Spark",
            30,
            Monster.Save(
                Ability.Dexterity, Dc.of(15),
                listOf(printed("2d6", null, DamageType.Lightning), printed("1d6", null, DamageType.Thunder)), halved = false,
            ),
            Monster.Action.Uses.Recharge(THE_SPARKS_USE, 5),
        ),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Aberration,
    legendaryResistance = legendaryResistance,
)
