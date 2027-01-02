package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.damage.damageResponse
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.Monster.Save.Rider.Hampers.Hindrance
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Stat blocks made up for what a failed save does besides its damage, each save against DC 13 at one creature within 60
// feet unless it fills an area. The breather: a Stone Breath (Constitution, Restrained for 1 minute, saved against again,
// then Petrified for 1 minute, as the SRD gorgon's), a Sleep Breath (Constitution, Incapacitated until the end of its
// next turn, which a shake ends, saved against again, then Unconscious for 1 minute, ended by damage, as the SRD brass
// dragons'), a Numbing Breath (the same, then Paralyzed until the end of its next turn, as the SRD silver dragons') and a
// Bash (Strength, 1d4 Bludgeoning, Prone if Medium or smaller, as the SRD gladiator's), and a Binding Breath (Constitution,
// Restrained for 1 minute, saved against again, then Petrified for 2 hours), and a Trip (the Bash with no damage).

/** The id of the stat block whose second failures leave something worse. */
val A_BREATHER_OF_STONE: ContentId = requireNotNull(ContentId.parse("test:monster/breather-of-stone"))

/**
 * The id of the stat block whose failures leave more than conditions: a Blast (Constitution, 1d8 Thunder, half on a
 * success, a Construct's with Disadvantage) and the same Blast in a 10-foot Sphere, an Acid Ball (Dexterity, 1d4 Acid,
 * half on a success, 2d4 more at the end of its turn), a Life Drain (Constitution, 1d8 Necrotic, half on a success, and as much off its
 * maximum), and the same Life Drain in a 10-foot Sphere.
 */
val A_RUINER: ContentId = requireNotNull(ContentId.parse("test:monster/ruiner"))

/**
 * The id of the stat block whose failures hamper: a Slowing Breath (Constitution, no Reactions, an action or a Bonus
 * Action but not both and half the speed until the end of the target's next turn, as the SRD copper dragons'), a Fetid
 * Cloud (Constitution, Poisoned until the end of its next turn, and no Reactions and one of the two while it is, as the SRD
 * dretch's) and, with its Bonus Action, a Moan (Wisdom, Frightened until the end of the monster's next turn, as the SRD
 * cloaker's).
 */
val A_HAMPERER: ContentId = requireNotNull(ContentId.parse("test:monster/hamperer"))

/** A creature immune to the Poisoned condition. */
val THE_UNPOISONED: ContentId = requireNotNull(ContentId.parse("test:monster/unpoisoned"))

/** The id of a Large Construct. */
val A_LARGE_CONSTRUCT: ContentId = requireNotNull(ContentId.parse("test:monster/large-construct"))

/** The id of a Plant. */
val A_SHRUB: ContentId = requireNotNull(ContentId.parse("test:monster/shrub"))

/** A creature immune to the Charmed condition. */
val THE_UNCHARMED: ContentId = requireNotNull(ContentId.parse("test:monster/uncharmed"))

/** A creature with Resistance to Necrotic damage. */
val THE_HARDY: ContentId = requireNotNull(ContentId.parse("test:monster/hardy"))

/** The stat blocks made up for what a failed save does, and those made up to fail one, by their ids. */
val FAILURE_MAKERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_BREATHER_OF_STONE) to aFailureMaker(
        aSaveAt("Stone Breath", Ability.Constitution, aWorsening(Condition.Restrained, Monster.Lasting.Minutes(1), turnedTo(Condition.Petrified, Monster.Lasting.Minutes(1)))),
        aSaveAt(
            "Sleep Breath", Ability.Constitution,
            aWorsening(
                Condition.Incapacitated, Monster.Lasting.UntilTheTargetsNextTurnEnds,
                turnedTo(Condition.Unconscious, Monster.Lasting.Minutes(1), endsOnDamage = true), shaken = true,
            ),
        ),
        aSaveAt(
            "Numbing Breath", Ability.Constitution,
            aWorsening(
                Condition.Incapacitated, Monster.Lasting.UntilTheTargetsNextTurnEnds,
                turnedTo(Condition.Paralyzed, Monster.Lasting.UntilTheTargetsNextTurnEnds),
            ),
        ),
        aSaveAt(
            "Bash", Ability.Strength, Monster.Afflict(Condition.Prone, Monster.Lasting.Minutes(1), largest = Size.Medium),
            damage = listOf(printed("1d4", null, DamageType.Bludgeoning)),
        ),
        aSaveAt("Binding Breath", Ability.Constitution, aWorsening(Condition.Restrained, Monster.Lasting.Minutes(1), turnedTo(Condition.Petrified, Monster.Lasting.Minutes(120)))),
        aSaveAt("Trip", Ability.Strength, Monster.Afflict(Condition.Prone, Monster.Lasting.Minutes(1), largest = Size.Medium)),
    ),
    Monster.Id(A_RUINER) to aFailureMaker(
        aBlast(area = null),
        aBlast(area = Monster.SaveAction.Area.Sphere(10)),
        aSaveAt(
            "Acid Ball", Ability.Dexterity, damage = listOf(printed("1d4", null, DamageType.Acid)),
            halved = true, riders = listOf(Monster.Save.Rider.DamageAtItsTurnEnd(DiceExpression.of("2d4"), DamageType.Acid)),
        ),
        aLifeDrain(area = null),
        aLifeDrain(area = Monster.SaveAction.Area.Sphere(10)),
    ),
    Monster.Id(A_HAMPERER) to aFailureMaker(
        aSaveAt("Slowing Breath", Ability.Constitution, riders = listOf(Monster.Save.Rider.Hampers(Hindrance.entries.toSet()))),
        aSaveAt(
            "Fetid Cloud", Ability.Constitution, Monster.Afflict(Condition.Poisoned, Monster.Lasting.UntilTheTargetsNextTurnEnds),
            riders = listOf(Monster.Save.Rider.Hampers(setOf(Hindrance.NoReactions, Hindrance.OneActionOrBonusAction), endsWith = Condition.Poisoned)),
        ),
        aSaveAt("Moan", Ability.Wisdom, Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilItsNextTurnEnds), bonusAction = true),
    ),
    Monster.Id(THE_UNPOISONED) to aFailureMaker(immuneTo = setOf(Condition.Poisoned)),
    Monster.Id(A_LARGE_CONSTRUCT) to aFailureMaker(type = CreatureType.Construct, size = Size.Large),
    Monster.Id(A_SHRUB) to aFailureMaker(type = CreatureType.Plant),
    Monster.Id(THE_UNCHARMED) to aFailureMaker(immuneTo = setOf(Condition.Charmed)),
    Monster.Id(THE_HARDY) to aFailureMaker(damageResponse = damageResponse(resistances = setOf(DamageType.Necrotic))),
)

