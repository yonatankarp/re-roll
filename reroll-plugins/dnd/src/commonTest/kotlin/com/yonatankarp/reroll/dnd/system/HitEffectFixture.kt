package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks whose hits leave effects besides their damage, transcribed from the shipped srd52 monsters (CC-BY):
// the wolf, Medium, Armor Class 12, 11 Hit Points, whose Bite (+4, 5 feet, 1d6 + 2 Piercing) (with Pack Tactics) knocks a Medium or smaller
// target Prone; the ettercap, whose Bite (+4, 5 feet, 1d6 + 2 Piercing and 1d4 Poison) poisons until the start of its
// next turn; the merrow, whose Bite (+6, 5 feet, 1d4 + 4 Piercing) poisons until the end of its next turn; the giant
// vulture, whose Gouge (+4, 5 feet, 2d6 + 2 Piercing) poisons until the end of the target's next turn; and the storm
// giant, of its actions only its Thunderbolt (+14, 500 feet, 2d12 + 9 Lightning), which blinds and then deafens until
// the start of its next turn; and the satyr, whose Hooves (+5, 5 feet, 1d4 + 3 Bludgeoning) push a Medium or smaller
// target 10 feet straight away; the ettin, of its actions only its Morningstar (+7, 5 feet, 2d8 + 5 Piercing), after which
// the target's next attack roll before the end of its next turn has Disadvantage; the worg, whose Bite (+5, 5 feet, 1d8 +
// 3 Piercing) gives the next attack roll against the target before the start of the worg's next turn Advantage; the fire
// giant, of its actions only its Hammer Throw (+11, 240 feet, 3d10 + 7 Bludgeoning and 1d8 Fire), which pushes the target
// 15 feet away and then gives its next attack roll Disadvantage; and the adult black dragon, of its actions only its Melf's
// Acid Arrow (+9, 90 feet, 5d4 Acid), which deals 3d4 Acid at the end of the target's next turn. Beside them a Small goblin warrior made up immune to Prone, to be hit by them, and a satyr made up whose Hooves push 5 feet and then 5 feet again. Nothing here
// reads the other fixture files.

/** The id of the SRD's wolf. */
val SRD_WOLF: ContentId = requireNotNull(ContentId.parse("srd52:monster/wolf"))

/** The id of the SRD's ettercap. */
val SRD_ETTERCAP: ContentId = requireNotNull(ContentId.parse("srd52:monster/ettercap"))

/** The id of the SRD's merrow. */
val SRD_MERROW: ContentId = requireNotNull(ContentId.parse("srd52:monster/merrow"))

/** The id of the SRD's giant vulture. */
val SRD_GIANT_VULTURE: ContentId = requireNotNull(ContentId.parse("srd52:monster/giant-vulture"))

/** The id of the SRD's storm giant, with its Thunderbolt alone. */
val SRD_STORM_GIANT: ContentId = requireNotNull(ContentId.parse("srd52:monster/storm-giant"))

/** The id of the SRD's satyr. */
val SRD_SATYR: ContentId = requireNotNull(ContentId.parse("srd52:monster/satyr"))

/** The id of the SRD's ettin, with its Morningstar alone. */
val SRD_ETTIN: ContentId = requireNotNull(ContentId.parse("srd52:monster/ettin"))

/** The id of the SRD's worg. */
val SRD_WORG: ContentId = requireNotNull(ContentId.parse("srd52:monster/worg"))

/** The id of the SRD's fire giant, with its Hammer Throw alone. */
val SRD_FIRE_GIANT: ContentId = requireNotNull(ContentId.parse("srd52:monster/fire-giant"))

/** The id of the SRD's adult black dragon, with its Melf's Acid Arrow alone. */
val SRD_ADULT_BLACK_DRAGON: ContentId = requireNotNull(ContentId.parse("srd52:monster/adult-black-dragon"))

/** The id of the Small goblin warrior made up immune to Prone. */
val A_SMALL_GOBLIN_IMMUNE_TO_PRONE: ContentId = requireNotNull(ContentId.parse("test:monster/small-goblin-immune-to-prone"))

/** The id of the satyr made up whose Hooves push 5 feet, then 5 feet again. */
val A_SATYR_KICKING_TWICE: ContentId = requireNotNull(ContentId.parse("test:monster/satyr-kicking-twice"))

