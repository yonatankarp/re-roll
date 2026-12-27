package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Action.OnHit
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks whose hits leave effects besides their damage, transcribed from the shipped srd52 monsters (CC-BY):
// the wolf, Medium, Armor Class 12, 11 Hit Points, whose Bite (+4, 5 feet, 1d6 + 2 Piercing) knocks a Medium or smaller
// target Prone; the ettercap, whose Bite (+4, 5 feet, 1d6 + 2 Piercing and 1d4 Poison) poisons until the start of its
// next turn; the merrow, whose Bite (+6, 5 feet, 1d4 + 4 Piercing) poisons until the end of its next turn; the giant
// vulture, whose Gouge (+4, 5 feet, 2d6 + 2 Piercing) poisons until the end of the target's next turn; and the storm
// giant, of its actions only its Thunderbolt (+14, 500 feet, 2d12 + 9 Lightning), which blinds and then deafens until
// the start of its next turn; and the satyr, whose Hooves (+5, 5 feet, 1d4 + 3 Bludgeoning) push a Medium or smaller
// target 10 feet straight away. Beside them a Small goblin warrior made up immune to Prone, to be hit by them. Nothing here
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

/** The id of the Small goblin warrior made up immune to Prone. */
val A_SMALL_GOBLIN_IMMUNE_TO_PRONE: ContentId = requireNotNull(ContentId.parse("test:monster/small-goblin-immune-to-prone"))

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
