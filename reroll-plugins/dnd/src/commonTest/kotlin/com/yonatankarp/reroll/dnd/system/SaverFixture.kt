package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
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
// The spell saver is the same with its Lash a spell its Spellcasting casts, the legendary saver the same with
// Legendary Resistance (3/Day), and the sightless saver the same with its Lash and Spark at one creature within their feet,
// seen or not, as the SRD lion's Roar. Nothing here reads the other fixture files.

/** The id of the stat block made up to force saves. */
val A_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/saver"))

/** The id of the saver whose Lash is a spell. */
val A_SPELL_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/spell-saver"))

/** The id of the saver with Legendary Resistance (3/Day). */
val A_LEGENDARY_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/legendary-saver"))

/** The id of the saver whose Lash and Spark need no sight of their target. */
val A_SIGHTLESS_SAVER: ContentId = requireNotNull(ContentId.parse("test:monster/sightless-saver"))

/** The id of the stat block made up to give conditions with its saves. */
val A_GLARER: ContentId = requireNotNull(ContentId.parse("test:monster/glarer"))

/** The id of the stat block made up to leave an immunity on a success, from itself alone. */
val A_GAZER: ContentId = requireNotNull(ContentId.parse("test:monster/gazer"))

/** The id of the stat block made up to leave an immunity on a success, from every creature of its stat block. */
val A_KIN_GAZER: ContentId = requireNotNull(ContentId.parse("test:monster/kin-gazer"))

/** The id of the stat block made up to give conditions lasting an hour or more. */
val A_LINGERER: ContentId = requireNotNull(ContentId.parse("test:monster/lingerer"))

/** The id of the stat block made up to give a worse condition on a failure by 5 or more, as the pseudodragon's Sting. */
val A_STINGER: ContentId = requireNotNull(ContentId.parse("test:monster/stinger"))

/** The stinger with a Dexterity save in place of its Constitution one, which a helpless creature fails with no roll. */
val A_DEX_STINGER: ContentId = requireNotNull(ContentId.parse("test:monster/dex-stinger"))

/** The pool the Spark's use is counted in. */
val THE_SPARKS_USE: Pool = Pool.of("recharge:spark")

/** The stat blocks made up to force saves, by their ids. */
val SAVERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_SAVER) to aSaver(lashIsASpell = false),
    Monster.Id(A_SPELL_SAVER) to aSaver(lashIsASpell = true),
    Monster.Id(A_LEGENDARY_SAVER) to aSaver(lashIsASpell = false, legendaryResistance = Monster.LegendaryResistance(3)),
    Monster.Id(A_SIGHTLESS_SAVER) to aSaver(lashIsASpell = false, seen = false),
    Monster.Id(A_GLARER) to aGlarer(),
    Monster.Id(A_GAZER) to aGazer(kin = false),
    Monster.Id(A_KIN_GAZER) to aGazer(kin = true),
    Monster.Id(A_LINGERER) to aLingerer(),
    Monster.Id(A_STINGER) to aStinger(),
    Monster.Id(A_DEX_STINGER) to aStinger(Ability.Dexterity),
)

// The stinger: Armor Class 12, 30 Hit Points, and a Sting at monster:0 (Constitution DC 12, 5 feet, 1d4 Poison, none on
// a success, Poisoned for 1 hour; on a failure by 5 or more, Unconscious while so Poisoned besides, ended by damage or
// a shake), as the SRD pseudodragon's.
private fun aStinger(ability: Ability = Ability.Constitution) = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        Monster.SaveAction(
            "Sting", 5,
            Monster.Save(
                ability, Dc.of(12), listOf(printed("1d4", null, DamageType.Poison)), halved = false,
                listOf(
                    Monster.Afflict(Condition.Poisoned, Monster.Lasting.Minutes(60)),
                    Monster.Afflict(
                        Condition.Unconscious, Monster.Lasting.Minutes(60), endsOnDamage = true, shaken = true,
                        endsWith = Condition.Poisoned, failedBy = 5,
                    ),
                ),
            ),
        ),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
)

// The lingerer: Armor Class 12, 30 Hit Points, a Charm at monster:0 (Wisdom DC 13, 60 feet, Charmed while it keeps
// Concentration, for 1 hour) and a Daze at monster:1 (Wisdom DC 13, 60 feet, Incapacitated for 90 minutes).
private fun aLingerer() = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        aGiver("Charm", 60, Ability.Wisdom, 13, Monster.Afflict(Condition.Charmed, Monster.Lasting.Minutes(60, concentration = true))),
        aGiver("Daze", 60, Ability.Wisdom, 13, Monster.Afflict(Condition.Incapacitated, Monster.Lasting.Minutes(90))),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Aberration,
)

