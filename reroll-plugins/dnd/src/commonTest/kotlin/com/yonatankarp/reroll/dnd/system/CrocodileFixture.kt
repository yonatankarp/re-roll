package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A giant crocodile as the SRD prints it, without its riders: Armor Class 14, 85 Hit Points, a Bite +8 at 5 feet for
// 3d10 + 5 Piercing, and a Tail +8 at 10 feet for 3d8 + 5 Bludgeoning that may not target the creature it grapples; its
// Multiattack makes one of each. A grappler made up beside it, Strength 21 and proficiency 3, whose Bite (+8, 5 feet, 1d4
// Piercing) grapples with escape DC 15, its Tentacle (+8, 10 feet, 1d4 Bludgeoning) one creature at a time with escape
// DC 13, and whose Claw
// (+8, 5 feet, 1d4 Slashing) grapples nothing. A constrictor made up as the grappler, whose Crush (+8, 10 feet, 1d4
// Bludgeoning) grapples any size, and whose Squeeze (+8, 5 feet, 1d4 Bludgeoning) a Medium or smaller creature, each
// with escape DC 14, Restrained while it holds. Nothing here reads the other fixture files.

/** The id of the giant crocodile made up for its Tail. */
val A_CROCODILE: ContentId = requireNotNull(ContentId.parse("test:monster/giant-crocodile"))

/** The id of the grappler made up for its printed grapples. */
val A_GRAPPLER: ContentId = requireNotNull(ContentId.parse("test:monster/grappler"))

/** The id of the SRD's roc, whose Talons grapple and restrain until the grapple ends. */
val SRD_ROC: ContentId = requireNotNull(ContentId.parse("srd52:monster/roc"))

/** The id of the constrictor made up for a grapple that restrains. */
val A_CONSTRICTOR: ContentId = requireNotNull(ContentId.parse("test:monster/constrictor"))

/** The giant crocodile, the grappler and the constrictor, by their ids. */
val CROCODILES: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_CROCODILE) to Monster(
        14, 85, abilityScores(21, 9, 17, 2, 10, 7), 3, 2,
        listOf(
            action("Bite", 8, 5, printed("3d10", 5, DamageType.Piercing)),
            action("Tail", 8, 10, printed("3d8", 5, DamageType.Bludgeoning)).let { Monster.Action(it.name, it.attack, sparesItsGrappled = true) },
        ),
        "Multiattack. The crocodile makes one Bite attack and one Tail attack.",
        initiative = -1,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    ),
    Monster.Id(A_GRAPPLER) to Monster(
        14, 85, abilityScores(21, 9, 17, 2, 10, 7), 3, 1,
        listOf(
            action("Bite", 8, 5, printed("1d4", null, DamageType.Piercing)).grappling(15),
            action("Tentacle", 8, 10, printed("1d4", null, DamageType.Bludgeoning)).grappling(13),
            action("Claw", 8, 5, printed("1d4", null, DamageType.Slashing)),
        ),
        null,
        initiative = -1,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    ),
    Monster.Id(A_CONSTRICTOR) to Monster(
        14, 85, abilityScores(21, 9, 17, 2, 10, 7), 3, 1,
        listOf(
            action("Crush", 8, 10, printed("1d4", null, DamageType.Bludgeoning)).let {
                Monster.Action(it.name, it.attack, grapple = Monster.Action.Grapple(Dc.of(14), null, setOf(Condition.Restrained)))
            },
            action("Squeeze", 8, 5, printed("1d4", null, DamageType.Bludgeoning)).let {
                Monster.Action(it.name, it.attack, grapple = Monster.Action.Grapple(Dc.of(14), Size.Medium, setOf(Condition.Restrained)))
            },
        ),
        null,
        initiative = -1,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    ),
)

/** The same action, its hit grappling with escape DC [escape]. */
private fun Monster.Action.grappling(escape: Int) = Monster.Action(name, attack, grapple = Monster.Action.Grapple(Dc.of(escape)))
