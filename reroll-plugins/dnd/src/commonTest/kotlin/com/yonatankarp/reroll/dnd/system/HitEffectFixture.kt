package com.yonatankarp.reroll.dnd.system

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
// target Prone. Beside them a Small goblin warrior made up immune to Prone, to be hit by them. Nothing here reads the
// other fixture files.

/** The id of the SRD's wolf. */
val SRD_WOLF: ContentId = requireNotNull(ContentId.parse("srd52:monster/wolf"))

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