private fun aWorsening(condition: Condition, lasts: Monster.Lasting, worse: Monster.Afflict.Worse, shaken: Boolean = false) =
    Monster.Afflict(condition, lasts, repeats = true, shaken = shaken, worse = worse)

private fun turnedTo(condition: Condition, lasts: Monster.Lasting, endsOnDamage: Boolean = false) = Monster.Afflict.Worse(condition, lasts, endsOnDamage)

private fun aBlast(area: Monster.SaveAction.Area?) = aSaveAt(
    "Blast", Ability.Constitution, damage = listOf(printed("1d8", null, DamageType.Thunder)), halved = true,
    edges = listOf(SaveEdge(setOf(CreatureType.Construct), SaveEdge.Roll.Disadvantage)), area = area,
)

private fun aLifeDrain(area: Monster.SaveAction.Area?) = aSaveAt(
    "Life Drain", Ability.Constitution, damage = listOf(printed("1d8", null, DamageType.Necrotic)), halved = true,
    riders = listOf(Monster.Save.Rider.LowersItsMaxHp), area = area,
)

private fun aSaveAt(
    name: String,
    ability: Ability,
    vararg afflicts: Monster.Afflict,
    damage: List<Damage> = emptyList(),
    halved: Boolean = false,
    riders: List<Monster.Save.Rider> = emptyList(),
    edges: List<SaveEdge> = emptyList(),
    area: Monster.SaveAction.Area? = null,
    bonusAction: Boolean = false,
) = Monster.SaveAction(
    name, 60, Monster.Save(ability, Dc.of(13), damage, halved, afflicts.toList(), riders = riders, edges = edges), area = area,
    bonusAction = bonusAction,
)

private fun aFailureMaker(
    vararg actions: Monster.Printed,
    type: CreatureType = CreatureType.Dragon,
    size: Size = Size.Medium,
    immuneTo: Set<Condition> = emptySet(),
    damageResponse: DamageResponse = DamageResponse.None,
) = Monster(
    12, 30, abilityScores(10, 10, 10, 10, 10, 10), 2, 1, actions.toList(), null, initiative = 1, speed = 30,
    damageResponse = damageResponse, advantageDamage = null, bonusTactics = emptySet(), creatureType = type, size = size,
    conditionImmunities = immuneTo,
)

/** The foe of these fights, whatever stat block it is of. */
val THE_RUIN: ActorId = ActorId("ruin")

/** The foe of these fights, of [statBlock], its 30 Hit Points whole. */
fun theRuin(statBlock: ContentId) = fighter(THE_RUIN, Actor.Side.Enemy, hp = 30, statBlock = statBlock)

/** A companion of the party of [statBlock], its 30 Hit Points whole, adding nothing to any save. */
fun aCompanionOf(statBlock: ContentId) = Actor(
    ALLY, Actor.Side.Party, 30, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false,
    monster = Monster.Id(statBlock),
)

/**
 * The foe of [statBlock] on 5,1, its turn, facing [companion] 20 feet off, the player out of everything's way at the far
 * corner of the field.
 */
fun theRuinFacing(statBlock: ContentId, companion: Actor): DndState =
    anArena(theRuin(statBlock) to Square(5, 1), companion to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(29, 29))

/** What the foe's action printed at [place] aimed at [target] leads to, rolling [faces]. */
fun DndState.ruinedBy(place: Int, target: ActorId, vararg faces: Int): List<DndEvent> =
    played(
        DndFrame.TakeAction(THE_RUIN, TurnChoice.Use(KnownAction.Id.Printed(place), target, TurnChoice.Use.Looks.HitPoints(actors.getValue(target).hp))),
        *faces,
    ).events.owned()

/** What ending the turn of whoever's turn it is leads to, rolling [faces]. */
fun DndState.endingTheTurn(vararg faces: Int): List<DndEvent> = played(DndFrame.EndTurn, *faces).events.owned()

/** The rules' own events of these. */
fun List<Occurrence<DndEvent>>.owned(): List<DndEvent> = mapNotNull {
    when (it) {
        is Occurrence.Own -> it.event
        is Occurrence.Told -> null
    }
}

/** The state these events leave. */
fun DndState.afterAll(events: List<DndEvent>): DndState = after(events.map { Occurrence.Own(it) })
