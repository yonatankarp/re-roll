package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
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
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence

/**
 * The start of [encounter] in [state]: its monsters join (in sunlight, all but those it would burn, and underwater, all
 * but those water harms), each fresh at its stat block's Hit Points under `<encounter>:<monster>-<n>`, everyone rolls Initiative (the side the story caught unaware with Disadvantage), the
 * party that still lives first and then the monsters as listed, and each side takes its place on the map, or in rows without one, on the map's ground or on open ground. A
 * monster still to arrive rolls no Initiative and stands nowhere yet, but its square is kept for it. The fight keeps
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
    val party = state.actors.values.filter { it.side == Actor.Side.Party && !it.isDead }
    val fielded = encounter.fielded.flatMap { line ->
        val id = Monster.Id(line.monster)
        val monster = checkNotNull(rulebook.monster(id)) { "No stat block for $id" }
        // shortcut: a stat block whose sensitivity burns it in sunlight is not fielded in a sunlit fight, as without its
        // burn it would play stronger than printed; field it when the burn at the start of its turn plays.
        if (encounter.sunlight && monster.lightSensitivity?.burns == true) return@flatMap emptyList()
        // shortcut: a stat block that water harms is not fielded underwater, as without the harm it would play stronger
        // than printed; field it when the harm plays.
        if (encounter.underwater && monster.waterSusceptible) return@flatMap emptyList()
        (1..line.count).map { number ->
            val fresh = freshMonster(ActorId("${encounter.id}:${line.monster.name}-$number"), id, monster)
            Fielded(line, if (encounter.underwater) fresh.underwaterFrom(1, rulebook) else fresh, monster)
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
    // shortcut: under the sky in daylight its lights are left out, since the ground keeps no apart which Bright Light
    // is the sun's and a lit square would be taken for sunlight (weaker: less light); upgrade when it does.
    val ground = encounter.battlemap?.let { map ->
        map.terrain.opening(
            partyIds.mapNotNull { placement.positions[it] },
            monsters.mapNotNull { placement.positions[it.actor.id] },
        ).let { opened -> if (encounter.sunlight) opened else opened.litBy(map.lights) }
    }?.withSunlight(encounter.sunlight)
        ?: Terrain(placement.grid, Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(), sunlit = encounter.sunlight)
    val terrain = if (encounter.underwater) ground.underwater() else ground
    val fighters =
        party.map { it to partyInitiative(it) } + monsters.map { it.actor to it.monster.initiative }
    fun started(order: List<ActorId>, share: PartyShare?) = DndEvent.CombatStarted(
        encounter.id, monsters.map { it.actor }, order, placement, terrain, options, encounter.loot, share,
        encounter.battlemap?.picture, planOf(fielded, setOut), encounter.battlemap?.objects.orEmpty(), encounter.underwater,
    )
    // The party lights what it carries as the fight starts, where it would see nothing without; no flame burns underwater.
    val setUp = state.apply(started(fighters.map { it.first.id }, null))
    val lights = if (encounter.underwater) emptyList() else setUp.lightsLitBy(party, rulebook)
    val lit = lights.fold(setUp, DndState::apply)
    // Ties keep the order the fighters were listed in, so a seed gives the same order everywhere. Initiative is a
    // Dexterity check, so the light that harms a creature where it starts hampers it, the party's lights among it.
    val order = fighters.mapIndexed { place, (actor, initiative) ->
        val inHarmfulLight = lit.hamperedByLight(actor, LightSensitivity.Roll.Checks, rulebook)
        val hampered = inHarmfulLight || state.incapacitatedByStory(actor.id)
        Triple(actor.id, place, rolledInitiative(actor, initiative, state.surprise, hampered, dice))
    }.sortedWith(compareByDescending<Triple<ActorId, Int, Int>> { it.third }.thenBy { it.second }).map { it.first }
    // Weighed as the fight starts, on everyone in it the party sees, and kept unless it later sees more foes.
    val share = state.apply(started(order, null)).weighedShare(rulebook)
    val breath = party.takeIf { encounter.underwater }.orEmpty()
        .mapNotNull { member -> member.breathHeld(1, rulebook)?.let { Occurrence.Own(DndEvent.EffectAdded(member.id, it)) } }
    return listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(encounter.id)), Occurrence.Own(started(order, share))) +
        takingHold(state, party, monsters.map { it.actor }) + breath + lights.map { Occurrence.Own(it) }
}

// One creature an encounter fields, with the line it is fielded on and its stat block.
private class Fielded(val line: DndEncounter.Fielded, val actor: Actor, val monster: Monster)

// What the encounter's lines say of how the fight goes on, each by the creatures fielded on it, set out on [setOut].
private fun planOf(fielded: List<Fielded>, setOut: Placement): FightPlan = FightPlan(
    arrivals = fielded.mapNotNull { each ->
        each.line.arrives?.let { arrives ->
            FightPlan.Arrival(arrives, each.actor.id, checkNotNull(each.actor.monster), setOut.positions[each.actor.id])
        }
    },
    breaks = fielded.filter { it.line.flees != null || it.line.surrenders != null }
        .associate { it.actor.id to FightPlan.Breaks(it.line.flees, it.line.surrenders) },
    endings = fielded.groupBy { it.line }.mapNotNull { (line, each) ->
        line.endsFight?.let { FightPlan.Ending(each.map { it.actor.id }, it) }
    },
)

/**
 * [actor]'s Initiative roll: a d20 and its [initiative], with Advantage while Invisible or with a feature that gives it,
 * as Remarkable Athlete, and Disadvantage while Incapacitated, on the side the story [caught] unaware, or [hampered] by
 * the light that harms it or a condition the story left it that incapacitates it.
 */
private fun rolledInitiative(actor: Actor, initiative: Int, caught: Actor.Side?, hampered: Boolean, dice: Dice): Int {
    val advantage = actor.has(Condition.Invisible) || Passive.InitiativeAdvantage in actor.build?.passives.orEmpty()
    val disadvantage = actor.isIncapacitated || actor.side == caught || hampered
    return actor.rollD20Test(Edge.of(advantage, disadvantage), initiative, null, dice).total
}

/** A party member's Initiative: what its character adds to the roll. */
private fun partyInitiative(actor: Actor): Int =
    actor.initiativeBonus(checkNotNull(actor.build) { "${actor.id.value} has no character to fight with" })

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