// A gazer: Armor Class 12, 30 Hit Points, a Gaze at monster:0 (Wisdom DC 13, one creature it sees within 60 feet,
// Frightened until the end of its next turn; a success immune to it for 24 hours, from this gazer, or with [kin] from
// every gazer of the stat block) and a Stare at monster:1 (Wisdom DC 13, 60 feet, Frightened until the start of its
// next turn; a success immune to it for 1 minute, from this gazer).
private fun aGazer(kin: Boolean) = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        Monster.SaveAction(
            "Gaze", 60,
            Monster.Save(
                Ability.Wisdom, Dc.of(13), emptyList(), halved = false,
                listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnEnds)), Monster.Immunity(1440, kin),
            ),
        ),
        Monster.SaveAction(
            "Stare", 60,
            Monster.Save(
                Ability.Wisdom, Dc.of(13), emptyList(), halved = false,
                listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnStarts)), Monster.Immunity(1),
            ),
        ),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Undead,
)

// The glarer: Armor Class 12, 30 Hit Points, and five saves that give conditions, each at one creature it sees:
// a Glare at monster:0 (Wisdom DC 13, 60 feet, Frightened until the end of its next turn), a Hold at monster:1 (Wisdom
// DC 15, 90 feet, Paralyzed while it keeps Concentration, for 1 minute, saved against again at the end of each turn), a
// Sting at monster:2 (Constitution DC 12, 5 feet, 1d4 Poison, none on a success, Poisoned for 1 hour), a Spit at
// monster:3 (Constitution DC 14, 60 feet, Blinded until the end of the target's next turn or until it takes damage),
// and a Reek at monster:4 (Constitution DC 12, 30 feet, Poisoned until the start of its next turn).
private fun aGlarer() = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        aGiver("Glare", 60, Ability.Wisdom, 13, Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnEnds)),
        aGiver(
            "Hold", 90, Ability.Wisdom, 15,
            Monster.Afflict(Condition.Paralyzed, Monster.Lasting.Minutes(1, concentration = true), repeats = true),
        ),
        Monster.SaveAction(
            "Sting", 5,
            Monster.Save(
                Ability.Constitution, Dc.of(12), listOf(printed("1d4", null, DamageType.Poison)), halved = false,
                listOf(Monster.Afflict(Condition.Poisoned, Monster.Lasting.Minutes(60))),
            ),
        ),
        aGiver(
            "Spit", 60, Ability.Constitution, 14,
            Monster.Afflict(Condition.Blinded, Monster.Lasting.UntilTheTargetsNextTurnEnds, endsOnDamage = true),
        ),
        aGiver("Reek", 30, Ability.Constitution, 12, Monster.Afflict(Condition.Poisoned, Monster.Lasting.UntilItsNextTurnStarts)),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Aberration,
)

// A save action called [name] at one creature it sees that deals no damage and gives [afflict] on a failed save of
// [ability] against [dc].
private fun aGiver(name: String, feet: Int, ability: Ability, dc: Int, afflict: Monster.Afflict) =
    Monster.SaveAction(name, feet, Monster.Save(ability, Dc.of(dc), emptyList(), halved = false, listOf(afflict)), seen = true)

private fun aSaver(lashIsASpell: Boolean, legendaryResistance: Monster.LegendaryResistance? = null, seen: Boolean = true) = Monster(
    13, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 2,
    listOf(
        action("Claw", 5, 5, printed("1d4", 2, DamageType.Slashing)),
        Monster.SaveAction(
            "Lash", 60, Monster.Save(Ability.Wisdom, Dc.of(13), listOf(printed("2d6", null, DamageType.Psychic)), halved = true),
            spell = lashIsASpell,
            seen = seen,
        ),
        Monster.SaveAction(
            "Spark",
            30,
            Monster.Save(
                Ability.Dexterity, Dc.of(15),
                listOf(printed("2d6", null, DamageType.Lightning), printed("1d6", null, DamageType.Thunder)), halved = false,
            ),
            Monster.Action.Uses.Recharge(THE_SPARKS_USE, 5),
            seen = seen,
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
