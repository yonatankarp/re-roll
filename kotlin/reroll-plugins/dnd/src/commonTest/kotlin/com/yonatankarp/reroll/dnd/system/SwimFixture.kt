package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Fights in and by deep water: a strip of squares one deep, drawn as a row of codes, W deep water, ~ difficult terrain
// and . the shore; the
// SRD's hunter shark made up with its 5-foot walk and 40-foot Swim Speed and its Bite; and a human made up with a Swim
// Speed equal to its Speed.

/** The id of the hunter shark made up for these tests. */
val HUNTER_SHARK: ContentId = requireNotNull(ContentId.parse("test:monster/hunter-shark"))

/** The hunter shark's id in these fights. */
val SHARK = ActorId("shark")

private val HUNTER_SHARK_BLOCK = Monster(
    12, 45, abilityScores(18, 13, 15, 1, 10, 4), 2, 1,
    listOf(action("Bite", 6, 5, printed("2d8", 4, DamageType.Piercing))), null,
    initiative = 1, speed = 5, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Beast, speeds = mapOf(Monster.Movement.Swim to 40),
)

/** The rulebook of a run with the SRD's fighter, gear and monsters, and the hunter shark. */
val SWIM_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + (Monster.Id(HUNTER_SHARK) to HUNTER_SHARK_BLOCK),
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** A human made up with a Swim Speed equal to its 30-foot Speed. */
private val A_SWIMMING_HUMAN = Species(
    srdSpecies("swimming-human"), 30,
    listOf(Feature(featureId("swimmer"), "Swimmer", listOf(Passive.SwimSpeed), null, emptyList())),
)

/** A level 1 fighter of the swimming human. */
val A_SWIMMING_FIGHTER: CharacterBuild = buildOf(species = A_SWIMMING_HUMAN).built()

/** A human made up with a Climb Speed and a Swim Speed each equal to its 30-foot Speed. */
private val A_CLIMBING_SWIMMING_HUMAN = Species(
    srdSpecies("climbing-swimming-human"), 30,
    listOf(Feature(featureId("climber-and-swimmer"), "Climber and Swimmer", listOf(Passive.ClimbSpeed, Passive.SwimSpeed), null, emptyList())),
)

/** A level 1 fighter of the human that climbs and swims. */
val A_CLIMBING_SWIMMING_FIGHTER: CharacterBuild = buildOf(species = A_CLIMBING_SWIMMING_HUMAN).built()

/** The hunter shark, [exhausted] by so many levels, having dashed or not, under any other [effects]. */
fun aHunterShark(exhausted: Int = 0, dashed: Boolean = false, effects: List<ActiveEffect> = emptyList()): Actor {
    val dash = if (dashed) listOf(tookThe(Tactic.Dash, by = SHARK)) else emptyList()
    return fighter(SHARK, Actor.Side.Enemy, hp = 45, exhaustion = exhausted, statBlock = HUNTER_SHARK, effects = dash + effects)
}

/** Slowed, as by a Slow spell. */
val SLOWED = ActiveEffect(ActiveEffect.Source.of("test:slow"), SHARK, ActiveEffect.What.Changes(Modifier.Slowed), ActiveEffect.Lasts.UntilEnded)

/** The fighter with nothing to hand, so it walks its 30 feet, of [build] if given. */
fun aSwimmingFighter(build: CharacterBuild? = null): Actor {
    val fighter = aRunAs(SRD_FIGHTER).player
    return fighter.copy(build = build ?: fighter.build, inventory = Actor.Inventory(emptyList(), emptyList()))
}

/** A fight on the strip [codes] with [mover] on the square [at], having moved [moved] feet. */
fun aStripFight(codes: String, mover: Actor, at: Int, moved: Int = 0): DndState {
    val deep = codes.withIndex().filter { it.value == 'W' }.map { Square(it.index, 0) }.toSet()
    val difficult = codes.withIndex().filter { it.value == '~' }.map { Square(it.index, 0) }.toSet()
    val terrain = Terrain(GridSize(codes.length, 1), Walls(emptySet(), emptySet()), difficult, emptySet(), emptySet(), deep = deep)
    val combat = Combat(
        A_FIGHT, listOf(mover.id), 0, 1, placed(codes.length, 1, mover.id to Square(at, 0)), terrain,
        NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(),
    )
    return DndState(listOf(mover), combat = combat).standing(mover.id, Square(at, 0), moved)
}

/** Where [mover] can move in a fight, each square as its column and the feet it costs, "x/feet", left to right. */
fun DndState.swimsOf(mover: ActorId): List<String> =
    actors.getValue(mover).squaresToMove(this, SWIM_RULEBOOK).map { it.reach }.sortedBy { it.square.x }
        .map { "${it.square.x}/${it.feet}" }
