package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

// The two fights of the shipped goblin-ambush adventure (plugins/adventures/goblin-ambush/encounters.yaml), on its
// road map, and fights set up by hand, played as the engine plays them.

val GOBLIN_WARRIOR = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
val GOBLIN_CHIEF = requireNotNull(ContentId.parse("goblin-ambush:monster/chief"))

fun encounterOf(
    id: String,
    battlemap: Battlemap?,
    vararg fielded: DndEncounter.Fielded,
    loot: DndEncounter.Loot? = null,
    lair: DndEncounter.Lair? = null,
    apart: Boolean = false,
): DndEncounter =
    when (val result = DndEncounter.of(Encounter.Id(id), fielded.toList(), battlemap, loot, lair = lair, apart = apart)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Square(x, y) }

/** Two goblin warriors on the road, the party starting on its west side. */
val ROADSIDE_FIGHT = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 2),
)

/** The gate shut across the road's south-east gap, as both shipped fights' maps write it. */
val ROAD_GATE = MapObject(
    MapObject.Id("gate"), setOf(Square(11, 10), Square(12, 10)), 15, 18, emptySet(), emptySet(), emptySet(), null, true,
    name = "the gate", door = MapObject.Door.Closed,
)

/** [ROADSIDE_FIGHT] as it ships, its gate shut; the engine's tests fight the road without it. */
val ROADSIDE_FIGHT_AS_SHIPPED = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE, listOf(ROAD_GATE)),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 2),
)

/** The rearguard's loot: 30 gold pieces, a Potion of Healing, a Ring of Protection and scale mail. */
val REARGUARD_LOOT = DndEncounter.Loot(
    Coins.of(3000),
    listOf("potion-of-healing", "ring-of-protection", "scale-mail").map(::srdItem),
)

/** A goblin warrior and the goblin chief further down the road, guarding [REARGUARD_LOOT]. */
val REARGUARD_FIGHT = encounterOf(
    "rearguard",
    battlemapOf(ROAD, squares(5 to 4, 5 to 5, 5 to 6, 4 to 5), squares(10 to 2, 10 to 7, 11 to 4), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 1),
    DndEncounter.Fielded(GOBLIN_CHIEF, 1),
    loot = REARGUARD_LOOT,
)

/** [REARGUARD_FIGHT] as it ships, its gate shut as on the roadside; the engine's tests fight the road without it. */
val REARGUARD_FIGHT_AS_SHIPPED = encounterOf(
    "rearguard",
    battlemapOf(ROAD, squares(5 to 4, 5 to 5, 5 to 6, 4 to 5), squares(10 to 2, 10 to 7, 11 to 4), ROAD_PICTURE, listOf(ROAD_GATE)),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 1),
    DndEncounter.Fielded(GOBLIN_CHIEF, 1),
    loot = REARGUARD_LOOT,
)

/** The roadside fight with no map: the sides face each other in rows. */
val ROADSIDE_IN_ROWS = encounterOf("roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2))

val ROADSIDE_GOBLIN_1 = ActorId("roadside:goblin-warrior-1")
val ROADSIDE_GOBLIN_2 = ActorId("roadside:goblin-warrior-2")
val REARGUARD_GOBLIN = ActorId("rearguard:goblin-warrior-1")
val REARGUARD_CHIEF = ActorId("rearguard:chief-1")
val ALLY = ActorId("ally")
val GOBLIN = ActorId("goblin")

/**
 * A creature for a fight set up by hand: on [side] at [hp], playing the fighter's build in the party and a goblin
 * warrior's stat block (or [statBlock]) as an enemy.
 */
fun fighter(
    id: ActorId,
    side: Actor.Side = Actor.Side.Party,
    hp: Int = 12,
    successes: Int = 0,
    failures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
    exhaustion: Int = 0,
    budget: Actor.Budget = Actor.Budget.Whole,
    usedThisTurn: List<Actor.TurnMark> = emptyList(),
    statBlock: ContentId = GOBLIN_WARRIOR,
) = Actor(
    id, side, hp, 0, Actor.DeathSaves(successes, failures), effects, Actor.Exhaustion.of(exhaustion), budget,
    usedThisTurn, Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = if (side == Actor.Side.Party) SRD_FIGHTER.build else null, heroicInspiration = false,
    monster = if (side == Actor.Side.Party) null else Monster.Id(statBlock),
)

/** A goblin warrior for a fight set up by hand, at its 10 Hit Points unless the test says otherwise. */
fun goblin(id: ActorId = GOBLIN, hp: Int = 10, exhaustion: Int = 0, budget: Actor.Budget = Actor.Budget.Whole) =
    fighter(id, Actor.Side.Enemy, hp = hp, exhaustion = exhaustion, budget = budget)

/** A goblin warrior as a fight brings it in: at its full Hit Points and with nothing else. */
fun aFreshGoblin(id: ActorId) = fighter(id, Actor.Side.Enemy, hp = 10)

/** The goblin chief as a fight brings it in, at its 15 Hit Points. */
fun aFreshChief(id: ActorId) = fighter(id, Actor.Side.Enemy, hp = 15, statBlock = GOBLIN_CHIEF)

fun conditioned(condition: Condition) =
    ActiveEffect(
        ActiveEffect.Source.of("test:effect"),
        ActorId.PLAYER,
        ActiveEffect.What.Has(condition),
        ActiveEffect.Lasts.UntilEnded,
    )

val A_FIGHT = Encounter.Id("test")

/** The party running from [A_FIGHT], leaving [goblin] untouched on its 10 Hit Points and none still to arrive. */
fun leavingUntouched(goblin: ActorId): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.Retreated(
        A_FIGHT,
        Retreat(mapOf(goblin to Retreat.Foe(10, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(0))), emptySet()),
    ),
)

