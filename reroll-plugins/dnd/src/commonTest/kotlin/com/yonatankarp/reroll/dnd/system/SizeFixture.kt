package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Goblin warriors made up at each size, and one with no size written, for the size limits of a push, a shove and a
// grapple; and a grappler made up beside them, Large, whose Bite (+8, 5 feet, 1d4 Piercing) grapples a Medium or
// smaller creature with escape DC 15, and whose Claw (+8, 5 feet, 1d4 Slashing) grapples any size with escape DC 13.

/** The id of the goblin warrior made up at [size], or with no size written where it is null. */
fun aGoblinSized(size: Size?): ContentId = sizedMonster("${size?.name?.lowercase() ?: "unsized"}-goblin")

/** The id of the Large grappler whose Bite holds only a Medium or smaller creature. */
val A_SIZED_GRAPPLER: ContentId = sizedMonster("sized-grappler")

// A test monster's id, made here so that this file may be read before the arena's rulebook, which holds these monsters.
private fun sizedMonster(name: String) = requireNotNull(ContentId.parse("test:monster/$name"))

private fun aGoblinWarrior(size: Size?) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
    size = size,
)

/** The goblins made up at each size, and the one with none, by their ids, and the sized grappler. */
val SIZED_MONSTERS: Map<Monster.Id, Monster> = (Size.entries + null).associate { Monster.Id(aGoblinSized(it)) to aGoblinWarrior(it) } +
    (
        Monster.Id(A_SIZED_GRAPPLER) to Monster(
            14, 85, abilityScores(21, 9, 17, 2, 10, 7), 3, 1,
            listOf(
                action("Bite", 8, 5, printed("1d4", null, DamageType.Piercing)).grappling(Dc.of(15), Size.Medium),
                action("Claw", 8, 5, printed("1d4", null, DamageType.Slashing)).grappling(Dc.of(13), null),
            ),
            null,
            initiative = -1,
            speed = 30,
            damageResponse = DamageResponse.None,
            advantageDamage = null,
            bonusTactics = emptySet(),
            creatureType = CreatureType.Beast,
            size = Size.Large,
        )
        )

private fun Monster.Action.grappling(escape: Dc, largest: Size?) = Monster.Action(name, attack, grapple = Monster.Action.Grapple(escape, largest))

/** A goblin warrior made up at [size], none written where it is null, as a foe. */
fun aSizedGoblin(size: Size?, id: ActorId = GOBLIN) = fighter(id, Actor.Side.Enemy, statBlock = aGoblinSized(size))

/** The fighter of [fighter] remade as a character of a species made up at [size]. */
fun ofSpeciesSized(fighter: Actor, size: Size?): Actor {
    val build = checkNotNull(fighter.build)
    val species = Species(srdSpecies("${size?.name?.lowercase() ?: "unsized"}-folk"), 30, size = size)
    val remade = CharacterBuild.of(build.base, species, build.background, build.backgroundIncrease, build.levels)
    return fighter.copy(build = (remade as CharacterBuild.Result.Built).build)
}