/** The stat blocks whose hits leave effects, and the goblin they are tried on, by their ids. */
val HIT_EFFECTERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(SRD_WOLF) to Monster(
        12, 11, abilityScores(14, 15, 12, 3, 12, 6), 2, 1,
        listOf(action("Bite", 4, 5, printed("1d6", 2, DamageType.Piercing)).leaving(OnHit.KnockedProne(Size.Medium))),
        null,
        initiative = 2,
        speed = 40,
        size = Size.Medium,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
        packTactics = true,
    ),
    Monster.Id(SRD_ETTERCAP) to aBeast(
        13, 44, abilityScores(14, 15, 13, 7, 12, 8), 2, Size.Medium, CreatureType.Monstrosity,
        action("Bite", 4, 5, printed("1d6", 2, DamageType.Piercing), printed("1d4", null, DamageType.Poison))
            .leaving(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilItsNextTurnStarts)),
    ),
    Monster.Id(SRD_MERROW) to aBeast(
        13, 45, abilityScores(18, 15, 15, 8, 10, 9), 2, Size.Large, CreatureType.Monstrosity,
        action("Bite", 6, 5, printed("1d4", 4, DamageType.Piercing)).leaving(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilItsNextTurnEnds)),
    ),
    Monster.Id(SRD_GIANT_VULTURE) to aBeast(
        10, 25, abilityScores(15, 10, 16, 6, 12, 7), 2, Size.Large, CreatureType.Monstrosity,
        action("Gouge", 4, 5, printed("2d6", 2, DamageType.Piercing))
            .leaving(OnHit.Afflicted(Condition.Poisoned, Monster.Lasting.UntilTheTargetsNextTurnEnds)),
    ),
    Monster.Id(SRD_STORM_GIANT) to aBeast(
        16, 230, abilityScores(29, 14, 20, 16, 20, 18), 5, Size.Huge, CreatureType.Giant,
        action("Thunderbolt", 14, 500, printed("2d12", 9, DamageType.Lightning)).leaving(
            OnHit.Afflicted(Condition.Blinded, Monster.Lasting.UntilItsNextTurnStarts),
            OnHit.Afflicted(Condition.Deafened, Monster.Lasting.UntilItsNextTurnStarts),
        ),
    ),
    Monster.Id(SRD_SATYR) to aBeast(
        13, 31, abilityScores(12, 16, 11, 12, 10, 14), 2, Size.Medium, CreatureType.Fey,
        action("Hooves", 5, 5, printed("1d4", 3, DamageType.Bludgeoning)).leaving(OnHit.PushedAway(10, Size.Medium)),
    ),
    Monster.Id(A_SATYR_KICKING_TWICE) to aBeast(
        13, 31, abilityScores(12, 16, 11, 12, 10, 14), 2, Size.Medium, CreatureType.Fey,
        action("Hooves", 5, 5, printed("1d4", 3, DamageType.Bludgeoning)).leaving(OnHit.PushedAway(5), OnHit.PushedAway(5)),
    ),
    Monster.Id(SRD_ETTIN) to aBeast(
        12, 85, abilityScores(21, 8, 17, 6, 10, 8), 2, Size.Large, CreatureType.Giant,
        action("Morningstar", 7, 5, printed("2d8", 5, DamageType.Piercing))
            .leaving(OnHit.HampersItsNextAttack(Monster.Lasting.UntilTheTargetsNextTurnEnds)),
    ),
    Monster.Id(SRD_WORG) to aBeast(
        13, 26, abilityScores(16, 13, 13, 7, 11, 8), 2, Size.Large, CreatureType.Fey,
        action("Bite", 5, 5, printed("1d8", 3, DamageType.Piercing)).leaving(OnHit.OpenToTheNextAttack(Monster.Lasting.UntilItsNextTurnStarts)),
    ),
    Monster.Id(SRD_FIRE_GIANT) to aBeast(
        18, 162, abilityScores(25, 9, 23, 10, 14, 13), 4, Size.Huge, CreatureType.Giant,
        action("Hammer Throw", 11, 240, printed("3d10", 7, DamageType.Bludgeoning), printed("1d8", null, DamageType.Fire)).leaving(
            OnHit.PushedAway(15),
            OnHit.HampersItsNextAttack(Monster.Lasting.UntilTheTargetsNextTurnEnds),
        ),
    ),
    Monster.Id(SRD_ADULT_BLACK_DRAGON) to aBeast(
        19, 195, abilityScores(23, 14, 21, 14, 13, 19), 5, Size.Huge, CreatureType.Dragon,
        action("Melf’s Acid Arrow", 9, 90, printed("5d4", null, DamageType.Acid)).leaving(OnHit.DamageAtItsTurnEnd(DiceExpression.of("3d4"), DamageType.Acid)),
    ),
    Monster.Id(A_SMALL_GOBLIN_IMMUNE_TO_PRONE) to Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
        listOf(action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))),
        null,
        initiative = 2,
        speed = 30,
        size = Size.Small,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Fey,
        conditionImmunities = setOf(Condition.Prone),
    ),
)

private fun Monster.Action.leaving(vararg effects: OnHit) = Monster.Action(name, attack, onHit = effects.toList())

// A stat block of [size] and [type] with the one [attack] its tests make, at its printed numbers, its Initiative and
// speed made up, as no test of a hit reads them.
private fun aBeast(ac: Int, hp: Int, abilities: AbilityScores, proficiency: Int, size: Size, type: CreatureType, attack: Monster.Action) = Monster(
    ac, hp, abilities, proficiency, 1, listOf(attack), null,
    initiative = 0,
    speed = 30,
    size = size,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = type,
)
