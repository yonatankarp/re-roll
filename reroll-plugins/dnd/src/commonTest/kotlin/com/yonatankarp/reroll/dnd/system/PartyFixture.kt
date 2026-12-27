package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.damage.damageResponse
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence

// A party member the rules play, a companion, in fights set up by hand on open ground of 30 by 30: the companion on
// 5,5 taking its turn first, its foes, and the player standing far off on 20,20 unless the test says otherwise. Its
// answers come from the policy on dice that fail the test if drawn.

/**
 * A companion [id] playing [pregen]'s [build], in the pregen's gear unless [carrying] says otherwise, at [hp], with
 * [budget] of its turn left, the marks [usedThisTurn], [spent] of its features' uses, [effects] on it and [failures] of
 * its Death Saving Throws.
 */
fun aCompanion(
    id: ActorId = ALLY,
    pregen: Pregen = SRD_FIGHTER,
    build: CharacterBuild? = null,
    hp: Int? = null,
    carrying: List<ContentId>? = null,
    budget: Actor.Budget = Actor.Budget.Whole,
    usedThisTurn: List<Actor.TurnMark> = emptyList(),
    spent: Actor.Spent = Actor.Spent.Nothing,
    effects: List<ActiveEffect> = emptyList(),
    failures: Int = 0,
): Actor {
    val hero = thePlayer(pregen)
    return Actor(
        id, Actor.Side.Party, hp ?: hero.hp, 0, Actor.DeathSaves(0, failures), effects, Actor.Exhaustion.of(0), budget,
        usedThisTurn, spent,
        carrying?.let { Actor.Inventory(it, emptyList()) } ?: hero.inventory, build ?: hero.build,
        heroicInspiration = false, monster = null,
    )
}

/** A dying companion [id], at 0 Hit Points with [failures] failed Death Saving Throws. */
fun aDyingCompanion(id: ActorId, failures: Int = 0) = aCompanion(id, hp = 0, failures = failures)

/** The SRD items [names], as a creature carries them. */
fun items(vararg names: String): List<ContentId> = names.map(::srdItem)

/** The companion on 5,5 (or [at]) taking its turn among [others], with the player on [playerAt] at [playerHp]. */
fun theCompanionAmong(
    companion: Actor,
    vararg others: Pair<Actor, Square>,
    at: Square = Square(5, 5),
    playerAt: Square = Square(20, 20),
    playerHp: Int? = null,
    terrain: Terrain = openGround(30, 30),
): DndState =
    anArena(companion to at, *others, thePlayer(SRD_FIGHTER, hp = playerHp) to playerAt, terrain = terrain)

/** The same fight with [item] lying on [at], thrown by the companion. */
fun DndState.withLying(item: ContentId, at: Square): DndState =
    after(listOf(Occurrence.Own(DndEvent.WeaponThrown(ALLY, item, at))))

/** The same fight, one the party may run from. */
fun DndState.withAWayOut(): DndState {
    val combat = checkNotNull(combat)
    val fleeable = Combat(
        combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
        Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = false), combat.loot,
        combat.calmRounds, emptyMap(), combat.partyShare, combat.dropped,
    )
    return DndState(actors.values.toList(), combat = fleeable)
}

/** What the policy answers on the turn this fight is on, by the rules with the SRD's items and the party's goblins. */
fun DndState.partyAnswer(): Option.Id =
    PARTY_RULES.policy(requireNotNull(PARTY_RULES.nextDecision(this)), this, noDice())

/** Where the policy moves the creature whose turn it is, once it has chosen to move. */
fun DndState.partyMove(): Option.Id {
    val turn = requireNotNull(PARTY_RULES.nextDecision(this))
    val moving = PARTY_RULES.runFrame(turn.answered(MOVE_ANSWER), this, noDice())
    val asked = when (val next = moving.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Moving ran ${next.frame}")
    }
    return PARTY_RULES.policy(asked, after(moving.events), noDice())
}

/** The answer that attacks [target] with the weapon [name] carried. */
fun swinging(name: String, target: ActorId) = Option.Id("weapon:srd52:item/$name|${target.value}")

/** The answer that throws the weapon [name] at [target]. */
fun throwing(name: String, target: ActorId) = Option.Id("throw:srd52:item/$name|${target.value}")

