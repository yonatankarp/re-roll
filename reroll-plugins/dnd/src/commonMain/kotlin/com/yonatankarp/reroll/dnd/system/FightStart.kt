package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The start of [encounter] in [state]: its monsters join (in sunlight, all but those it would burn, and underwater, all
 * but those water harms), each fresh at its stat block's Hit Points under `<encounter>:<monster>-<n>`, or as the party
 * left it when it last ran from the fight, the dead and those that left it not fielded again, everyone rolls
 * Initiative (the side the story caught unaware with Disadvantage), the
 * party that still lives and is not set apart ([fielded]) first and then the monsters as listed, and each side takes its place on the map, or in rows without one, on the map's ground or on open ground. A
 * monster still to arrive rolls no Initiative and stands nowhere yet, but its square is kept for it, and one arriving at
 * an Initiative count is kept ahead of those that rolled below it. The fight keeps
 * the adventure's [options] for how it may end, the encounter's loot, the picture its map is cropped from, the share
 * of damage the party takes, weighed as it starts, and what the encounter says of who arrives, who gives up and what
 * wins it early. Underwater, every square is deep water, and each creature that breathes only air holds its breath
 * from the start. The conditions the story left the party take hold as it starts.
 */
internal fun startFight(
    encounter: DndEncounter,
    options: Encounter.Options,
    state: DndState,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val party = state.fielded(encounter.apart)
    val retreat = state.retreats[encounter.id]
    val gone = mutableListOf<ContentId>()
    val fielded = encounter.fielded.flatMap { line ->
        val id = Monster.Id(line.monster)
        val monster = checkNotNull(rulebook.monster(id)) { "No stat block for $id" }
        if (!encounter.fields(monster)) return@flatMap emptyList()
        (1..line.count).mapNotNull { number ->
            val fresh = freshMonster(ActorId("${encounter.id}:${line.monster.name}-$number"), id, monster)
            fresh.asRetreatLeftIt(retreat, rulebook)
                ?.let { Fielded(line, if (encounter.underwater) it.underwaterFrom(1, rulebook) else it, monster) }
                ?: null.also { gone += line.monster }
        }
    }
    val monsters = fielded.filter { it.line.arrives == null }
    val partyIds = party.map { it.id }
    // Those still to arrive are set out with the rest, so each has its start square kept for it.
    val everyMonster = fielded.map { it.actor.id }
    val setOut = encounter.battlemap?.place(partyIds, everyMonster) ?: Placement.sides(partyIds, everyMonster)
    val arriving = fielded.filter { it.line.arrives != null }.map { it.actor.id }.toSet()
    val placement = Placement(setOut.grid, setOut.positions - arriving)
    // The map's walls with the corners opened that keep the party from being shut in where it starts, lit by its lights.
    // shortcut: under the sky in daylight its lights raise Darkness to Dim Light and no further, since the ground keeps
    // no apart which Bright Light is the sun's and a square they lit bright would be taken for sunlight (weaker: less
    // light, and none left dark to hide in); upgrade when it does.
    val ground = encounter.battlemap?.let { map ->
        map.terrain.opening(
            partyIds.mapNotNull { placement.positions[it] },
            monsters.mapNotNull { placement.positions[it.actor.id] },
        ).litBy(map.lights, dimOnly = encounter.sunlight)
    }?.withSunlight(encounter.sunlight)
        ?: Terrain(placement.grid, Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(), sunlit = encounter.sunlight)
    val terrain = if (encounter.underwater) ground.underwater() else ground
    val fighters =
        party.map { it to partyInitiative(it) } + monsters.map { it.actor to it.monster.initiative }

    // Before Initiative is rolled no one is yet behind a count, as the party lights what it carries.
    fun started(order: List<ActorId>, share: PartyShare?, initiatives: Map<ActorId, Int> = emptyMap()) = DndEvent.CombatStarted(
        encounter.id, monsters.map { it.actor }, order, placement, terrain, options, encounter.loot, share,
        encounter.battlemap?.picture, planOf(fielded, setOut, gone.groupingBy { it }.eachCount(), initiatives),
        encounter.battlemap?.objects.orEmpty(), encounter.underwater, lairOf(encounter.lair, fielded),
    )
    // The party lights what it carries as the fight starts, where it would see nothing without; no flame burns
    // underwater, so there the lights it holds burning go out.
    val setUp = state.apply(started(fighters.map { it.first.id }, null))
    val lights = if (encounter.underwater) state.quenched(party, rulebook) else setUp.lightsLitBy(party, rulebook)
    val lit = lights.fold(setUp, DndState::apply)
    // Ties keep the order the fighters were listed in, so a seed gives the same order everywhere. Initiative is a
    // Dexterity check, so the light that harms a creature where it starts hampers it, the party's lights among it.
    val rolled = fighters.mapIndexed { place, (actor, initiative) ->
        val inHarmfulLight = lit.hamperedByLight(actor, LightSensitivity.Roll.Checks, rulebook)
        val hampered = inHarmfulLight || state.incapacitatedByStory(actor.id)
        Triple(actor.id, place, rolledInitiative(actor, initiative, state.surprise, hampered, dice))
    }
    val order = rolled.sortedWith(compareByDescending<Triple<ActorId, Int, Int>> { it.third }.thenBy { it.second }).map { it.first }
    val initiatives = rolled.associate { it.first to it.third }
    // Weighed as the fight starts, on everyone in it the party sees, and kept unless it later sees more foes.
    val share = state.apply(started(order, null, initiatives)).weighedShare(rulebook)
    val breath = party.takeIf { encounter.underwater }.orEmpty()
        .mapNotNull { member -> member.breathHeld(1, rulebook)?.let { Occurrence.Own(DndEvent.EffectAdded(member.id, it)) } }
    return listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id)), Occurrence.Own(started(order, share, initiatives))) +
        takingHold(state, party, monsters.map { it.actor }) + breath + lights.map { Occurrence.Own(it) }
}