/**
 * A fight between [actors] already going on: their turns in the order listed, [index]'s turn of [round], [calmRounds]
 * since anyone was hurt, with no way out, no loot and nothing planned by its encounter unless the test says otherwise.
 */
fun aFight(
    vararg actors: Actor,
    index: Int = 0,
    round: Int = 1,
    options: Encounter.Options = NO_WAY_OUT,
    loot: DndEncounter.Loot? = null,
    calmRounds: Int = 0,
    plan: FightPlan = FightPlan.NONE,
) = DndState(
    actors.toList(),
    combat = Combat(
        A_FIGHT, actors.map { it.id }, index, round, placed(10, 10), openGround(10, 10), options, loot, calmRounds,
        emptyMap(), null,
        emptyList(), plan = plan,
    ),
)

/** What a fight's start came to, as a test compares it: what happened, and every die rolled for it. */
data class Begun(val events: List<Occurrence<DndEvent>>, val rolls: List<Dice.Roll>)

/**
 * What a fight's start gives: the encounter begun, then the fight with its [monsters], [order] and [placement], at the
 * party's [share] of damage it was weighed at, null for the difficulty's own, on its map's picture, under the [plan] its
 * encounter set out, and the cells of the picture the party [saw] for the first time, if any.
 */
fun aStart(
    encounter: DndEncounter,
    monsters: List<Actor>,
    order: List<ActorId>,
    placement: Placement,
    share: PartyShare? = null,
    saw: Set<Square> = emptySet(),
    plan: FightPlan = FightPlan.NONE,
): List<Occurrence<DndEvent>> {
    val picture = encounter.battlemap?.picture
    val started = listOf(
        Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id)),
        Occurrence.Own(
            DndEvent.CombatStarted(
                encounter.id, monsters, order, placement,
                encounter.battlemap?.terrain ?: openGround(placement.grid.width, placement.grid.height),
                NO_WAY_OUT, encounter.loot, share, picture, plan,
            ),
        ),
    )
    if (picture == null || saw.isEmpty()) return started
    return started + Occurrence.Own(DndEvent.SquaresSeen(picture.id, saw))
}

/** Open ground of [width] by [height]: no wall, no difficult terrain and no cover. */
fun openGround(width: Int, height: Int) =
    Terrain(GridSize(width, height), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet())

/** Where everyone stands on a grid of [width] by [height]. */
fun placed(width: Int, height: Int, vararg positions: Pair<ActorId, Square>) =
    requireNotNull(Placement.parse(GridSize(width, height), positions.toMap())) { "A creature placed off the grid" }

/** [encounter] starting in [state] on the seed named. */
fun begunOn(state: DndState, encounter: DndEncounter, seed: String): Begun {
    val dice = seeded(seed)
    return Begun(THE_RULES.startEncounter(encounter, NO_WAY_OUT, state, dice).events, dice.rolls)
}

/** [encounter] starting in [state] on d20s showing [faces] in turn; the rolls are the faces it took. */
fun begunOnFaces(state: DndState, encounter: DndEncounter, vararg faces: Int): Begun {
    val dice = ScriptedDice(faces.toList())
    val events = THE_RULES.startEncounter(encounter, NO_WAY_OUT, state, dice).events
    return Begun(events, faces.take(faces.size - dice.left.size).map(::d20))
}

/**
 * [state] once [encounter] has begun on the seed named, under the [rules] (the fixtures' unless told otherwise), with
 * the story's [options] for how it may end (no way out unless told otherwise).
 */
fun DndState.fighting(encounter: DndEncounter, seed: String, rules: DndSystem = THE_RULES, options: Encounter.Options = NO_WAY_OUT): DndState =
    after(rules.startEncounter(encounter, options, this, seeded(seed)).events)

val NO_WAY_OUT = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = false)

/** What a decision asks, as a test compares it. */
data class Question(val id: String, val actor: ActorId, val prompt: String, val options: List<Option>)

fun Decision<DndFrame, DndResume>.question() = Question(id, actor, prompt, options)

/** One turn taken in a fight: who decided, what they answered, and what came of it, in order. */
data class Taken(val actor: ActorId, val answer: Option.Id, val events: List<Occurrence<DndEvent>>)

/**
 * The fight played from [state] for [turns] decisions with everyone ending its turn where it may and otherwise taking
 * the first option, as a dying creature rolls its Death Saving Throw. Each answer's frames run in order and their
 * events fold in. Stops early when nothing is asked.
 */
fun played(state: DndState, turns: Int, dice: Dice): Pair<List<Taken>, DndState> {
    var now = state
    val taken = mutableListOf<Taken>()
    repeat(turns) {
        val decision = THE_RULES.nextDecision(now) ?: return taken to now
        val answer = decision.options.find { it == TurnChoice.Pass.option }?.id ?: decision.options.first().id
        val events = mutableListOf<Occurrence<DndEvent>>()
        val frames = ArrayDeque(listOf(decision.answered(answer)))
        while (frames.isNotEmpty()) {
            val result = THE_RULES.runFrame(frames.removeFirst(), now, dice)
            events += result.events
            now = now.after(result.events)
            result.next.reversed().forEach { next ->
                when (next) {
                    is Next.Run -> frames.addFirst(next.frame)
                    is Next.Ask -> error("A frame asked a decision of its own: ${next.decision.id}")
                }
            }
        }
        taken += Taken(decision.actor, answer, events)
    }
    return taken to now
}
