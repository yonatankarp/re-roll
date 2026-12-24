package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Drakes made up with Legendary Actions, three a round, each option making one Rend (+6, reach 5 feet, 1d8 + 3
// Slashing): one whose Tail Swipe, printed after an option told, makes it where it stands; one whose Pounce moves up to
// half its 30-foot Speed first; one whose Rake is taken only once between its turns; and one with both a Tail Swipe and
// a Pounce; and one whose Bolt makes its Spirit Bolt, a spell attack (+6, range 60 feet, 1d10 Force), its second
// action. Each has 30 Hit Points, Dexterity +1, and no other action. No value here is made from another fixture
// file's, so the rulebooks that hold them may be built in any order, and the view's tests share it.

/** The drake whose Tail Swipe, its second option after one told, makes a Rend where it stands. */
val SWIPING_DRAKE: ContentId = drakeId("swiping")

/** The drake whose Pounce moves up to half its Speed, then makes a Rend. */
val POUNCING_DRAKE: ContentId = drakeId("pouncing")

/** The drake whose Rake makes a Rend, only once between two of its own turns. */
val RAKING_DRAKE: ContentId = drakeId("raking")

/** The drake with a Tail Swipe, then a Pounce. */
val SWIPING_AND_POUNCING_DRAKE: ContentId = drakeId("swiping-and-pouncing")

/** The drake whose Bolt makes its Spirit Bolt, a spell attack, where it stands. */
val BOLTING_DRAKE: ContentId = drakeId("bolting")

/** The drakes' Rend, the only action of all but the bolting drake. */
val DRAKE_REND = KnownAction.Id.Printed(0)

/** The Tail Swipe's place among the swiping drake's options, after the one told. */
const val TAIL_SWIPE = 1

// A made-up stat block's id, `test:monster/<name>-drake`.
private fun drakeId(name: String): ContentId = requireNotNull(ContentId.parse("test:monster/$name-drake"))

private fun aDrakeWith(vararg options: Monster.Legendary.Option, also: List<Monster.Printed> = emptyList()) = Monster(
    15, 30, abilityScores(16, 12, 14, 6, 10, 8), 2, 1,
    listOf(action("Rend", 6, 5, printed("1d8", 3, DamageType.Slashing))) + also,
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
    legendary = Monster.Legendary(3, options.toList()),
)

private fun swipe() = Monster.Legendary.Option.Attack("Tail Swipe", makes = 0, oncePerRound = false, moves = false)

private fun spiritBolt() = action("Spirit Bolt", 6, 60, printed("1d10", null, DamageType.Force)).let {
    Monster.Action(it.name, it.attack, spell = true)
}

private fun pounce() = Monster.Legendary.Option.Attack("Pounce", makes = 0, oncePerRound = false, moves = true)

/** The drakes made up with Legendary Actions, under their test ids. */
val LEGENDARY_DRAKES: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(SWIPING_DRAKE) to aDrakeWith(Monster.Legendary.Option.Told, swipe()),
    Monster.Id(POUNCING_DRAKE) to aDrakeWith(pounce()),
    Monster.Id(RAKING_DRAKE) to aDrakeWith(Monster.Legendary.Option.Attack("Rake", makes = 0, oncePerRound = true, moves = false)),
    Monster.Id(SWIPING_AND_POUNCING_DRAKE) to aDrakeWith(swipe(), pounce()),
    Monster.Id(BOLTING_DRAKE) to aDrakeWith(
        Monster.Legendary.Option.Attack("Bolt", makes = 1, oncePerRound = false, moves = false),
        also = listOf(spiritBolt()),
    ),
)

/** The bolting drake's Spirit Bolt, its second action. */
val SPIRIT_BOLT = KnownAction.Id.Printed(1)

/** The id of the drake in a fight. */
val DRAKE = ActorId("drake")

/** The id of a second drake in a fight. */
val DRAKE_2 = ActorId("drake-2")

/** A drake of [statBlock] as [id] at [hp], with [effects] on it, having spent [spent]. */
fun aDrake(
    id: ActorId = DRAKE,
    statBlock: ContentId = SWIPING_DRAKE,
    hp: Int = 30,
    effects: List<ActiveEffect> = emptyList(),
    spent: Map<Actor.Resource, Int> = emptyMap(),
): Actor = Actor(
    id, Actor.Side.Enemy, hp, 0, Actor.DeathSaves(0, 0), effects, Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), if (spent.isEmpty()) Actor.Spent.Nothing else Actor.Spent(spent),
    Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false, monster = Monster.Id(statBlock),
)

/** What [actor] spends to take the Legendary Action at [place] among its options. */
fun legendarySpent(actor: ActorId = DRAKE, place: Int = TAIL_SWIPE): List<DndEvent> =
    listOf(DndEvent.ResourceSpent(actor, LEGENDARY, 1), DndEvent.ResourceSpent(actor, legendaryOption(place), 1))

/** The rulebook of a run with the SRD's fighter, gear and monsters, and the legendary drakes. */
val LEGENDARY_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + LEGENDARY_DRAKES, items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The rules of a run under [LEGENDARY_RULEBOOK]. */
val LEGENDARY_RULES: DndSystem = DndSystem(LEGENDARY_RULEBOOK)