// Whether [this] encounter fields creatures of [monster]'s stat block at all.
// shortcut: a stat block whose sensitivity burns it in sunlight is not fielded in a sunlit fight, as without its burn it
// would play stronger than printed; field it when the burn at the start of its turn plays.
// shortcut: a stat block that water harms is not fielded underwater, as without the harm it would play stronger than
// printed; field it when the harm plays.
private fun DndEncounter.fields(monster: Monster): Boolean =
    !(sunlight && monster.lightSensitivity?.burns == true) && !(underwater && monster.waterSusceptible)

/**
 * Whether [this] encounter, fought in the lair of the one legendary creature it fields (`lair: true`), would field more
 * than one legendary creature by the stat blocks [statBlock] gives for its monsters' ids, counting each creature of each
 * line as written, those still to arrive among them: then it is fought in no one's lair. A monster with no stat block
 * counts as none.
 */
fun DndEncounter.lairOfMoreThanOneLegend(statBlock: (ContentId) -> Monster?): Boolean =
    lair == DndEncounter.Lair.OfItsLegend && fielded.sumOf { line ->
        statBlock(line.monster)?.takeIf { it.isLegendary && fields(it) }?.let { line.count } ?: 0
    } > 1

// The creature whose lair the fight is fought in: the first [fielded] of the monster the encounter names, or the one
// legendary creature it fields; none where it fields none of them, or more than one legendary creature where it names
// none. shortcut: `lair: true` with more than one legendary creature plays outside the lair (weaker: the base counts),
// told where its encounter is weighed against the stat blocks ([lairOfMoreThanOneLegend]); `lair: <monster id>` says
// whose lair it is.
private fun lairOf(lair: DndEncounter.Lair?, fielded: List<Fielded>): ActorId? = when (lair) {
    null -> null
    is DndEncounter.Lair.Of -> fielded.firstOrNull { it.line.monster == lair.monster }?.actor?.id
    DndEncounter.Lair.OfItsLegend -> fielded.singleOrNull { it.monster.isLegendary }?.actor?.id
}

// One creature an encounter fields, with the line it is fielded on and its stat block.
private class Fielded(val line: DndEncounter.Fielded, val actor: Actor, val monster: Monster)

