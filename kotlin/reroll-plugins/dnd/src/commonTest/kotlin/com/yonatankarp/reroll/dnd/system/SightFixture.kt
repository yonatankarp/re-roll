package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

// Fights in the dark: 30 by 30 squares in Bright Light, but Dim Light down column 10 (rows 0 to 14) and Darkness on
// every row from 15 down, with goblin warriors made up to print senses.

/** Squares 0 to 14 of column 10 are in Dim Light, and every square from row 15 down in Darkness. */
val DARKENED_GROUND = Terrain(
    GridSize(30, 30), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
    dim = (0..14).map { Square(10, it) }.toSet(),
    dark = (15..29).flatMap { y -> (0..29).map { x -> Square(x, y) } }.toSet(),
)

/** Goblin warriors whose stat blocks print Darkvision 60 ft., Blindsight 10 ft. or Truesight 30 ft. */
val SENSING_GOBLINS = mapOf(
    "darkvision" to SrdMonsters.goblinWarriorPrinting("Senses Darkvision 60 ft.; Passive Perception 9"),
    "blindsight" to SrdMonsters.goblinWarriorPrinting("Senses Blindsight 10 ft.; Passive Perception 9"),
    "truesight" to SrdMonsters.goblinWarriorPrinting("Senses Truesight 30 ft.; Passive Perception 9"),
).mapKeys { (name, _) -> Monster.Id(testMonster(name)) }

/** The rules' book with the SRD's pregens, monsters and gear, and the goblins made up with senses. */
val SIGHT_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
        SRD_MONSTERS + SENSING_GOBLINS,
        items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

val SIGHT_RULES = DndSystem(SIGHT_RULEBOOK)

fun aDarkvisionGoblin(id: ActorId = GOBLIN, vararg effects: Condition) =
    aGoblin(id, effects.map { given(it, by = ActorId.PLAYER) }, statBlock = testMonster("darkvision"))

fun aBlindsightGoblin(id: ActorId = GOBLIN, vararg effects: Condition) =
    aGoblin(id, effects.map { given(it, by = ActorId.PLAYER) }, statBlock = testMonster("blindsight"))

fun aTruesightGoblin(id: ActorId = GOBLIN, vararg effects: Condition) =
    aGoblin(id, effects.map { given(it, by = ActorId.PLAYER) }, statBlock = testMonster("truesight"))

/** The fighter, with [effects] on it, given by a goblin. */
fun theFighterWho(vararg effects: Condition): Actor = thePlayer(SRD_FIGHTER, effects.map { given(it, by = GOBLIN) })

/** A dragonborn's trait: Darkvision with a range of 60 feet. */
val SIGHTED_DRAGONBORN = Species(
    srdSpecies("sighted-dragonborn"),
    30,
    listOf(Feature(featureId("dragonborn-darkvision"), "Darkvision", listOf(Passive.Darkvision(60)), null, emptyList())),
)

/** The fighter as a dragonborn, who sees 60 feet into Darkness. */
fun theDragonbornFighter(): Actor = thePlayer(SRD_FIGHTER).copy(build = fighterPregen(1, SIGHTED_DRAGONBORN).built())

/** A fight on [DARKENED_GROUND] between the creatures [standing], each on its square, the first one's turn. */
fun aDarkenedArena(vararg standing: Pair<Actor, Square>): DndState = anArena(*standing, terrain = DARKENED_GROUND)

/** [attacker]'s attack roll with [action] at [target] in this fight, on d20s showing [faces] in turn. */
fun DndState.attackRolled(attacker: ActorId, action: KnownAction.Id, target: ActorId, vararg faces: Int): Attacked {
    val dice = ScriptedDice(faces.toList())
    val result = SIGHT_RULES.runFrame(DndFrame.AttackRoll(attacker, action, target), this, dice)
    return Attacked(result.events, faces.take(faces.size - dice.left.size))
}

/** What [actor] walking to [to] in this fight gives: what happened, and the frames to run next. */
fun DndState.walkingTo(actor: ActorId, to: Square) =
    SIGHT_RULES.runFrame(DndFrame.Move(actor, to), this, noDice()).let { it.events to it.next }

/** Whether the turn going on in this fight offers to Hide with the action. */
fun DndState.offersToHide(): Boolean =
    requireNotNull(SIGHT_RULES.nextDecision(this)).options.contains(TurnChoice.Hide(TurnChoice.Spending.Action).option)

/** The damage a round [actor] is likely to deal in this fight, as the judge weighs it. */
fun DndState.likelyDamageOf(actor: ActorId = ActorId.PLAYER): Double = threat(actors.getValue(actor), SIGHT_RULEBOOK)
