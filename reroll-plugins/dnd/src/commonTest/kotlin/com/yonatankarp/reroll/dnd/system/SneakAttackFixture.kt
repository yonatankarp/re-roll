package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// The rogue's Sneak Attack on a hit: rogues of each level up to 3, the weapons they may strike with, and fights where a
// goblin at 30 Hit Points stands on 5,4, beside the rogue on 5,5 or shot at from 5,8 with allies about.

/** The rogue pregen at level 2: still one d6 of Sneak Attack, and Cunning Action. */
val A_LEVEL_TWO_ROGUE: CharacterBuild = roguePregen(2).built()

/** The rogue pregen at level 3: two d6s of Sneak Attack, and Steady Aim. */
val A_LEVEL_THREE_ROGUE: CharacterBuild = roguePregen(3).built()

/** The mark Sneak Attack leaves on [actor] once dealt, until its next turn begins. */
fun sneakAttackUsed(actor: ActorId = ActorId.PLAYER): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.OncePerTurnUsed(actor, SNEAK_ATTACK_MARK))

val SNEAK_ATTACK_MARK = Actor.TurnMark.of("sneak-attack")

val RAPIER = KnownAction.Id.Wielded(srdItem("rapier"))
val LIGHT_CROSSBOW = KnownAction.Id.Wielded(srdItem("light-crossbow"))
val JAVELIN = KnownAction.Id.Wielded(srdItem("javelin"))
val THROWN_JAVELIN = KnownAction.Id.Thrown(srdItem("javelin"))
val HANDAXE = KnownAction.Id.Wielded(srdItem("handaxe"))
val QUARTERSTAFF = KnownAction.Id.Wielded(srdItem("quarterstaff"))

/** The arena's rules, knowing besides a rapier, a light crossbow, a javelin, a handaxe and a quarterstaff. */
private val SNEAKING_RULES = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR,
            SRD_WEAPONS + mapOf(
                srdItem("rapier") to SrdEquipment.rapier,
                srdItem("light-crossbow") to SrdEquipment.lightCrossbow,
                srdItem("javelin") to SrdEquipment.javelin,
                srdItem("handaxe") to SrdEquipment.handaxe,
                srdItem("quarterstaff") to SrdEquipment.quarterstaff,
            ),
            SRD_SHIELDS, SRD_MONSTERS, items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

/** The rogue pregen as the player, playing [build], with [effects] on it and [marks] left this turn. */
fun aRogue(
    build: CharacterBuild = SRD_ROGUE.build,
    effects: List<ActiveEffect> = emptyList(),
    marks: List<Actor.TurnMark> = emptyList(),
): Actor = thePlayer(SRD_ROGUE, effects).copy(build = build, usedThisTurn = marks)

/** [rogue] on 5,5 beside a goblin at 30 Hit Points on 5,4, the rogue's turn. */
fun aGoblinBesideTheRogue(rogue: Actor = aRogue()): DndState =
    anArena(rogue to Square(5, 5), aGoblin(hp = 30) to Square(5, 4))

/** The rogue on 5,8, then [others] each on its square, then a goblin at 30 Hit Points on 5,4, the rogue's turn. */
fun aGoblinShotAtAmong(vararg others: Pair<Actor, Square>, rogue: Actor = aRogue()): DndState =
    anArena(rogue to Square(5, 8), *others, aGoblin(hp = 30) to Square(5, 4))

/** [weapon] the only thing the rogue carries. */
fun aRogueWith(weapon: String): Actor =
    aRogue().copy(inventory = Actor.Inventory(listOf(srdItem(weapon)), emptyList()))

/** The player's hit with [action] on the goblin in [state], rolled with [edge], on dice showing [faces]. */
fun sneakingIn(
    state: DndState,
    action: KnownAction.Id,
    vararg faces: Int,
    critical: Boolean = false,
    edge: Edge = Edge.None,
): Dealt {
    val dice = ScriptedDice(faces.toList())
    val hit = DndFrame.ApplyHit(ActorId.PLAYER, action, GOBLIN, critical, edge)
    val result = SNEAKING_RULES.runFrame(hit, state, dice)
    return Dealt(result.events, faces.take(faces.size - dice.left.size))
}