// What the encounter's lines say of how the fight goes on, each by the creatures fielded on it, set out on [setOut]. A
// line's creatures gone since the party last ran from its fight have fallen already, so fewer of those fielded need fall,
// and the creatures of each stat block [gone] count as fallen to the breaks that wait on them. One arriving at a count
// comes in ahead of those whose [initiatives] are below it.
private fun planOf(fielded: List<Fielded>, setOut: Placement, gone: Map<ContentId, Int>, initiatives: Map<ActorId, Int>): FightPlan = FightPlan(
    arrivals = fielded.mapNotNull { each ->
        each.line.arrives?.let { arrives ->
            val behind = (arrives as? Arrives.Count)?.let { at -> initiatives.filterValues { it < at.count }.keys }.orEmpty()
            FightPlan.Arrival(arrives, each.actor.id, checkNotNull(each.actor.monster), setOut.positions[each.actor.id], behind)
        }
    },
    breaks = fielded.filter { it.line.flees != null || it.line.surrenders != null }
        .associate { it.actor.id to FightPlan.Breaks(it.line.flees?.lessGone(gone), it.line.surrenders?.lessGone(gone)) },
    endings = fielded.groupBy { it.line }.mapNotNull { (line, each) ->
        // As many gone as win the fight would have won it before the party ran, so at least one of those fielded falls.
        val gone = line.count - each.size
        line.endsFight?.let { falls -> FightPlan.Ending(each.map { it.actor.id }, (falls - gone).coerceAtLeast(1)) }
    },
)

/**
 * [this] break with the creatures [gone] since the party last ran from the fight counted as fallen: a stat block with as
 * many gone as it waits on is met already, and the rest need that many fewer to fall. One met on every stat block is met
 * while the monster stands, at any Hit Points.
 */
private fun Break.lessGone(gone: Map<ContentId, Int>): Break {
    if (this !is Break.Falls) return this
    val waiting = monsters.filter { (gone[it] ?: 0) < count }
    if (waiting.isEmpty()) return Break.AtHp(Int.MAX_VALUE, group)
    // shortcut: a break on several stat blocks with different numbers gone needs the fewest more to fall on each (weaker
    // than printed, sooner), as a break keeps one count; until a break keeps a count for each.
    return Break.Falls(waiting, count - waiting.maxOf { gone[it] ?: 0 }, group)
}

/**
 * [actor]'s Initiative roll: a d20 and its [initiative], with Advantage while Invisible or with a feature that gives it,
 * as Remarkable Athlete, and Disadvantage while Incapacitated, on the side the story [caught] unaware, or [hampered] by
 * the light that harms it or a condition the story left it that incapacitates it.
 */
private fun rolledInitiative(actor: Actor, initiative: Int, caught: Actor.Side?, hampered: Boolean, dice: Dice): Int {
    val advantage = (actor.has(Condition.Invisible) && !actor.isOutlined) || Passive.InitiativeAdvantage in actor.build?.passives.orEmpty()
    val disadvantage = actor.isIncapacitated || actor.side == caught || hampered
    return actor.rollD20Test(Edge.of(advantage, disadvantage), initiative, null, dice).total
}

/** A party member's Initiative: what its character adds to the roll. */
private fun partyInitiative(actor: Actor): Int =
    actor.initiativeBonus(checkNotNull(actor.build) { "${actor.id.value} has no character to fight with" })

/**
 * [this] fresh monster as the party left it when it last ran from the fight, kept as it was; fresh when there is no
 * [retreat] or it was still to arrive; null, not fielded, when it is gone: dead, or having left the fight.
 */
internal fun Actor.asRetreatLeftIt(retreat: Retreat?, rulebook: Rulebook): Actor? {
    if (retreat == null || id in retreat.toArrive) return this
    return retreat.standing[id]?.let { asLeft(it, rulebook) }
}

/**
 * [this] monster as fielded fresh, but as [foe] left it: its Hit Points, kept to the maximum it has as left, what it
 * spent, its lasting effects and Exhaustion.
 */
internal fun Actor.asLeft(foe: Retreat.Foe, rulebook: Rulebook): Actor =
    copy(tempHp = foe.tempHp, spent = foe.spent, effects = foe.effects, exhaustion = foe.exhaustion)
        .let { it.copy(hp = minOf(foe.hp, it.maxHp(rulebook))) }

/** A monster as a fight begins: on the enemy side, at its full Hit Points, with a whole turn and nothing else. */
internal fun freshMonster(id: ActorId, statBlock: Monster.Id, monster: Monster) = Actor(
    id = id,
    side = Actor.Side.Enemy,
    hp = monster.stats().maxHp,
    tempHp = 0,
    deathSaves = Actor.DeathSaves.None,
    effects = emptyList(),
    exhaustion = Actor.Exhaustion.of(0),
    budget = Actor.Budget.Whole,
    usedThisTurn = emptyList(),
    spent = Actor.Spent.Nothing,
    inventory = Actor.Inventory(emptyList(), emptyList()),
    build = null,
    heroicInspiration = false,
    monster = statBlock,
)
