package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Rampage
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// The SRD's gnoll warrior made up with its Rend, then its Rampage, once a day, counted in the pool `day:rampage`: right
// after it damages a creature already Bloodied, it moves up to half its 30-foot Speed and makes one Rend attack.

/** The id of the gnoll warrior made up for these tests. */
val RAMPAGING_GNOLL: ContentId = requireNotNull(ContentId.parse("test:monster/rampaging-gnoll"))

/** The gnoll warrior's Rend: +4, reach 5 feet, 1d6 + 2 Piercing. */
val REND = KnownAction.Id.Printed(0)

/** The pool its Rampage spends. */
val RAMPAGES: Pool = Pool.of("day:rampage")

private val GNOLL_WARRIOR = Monster(
    15, 27, abilityScores(14, 12, 11, 6, 10, 7), 2, 1,
    listOf(action("Rend", 4, 5, printed("1d6", 2, DamageType.Piercing)), Monster.Told("Rampage", attackWithTheAction = false)),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fiend,
    rampage = Rampage(Monster.Action.Uses.PerDay(RAMPAGES, 1), 0),
)

/** The rulebook of a run with the SRD's fighter, gear and monsters, the zombie among them, and the rampaging gnoll. */
val RAMPAGE_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + (Monster.Id(RAMPAGING_GNOLL) to GNOLL_WARRIOR) + (Monster.Id(SRD_ZOMBIE) to SrdMonsters.zombie),
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The rules of a run under [RAMPAGE_RULEBOOK]. */
val RAMPAGE_RULES: DndSystem = DndSystem(RAMPAGE_RULEBOOK)
