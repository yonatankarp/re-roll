package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.kernel.content.ContentId

// Stat blocks made up with triggered Reactions, each Armor Class 12 and 30 Hit Points with a Claw (+4, 5 feet, 1d6 + 2
// Slashing) at monster:0 and its Reaction at monster:1:
// - the staring devil's Unnerving Gaze, as the SRD chain devil prints it: when a creature it sees, and that sees it,
//   starts its turn within 30 feet, a Wisdom save DC 15 at it (30 feet, written without `seen`, so the trigger alone
//   asks for sight), Frightened until the end of that turn on a failure, and immune to the gaze for 24 hours on a
//   success;
// - the spiteful imp's Spite, once a day: when a creature within 5 feet damages it, a Constitution save DC 12 at it (60
//   feet, farther than the trigger), 2d6 Fire, half on a success;
// - the shielding mage's Shield, three times a day: +5 to its Armor Class when an attack roll hits it, kept until the
//   start of its next turn;
// - the dodging boss's Redirect Attack, as the SRD goblin boss prints it, Small: when a creature it sees makes an attack
//   roll against it, it swaps places with a Small or Medium ally within 5 feet, who becomes the target;
// - beside it, a Small guard with a Redirect Attack too, and a Large brute, each with nothing but its Claw otherwise;
// - the riposting duelist's Riposte, as the SRD pirate captain prints it: +3 to its Armor Class against a melee attack
//   roll that hits it, and on the miss its Claw at the attacker;
// - the lunging hunter, whose Claw reaches 10 feet, with nothing else.
// Nothing here reads the other fixture files.

/** The id of the devil made up with Unnerving Gaze. */
val A_STARING_DEVIL: ContentId = requireNotNull(ContentId.parse("test:monster/staring-devil"))

/** The id of the imp made up with Spite. */
val A_SPITEFUL_IMP: ContentId = requireNotNull(ContentId.parse("test:monster/spiteful-imp"))

/** The id of the mage made up with Shield. */
val A_SHIELDING_MAGE: ContentId = requireNotNull(ContentId.parse("test:monster/shielding-mage"))

/** The id of the Small boss made up with Redirect Attack. */
val A_DODGING_BOSS: ContentId = requireNotNull(ContentId.parse("test:monster/dodging-boss"))

/** The id of a Small guard that redirects too. */
val A_SMALL_GUARD: ContentId = requireNotNull(ContentId.parse("test:monster/small-guard"))

/** The id of a Medium guard with no Reaction. */
val A_MEDIUM_GUARD: ContentId = requireNotNull(ContentId.parse("test:monster/medium-guard"))

/** The id of a Large brute with no Reaction. */
val A_LARGE_BRUTE: ContentId = requireNotNull(ContentId.parse("test:monster/large-brute"))

/** The id of the duelist made up with Riposte. */
val A_RIPOSTING_DUELIST: ContentId = requireNotNull(ContentId.parse("test:monster/riposting-duelist"))

/** The id of the hunter whose Claw reaches 10 feet. */
val A_LUNGING_HUNTER: ContentId = requireNotNull(ContentId.parse("test:monster/lunging-hunter"))

/** The pool Spite's use is counted in. */
val THE_SPITE_USE: Pool = Pool.of("day:spite")

/** The pool Shield's uses are counted in. */
val THE_SHIELDS_USES: Pool = Pool.of("day:protective-magic")

/** Where each prints its Reaction, after its Claw. */
const val REACTION_PLACE = 1

private fun aReactor(reaction: Monster.Printed, size: Size? = null, reach: Int = 5) = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(action("Claw", 4, reach, printed("1d6", 2, DamageType.Slashing)), reaction),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fiend,
    size = size,
)

private val UNNERVING_GAZE = Monster.SaveAction(
    "Unnerving Gaze", 30,
    Monster.Save(
        Ability.Wisdom, Dc.of(15), emptyList(), halved = false,
        listOf(Monster.Afflict(Condition.Frightened, Monster.Lasting.UntilTheTurnEnds)), Monster.Immunity(1440),
    ),
    reaction = Monster.SaveAction.Reaction.TurnStart(30),
)

private val SPITE = Monster.SaveAction(
    "Spite", 60,
    Monster.Save(Ability.Constitution, Dc.of(12), listOf(printed("2d6", null, DamageType.Fire)), halved = true, emptyList()),
    uses = Monster.Action.Uses.PerDay(THE_SPITE_USE, 1),
    reaction = Monster.SaveAction.Reaction.Damaged(5),
)

private val SHIELD = Monster.Parry("Shield", 5, melee = false, lasts = true, uses = Monster.Action.Uses.PerDay(THE_SHIELDS_USES, 3))

/** The stat blocks made up with triggered Reactions, by their ids. */
val TRIGGERED_REACTORS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_STARING_DEVIL) to aReactor(UNNERVING_GAZE),
    Monster.Id(A_SPITEFUL_IMP) to aReactor(SPITE),
    Monster.Id(A_SHIELDING_MAGE) to aReactor(SHIELD),
    Monster.Id(A_DODGING_BOSS) to aReactor(Monster.Redirect("Redirect Attack"), Size.Small),
    Monster.Id(A_SMALL_GUARD) to aReactor(Monster.Redirect("Redirect Attack"), Size.Small),
    Monster.Id(A_RIPOSTING_DUELIST) to aReactor(Monster.Parry("Riposte", 3, melee = true, strikesWith = 0)),
    Monster.Id(A_LUNGING_HUNTER) to aReactor(Monster.Told("Watch", attackWithTheAction = false), reach = 10),
    Monster.Id(A_LARGE_BRUTE) to aReactor(Monster.Told("Roar", attackWithTheAction = false), Size.Large),
    Monster.Id(A_MEDIUM_GUARD) to aReactor(Monster.Told("Watch", attackWithTheAction = false), Size.Medium),
)
