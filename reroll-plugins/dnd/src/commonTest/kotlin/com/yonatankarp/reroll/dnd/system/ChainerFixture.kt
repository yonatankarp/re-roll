package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// A chainer made up for save actions at up to some foes: Armor Class 12, 30 Hit Points, a Bolt at monster:0 (Dexterity
// save DC 13, up to two creatures it sees within 60 feet, 2d6 Lightning, half on a success) and a Chain at monster:1
// (Dexterity save DC 13, up to three creatures it sees within 60 feet, each other one within 10 feet of the first, 2d6
// Lightning, half on a success). The sightless chainer is the same with its Bolt and Chain at creatures within their
// feet, seen or not. Nothing here reads the other fixture files.

/** The id of the chainer made up for its saves at up to some foes. */
val A_CHAINER: ContentId = requireNotNull(ContentId.parse("test:monster/chainer"))

/** The id of the chainer whose Bolt and Chain need no sight of their targets. */
val A_SIGHTLESS_CHAINER: ContentId = requireNotNull(ContentId.parse("test:monster/sightless-chainer"))

/** The chainers, by their ids. */
val CHAINERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_CHAINER) to aChainer(seen = true),
    Monster.Id(A_SIGHTLESS_CHAINER) to aChainer(seen = false),
)

private fun aChainer(seen: Boolean) = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(aBolt("Bolt", count = 2, within = null, seen), aBolt("Chain", count = 3, within = 10, seen)),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Aberration,
)

// A Dexterity save DC 13 within 60 feet for 2d6 Lightning, half on a success, at up to [count] foes, the others within
// [within] feet of the first where it says, each one it sees where [seen] says.
private fun aBolt(name: String, count: Int, within: Int?, seen: Boolean) = Monster.SaveAction(
    name, 60, Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Lightning)), halved = true),
    count = count, within = within, seen = seen,
)
