package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Objects on a fight's map that can be broken, and the fighter (longsword +5, 1d8+3 slashing; shortbow +3) attacking them.

val THE_CRATE = MapObject.Id("crate")
val WITH_THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))
val WITH_THE_SHORTBOW = KnownAction.Id.Wielded(srdItem("shortbow"))

/** The fighter's Unarmed Strike. */
val BARE_HANDED = KnownAction.Id.UnarmedStrike

/** A crate on [at] (5,4 unless the test says), Armor Class [ac], [hp] Hit Points, with what the test writes of it. */
fun aCrate(
    vararg at: Square = arrayOf(Square(5, 4)),
    ac: Int = 15,
    hp: Int = 10,
    immune: Set<DamageType> = emptySet(),
    resists: Set<DamageType> = emptySet(),
    vulnerable: Set<DamageType> = emptySet(),
    threshold: Int? = null,
    fills: Boolean = false,
    id: MapObject.Id = THE_CRATE,
) = MapObject(id, at.toSet(), ac, hp, immune, resists, vulnerable, threshold, fills)

/**
 * A fight between [standing], each on its square, the first one's turn, on [terrain] (open ground unless the test draws
 * some) with [things] on the map, each at the Hit Points it has left, cropped from [picture] when the test fogs it, the
 * party having seen its cells [revealed], under the [plan] its encounter set.
 */
fun anArenaWith(
    things: List<Combat.Thing>,
    vararg standing: Pair<Actor, Square>,
    terrain: Terrain = openGround(30, 30),
    picture: Picture? = null,
    revealed: Set<Square> = emptySet(),
    plan: FightPlan = FightPlan.NONE,
): DndState {
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1,
        placed(terrain.grid.width, terrain.grid.height, *standing.map { (it, at) -> it.id to at }.toTypedArray()),
        terrain, NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), picture, plan, things,
    )
    val seen = if (picture == null || revealed.isEmpty()) emptyMap() else mapOf(picture.id to revealed)
    return DndState(standing.map { it.first }, ARENA_PURSE, combat = combat, revealed = seen)
}

/** The fighter on 5,5 beside [thing], whole unless [hp] says, and a goblin far off on 20,20. */
fun theFighterBeside(thing: MapObject, hp: Int = thing.maxHp, terrain: Terrain = openGround(30, 30)) = anArenaWith(
    listOf(Combat.Thing(thing, hp)), thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(20, 20), terrain = terrain,
)

/** The object events of the player attacking [thing] with [action] in this fight, on dice showing [faces] in turn. */
fun DndState.smashing(vararg faces: Int, thing: MapObject.Id = THE_CRATE, action: KnownAction.Id = WITH_THE_LONGSWORD) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Smash(action, thing)), this, ScriptedDice(faces.toList()))
        .events.mapNotNull { (it as? Occurrence.Own)?.event }
        .filter { it is DndEvent.RollReported || it is DndEvent.ObjectDamaged || it is DndEvent.ObjectDestroyed }

/** The player's roll against [thing] [with] the longsword unless the test says: rolled [natural], total [total], at [ac], the d20 [setAside] where two were. */
fun rolledAgainst(
    natural: Int,
    total: Int,
    ac: Int,
    hit: Boolean,
    critical: Boolean = false,
    thing: MapObject.Id = THE_CRATE,
    setAside: Int? = null,
    with: KnownAction.Id = WITH_THE_LONGSWORD,
) =
    DndEvent.RollReported(
        ActorId.PLAYER, face(natural), total,
        DndEvent.RollReported.Against.Object(
            thing, ac, if (hit) AttackOutcome.Hit(critical) else AttackOutcome.Miss,
            with,
        ),
        setAside?.let(::face),
    )

/** The options of the turn going on that attack an object on the map, as [TACTIC_RULES] offer them. */
fun DndState.smashesOffered(): List<Option> = offeredTurn().filter { it.id.value.startsWith("smash:") }

/** The option of the player's [action] at the object [thing]. */
fun smashOption(action: KnownAction.Id, thing: MapObject.Id = THE_CRATE): Option = TurnChoice.Smash(action, thing).option
