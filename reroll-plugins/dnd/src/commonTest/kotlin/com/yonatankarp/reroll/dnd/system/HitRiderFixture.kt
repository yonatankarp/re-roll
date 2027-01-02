package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

// A goliath fighter (the fighter pregen, its longsword dealing 1d8 + 3 twice over with Savage Attacker, the higher kept)
// on 5,5 hitting a foe on 5,4, with Giant Ancestry's uses: two of the giant-ancestry pool between Long Rests. Fire's
// Burn deals 1d10 Fire, Frost's Chill 1d6 Cold and 10 feet less Speed until the goliath's next turn starts, and Hill's
// Tumble knocks a Large or smaller foe Prone, each at a foe within 120 feet, as the SRD's goliath prints them.

val GIANT_ANCESTRY: Pool = Pool.of("giant-ancestry")

/** The made-up feature [name], as the fixture's features are named. */
fun featureId(name: String) = Feature.Id(requireNotNull(ContentId.parse("test:feature/$name")))

const val FIRE = "fires-burn"
const val FROST = "frosts-chill"
const val HILL = "hills-tumble"

/** A made-up feature used on a hit for a use of its own pool, dealing 1d4 Acid. */
const val ACID = "acid-touch"

val FIRES_BURN = featureId(FIRE)
val FROSTS_CHILL = featureId(FROST)
val HILLS_TUMBLE = featureId(HILL)
val ACID_TOUCH = featureId(ACID)

private val ACIDS = Pool.of("acids")

private fun ancestry(id: Feature.Id, rider: Passive.HitRider) = Feature(
    id, id.toString(), listOf(rider),
    Feature.Uses(rider.spends, Formula(2, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)), emptyList(),
)

private val RIDERS = mapOf(
    FIRES_BURN to Passive.HitRider(GIANT_ANCESTRY, listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D10), DamageType.Fire)), null, 120),
    FROSTS_CHILL to Passive.HitRider(
        GIANT_ANCESTRY,
        listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D6), DamageType.Cold), Passive.HitRider.Does.Slowed),
        null, 120,
    ),
    HILLS_TUMBLE to Passive.HitRider(GIANT_ANCESTRY, listOf(Passive.HitRider.Does.Prone), Size.Large, 120),
    ACID_TOUCH to Passive.HitRider(ACIDS, listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D4), DamageType.Acid)), null, 120),
)

/** The fighter pregen as a goliath with the [ancestries] as its traits. */
private fun aGoliathBuild(ancestries: List<Feature.Id>) =
    fighterPregen(1, Species(srdSpecies("test-goliath"), 35, ancestries.map { ancestry(it, RIDERS.getValue(it)) })).built()

private fun spentOf(uses: Int) = Actor.Spent(mapOf(Actor.Resource.of(GIANT_ANCESTRY.name) to uses).filterValues { it > 0 })

/** The player as a goliath fighter with the [ancestries] as its traits, having spent [spent] of the giant-ancestry pool. */
fun aGoliath(vararg ancestries: String, spent: Int = 0): Actor =
    thePlayerPlaying(aGoliathBuild(ancestries.map(::featureId))).copy(spent = spentOf(spent))

/** A companion goliath fighter with the [ancestries] as its traits. */
fun aGoliathCompanion(vararg ancestries: String): Actor = aCompanion(build = aGoliathBuild(ancestries.map(::featureId)))

private val A_STEEL_SKIN = requireNotNull(ContentId.parse("test:monster/steel-skin"))

// A goblin warrior's numbers and its slam, of a monster immune to Slashing damage.
private val STEEL_SKIN = Monster(
    15, 30, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(action("Slam", 4, 5, printed("1d6", 2, DamageType.Bludgeoning))), null,
    initiative = 2, speed = 30, damageResponse = DamageResponse(emptyList(), emptySet(), emptySet(), setOf(DamageType.Slashing), emptySet()),
    advantageDamage = null, bonusTactics = emptySet(), creatureType = CreatureType.Monstrosity, size = Size.Medium,
)

private val A_FOOTLESS = requireNotNull(ContentId.parse("test:monster/footless"))

// The steel-skinned monster's numbers, of one that cannot be knocked Prone and takes slashing as anyone does.
private val FOOTLESS = Monster(
    15, 30, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(action("Slam", 4, 5, printed("1d6", 2, DamageType.Bludgeoning))), null,
    initiative = 2, speed = 30, damageResponse = DamageResponse(emptyList(), emptySet(), emptySet(), emptySet(), emptySet()),
    advantageDamage = null, bonusTactics = emptySet(), creatureType = CreatureType.Monstrosity, size = Size.Medium,
    conditionImmunities = setOf(Condition.Prone),
)

/**
 * The rules of a run with the SRD's fighter, gear and monsters, made-up monsters of every size, one immune to slashing
 * and one immune to being Prone.
 */
val RIDER_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + OF_SIZE.map { (size, id) -> Monster.Id(id) to requireNotNull(MOVE_THROUGH_RULEBOOK.monster(Monster.Id(id))) } +
                (Monster.Id(A_STEEL_SKIN) to STEEL_SKIN) + (Monster.Id(A_FOOTLESS) to FOOTLESS),
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** [RIDER_RULEBOOK]'s rules. */
val RIDER_RULES = DndSystem(RIDER_RULEBOOK)

/** A foe immune to Slashing damage, with 30 Hit Points. */
fun aSteelSkinnedFoe(): Actor = fighter(GOBLIN, Actor.Side.Enemy, hp = 30, statBlock = A_STEEL_SKIN)

/** A foe immune to being Prone, with 30 Hit Points. */
fun aFootlessFoe(): Actor = fighter(GOBLIN, Actor.Side.Enemy, hp = 30, statBlock = A_FOOTLESS)

/** A foe of [size] made up with 30 Hit Points. */
fun aFoeOfSize(size: Size): Actor = fighter(GOBLIN, Actor.Side.Enemy, hp = 30, statBlock = OF_SIZE.getValue(size))

/** [goliath] on 5,5 and [foe] on [at]. */
fun theGoliathBeside(goliath: Actor, foe: Actor = aGoblin(hp = 30), at: Square = Square(5, 4)): DndState =
    anArena(goliath to Square(5, 5), foe to at)

/** [attacker]'s longsword hit on the goblin, a [critical] one, with the features [riding] it and [settled] or not. */
fun aLongswordHit(
    riding: List<Feature.Id> = emptyList(),
    settled: Boolean = false,
    critical: Boolean = false,
    attacker: ActorId = ActorId.PLAYER,
) = DndFrame.ApplyHit(attacker, LONGSWORD, GOBLIN, critical, Edge.None, riding = riding, settled = settled)

/** The player's shortbow hit on the goblin, which reaches it up to 320 feet off. */
fun aShortbowHit() = DndFrame.ApplyHit(ActorId.PLAYER, SHORTBOW, GOBLIN, false, Edge.None)

/** [hit] dealt in [fight] on the dice showing [faces], all of them drawn. */
fun DndState.dealing(hit: DndFrame.ApplyHit, vararg faces: Int): Stepped {
    val dice = ScriptedDice(faces.toList())
    return RIDER_RULES.runFrame(hit, this, dice).also { check(dice.left.isEmpty()) { "Dice left undrawn: ${dice.left}" } }
}

/** What [this] step did of its own, and no more. */
val Stepped.own: List<DndEvent> get() = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

/** A giant-ancestry use spent by [user]. */
fun anAncestryUseSpentBy(user: ActorId = ActorId.PLAYER) = DndEvent.ResourceSpent(user, Actor.Resource.of(GIANT_ANCESTRY.name), 1)