/** The answer that makes an Unarmed Strike at [target]. */
fun strikingBareHanded(target: ActorId) = Option.Id("unarmed-strike|${target.value}")

/** The answer that drinks a Potion of Healing. */
val DRINKING_A_POTION = Option.Id("item:srd52:item/potion-of-healing|ally")

/** A goblin warrior with only its Scimitar, under `test:monster/swordsman`. */
val SWORDSMAN = testMonster("swordsman")

/** A goblin warrior with no attack at all, under `test:monster/harmless`. */
val HARMLESS = testMonster("harmless")

/** A goblin warrior immune to slashing, piercing and bludgeoning damage, under `test:monster/ghost`. */
val GHOST = testMonster("ghost")

/** A goblin warrior with Resistance to Radiant damage, under `test:monster/bright`. */
val BRIGHT = testMonster("bright")

/** A goblin warrior with Undead for its creature type, under `test:monster/undead-swordsman`. */
val UNDEAD_SWORDSMAN = testMonster("undead-swordsman")

/** A goblin warrior immune to Exhaustion, under `test:monster/tireless-swordsman`. */
val TIRELESS_SWORDSMAN = testMonster("tireless-swordsman")

/** A goblin warrior made up with [actions], [defences], its [creatureType] and whether it is [immuneToExhaustion]. */
private fun aGoblinWarriorWith(
    actions: List<Monster.Action>,
    defences: DamageResponse = DamageResponse.None,
    creatureType: CreatureType = CreatureType.Fey,
    immuneToExhaustion: Boolean = false,
) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1, actions, null,
    initiative = 2,
    speed = 30,
    damageResponse = defences,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = setOf(Tactic.Disengage, Tactic.Hide),
    creatureType = creatureType,
    immuneToExhaustion = immuneToExhaustion,
)

private val A_SCIMITAR = action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))

private val A_SHORTBOW = action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing))

/** The goblins made up for the party's fights. */
private val PARTY_GOBLINS = mapOf(
    SWORDSMAN to aGoblinWarriorWith(listOf(A_SCIMITAR)),
    UNDEAD_SWORDSMAN to aGoblinWarriorWith(listOf(A_SCIMITAR), creatureType = CreatureType.Undead),
    TIRELESS_SWORDSMAN to aGoblinWarriorWith(listOf(A_SCIMITAR), immuneToExhaustion = true),
    HARMLESS to aGoblinWarriorWith(emptyList()),
    BRIGHT to aGoblinWarriorWith(listOf(A_SCIMITAR, A_SHORTBOW), damageResponse(resistances = setOf(DamageType.Radiant))),
    GHOST to aGoblinWarriorWith(
        listOf(A_SCIMITAR, A_SHORTBOW),
        DamageResponse(
            emptyList(), emptySet(), emptySet(), setOf(DamageType.Slashing, DamageType.Piercing, DamageType.Bludgeoning),
            emptySet(),
        ),
    ),
).mapKeys { (id, _) -> Monster.Id(id) }

/** The rulebook with the SRD's pregens, gear, items and goblins, and the goblins made up for the party's fights. */
val PARTY_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + PARTY_GOBLINS + CONDITION_IMMUNE_GOBLINS,
            SrdItems.catalogue,
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The rules of [PARTY_RULEBOOK]. */
val PARTY_RULES = DndSystem(PARTY_RULEBOOK)

/** What the party's judge, on the side of the creature whose turn it is, weighs [choice] on that turn worth. */
fun DndState.worthOfTheTurns(choice: TurnChoice): Double? {
    val actor = actors.getValue(checkNotNull(combat).current)
    return Judge(this, actor, PARTY_RULEBOOK).worth(actor, choice)
}

/** A goblin warrior's id, numbered: `g1`, `g2` and so on. */
fun goblinNumbered(number: Int) = ActorId("g$number")

/** A goblin warrior fighting for the party, a creature and no character. */
fun aSummonedGoblin() = Actor(
    ActorId("summoned"), Actor.Side.Party, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
    Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
    build = null, heroicInspiration = false, monster = Monster.Id(GOBLIN_WARRIOR),
)
