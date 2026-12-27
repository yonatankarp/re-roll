package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

// Fights wholly underwater, and the goblin warriors made up for them (Scimitar +4, slashing, 5 feet; Shortbow +4,
// piercing, 80/320 feet; Constitution 10): one that breathes water, one that holds its breath an hour, one that water
// harms, one immune to Exhaustion, one with a 30-foot Swim Speed, and one whose only attack is a spell's.

private fun aGoblinWarriorMadeUp(
    breathesWater: Boolean = false,
    holdBreath: Int? = null,
    waterSusceptible: Boolean = false,
    immuneToExhaustion: Boolean = false,
    swims: Boolean = false,
    printed: List<Monster.Printed>? = null,
): Monster {
    val goblin = SrdMonsters.goblinWarrior
    return Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
        printed ?: goblin.actions, null,
        initiative = 2, speed = 30, damageResponse = goblin.damageResponse, advantageDamage = null, bonusTactics = emptySet(),
        creatureType = goblin.creatureType, immuneToExhaustion = immuneToExhaustion,
        speeds = if (swims) mapOf(Monster.Movement.Swim to 30) else emptyMap(),
        breathesWater = breathesWater, holdBreath = holdBreath, waterSusceptible = waterSusceptible,
    )
}

/** A goblin made up to breathe water. */
val GILLED_GOBLIN = testMonster("gilled-goblin")

/** A goblin made up to hold its breath for an hour. */
val BREATH_HOLDING_GOBLIN = testMonster("breath-holding-goblin")

/** A goblin made up as one water harms, as a fire elemental. */
val WATER_SHY_GOBLIN = testMonster("water-shy-goblin")

/** A goblin made up immune to Exhaustion. */
val TIRELESS_GOBLIN = testMonster("tireless-goblin")

/** A goblin made up with a 30-foot Swim Speed. */
val SWIMMING_GOBLIN = testMonster("swimming-goblin")

/** A goblin made up whose one attack, Water Bolt (+4, cold, 60/120 feet), is a spell's. */
val SPELL_SLINGING_GOBLIN = testMonster("spell-slinging-goblin")

private val WATER_BOLT = Monster.Action(
    "Water Bolt", Attack(4, listOf(printed("1d10", 0, DamageType.Cold)), Attack.Range(120, normal = 60)), spell = true,
)

private val UNDERWATER_GOBLINS = mapOf(
    GILLED_GOBLIN to aGoblinWarriorMadeUp(breathesWater = true),
    BREATH_HOLDING_GOBLIN to aGoblinWarriorMadeUp(holdBreath = 60),
    WATER_SHY_GOBLIN to aGoblinWarriorMadeUp(waterSusceptible = true),
    TIRELESS_GOBLIN to aGoblinWarriorMadeUp(immuneToExhaustion = true),
    SWIMMING_GOBLIN to aGoblinWarriorMadeUp(swims = true),
    SPELL_SLINGING_GOBLIN to aGoblinWarriorMadeUp(printed = listOf(WATER_BOLT)),
).mapKeys { (id, _) -> Monster.Id(id) }

/** The rulebook of a run with the SRD's fighter and wizard, gear and monsters, and the goblins made up for water. */
val WATER_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + UNDERWATER_GOBLINS,
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

val WATER_RULES = DndSystem(WATER_RULEBOOK)

/** A human made up who breathes water. */
private val A_GILLED_HUMAN = Species(
    srdSpecies("gilled-human"), 30,
    listOf(Feature(featureId("gills"), "Gills", listOf(Passive.WaterBreathing), null, emptyList())),
)

/** A level 1 fighter of the gilled human, Constitution 10. */
val A_GILLED_FIGHTER: CharacterBuild = buildOf(species = A_GILLED_HUMAN).built()

/** A level 1 fighter of Constitution [constitution] and no other score above 10. */
fun aFighterOfConstitution(constitution: Int): CharacterBuild = buildOf(abilityScores(constitution = constitution)).built()

/** The player playing [build] with nothing to hand, so its Unarmed Strike alone, under [effects]. */
fun thePlayerAs(build: CharacterBuild, effects: List<ActiveEffect> = emptyList(), exhaustion: Int = 0): Actor =
    thePlayer(SRD_FIGHTER, effects = effects, exhaustion = exhaustion)
        .copy(build = build, inventory = Actor.Inventory(emptyList(), emptyList()))

/** The goblin made up as [statBlock] with [effects] on it. */
fun aGoblinMadeUp(statBlock: ContentId, id: ActorId = GOBLIN, effects: List<ActiveEffect> = emptyList(), exhaustion: Int = 0): Actor =
    aGoblin(id, effects = effects, exhaustion = exhaustion, statBlock = statBlock)

/**
 * [standing] fought wholly underwater, in [round], the first one's turn unless [index] says whose, under the [plan] its
 * encounter set out.
 */
fun anUnderwaterArena(vararg standing: Pair<Actor, Square>, round: Int = 1, index: Int = 0, plan: FightPlan = FightPlan.NONE): DndState =
    anArena(*standing, index = index, plan = plan).foughtUnderwater(round)

/** The same fight, in [round] and wholly underwater. */
fun DndState.foughtUnderwater(round: Int = 1): DndState {
    val fight = checkNotNull(combat)
    val combat = Combat(
        fight.encounter, fight.order, fight.index, round, fight.placement, fight.terrain.underwater(), fight.options,
        fight.loot, fight.calmRounds, emptyMap(), fight.partyShare, fight.dropped, fight.picture, fight.plan, underwater = true,
    )
    return DndState(actors.values.toList(), gold, difficulty, combat)
}

/** The edge of [attacker]'s attack with [action] at [target] in [this] fight. */
fun DndState.underwaterEdgeOf(attacker: ActorId, action: KnownAction.Id, target: ActorId): Edge {
    val attacking = actors.getValue(attacker)
    val known = attacking.knownActions(WATER_RULEBOOK).first { it.id == action }
    return EdgeRule.exact(EdgeRule.Roll(this, attacking, actors.getValue(target), known, WATER_RULEBOOK))
}

/** The reef: one of each of [statBlocks] fought there, wholly underwater unless [underwater] says otherwise. */
fun theReef(vararg statBlocks: ContentId, underwater: Boolean = true): DndEncounter =
    when (val result = DndEncounter.of(Encounter.Id("reef"), statBlocks.map { DndEncounter.Fielded(it, 1) }, null, null, underwater = underwater)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The breath a creature holds coming into a fight underwater, until its turn in [round]. */
fun breathUntil(holder: ActorId, round: Int) = ActiveEffect(
    ActiveEffect.Source.of("breath"), holder, ActiveEffect.What.HoldingBreath, ActiveEffect.Lasts.UntilEnded,
    runsOut = ActiveEffect.RunsOut(holder, round),
)

/** The mark a level of Exhaustion gained suffocating leaves on [holder]. */
fun suffocatedOnce(holder: ActorId) =
    ActiveEffect(ActiveEffect.Source.of("suffocation"), holder, ActiveEffect.What.Suffocated, ActiveEffect.Lasts.UntilEnded)
