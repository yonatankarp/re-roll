package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.damage.damageResponse
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence

// Attack rolls made in a fight set up by hand on open ground of 30 by 30 squares (or the ground a test draws), each
// creature on the square given, their turns in the order listed.

val GOBLIN_2 = ActorId("goblin-2")
val GOBLIN_3 = ActorId("goblin-3")
val ALLY_2 = ActorId("ally-2")
val ALLY_3 = ActorId("ally-3")

/** The goblin warrior's first printed action, its Scimitar: +4, reach 5 feet. */
val SCIMITAR = KnownAction.Id.Printed(0)

/** The Avatar of Death's printed action, its Reaping Scythe: +30, reach 5 feet. */
val REAPING_SCYTHE = KnownAction.Id.Printed(0)

/** The goblin warrior's second printed action, its Shortbow: +4, range 80 feet with no long range. */
val GOBLIN_SHORTBOW = KnownAction.Id.Printed(1)

val LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))
val SHORTSWORD = KnownAction.Id.Wielded(srdItem("shortsword"))
val MACE = KnownAction.Id.Wielded(srdItem("mace"))
val DAGGER = KnownAction.Id.Wielded(srdItem("dagger"))
val THROWN_DAGGER = KnownAction.Id.Thrown(srdItem("dagger"))
val SHORTBOW = KnownAction.Id.Wielded(srdItem("shortbow"))
val CAST_FIRE_BOLT = KnownAction.Id.Cast(FIRE_BOLT.id)
val UNARMED_STRIKE = KnownAction.Id.UnarmedStrike

val IRONCLAD_ID = requireNotNull(ContentId.parse("test:monster/ironclad"))

val AVATAR_OF_DEATH = requireNotNull(ContentId.parse("srd52:monster/avatar-of-death"))
val XORN = requireNotNull(ContentId.parse("srd52:monster/xorn"))
val GUARD_CAPTAIN = requireNotNull(ContentId.parse("srd52:monster/guard-captain"))
val APPARATUS = requireNotNull(ContentId.parse("srd52:monster/apparatus-of-the-crab"))
val GIANT_FLY = requireNotNull(ContentId.parse("srd52:monster/giant-fly"))
val SRD_ZOMBIE = requireNotNull(ContentId.parse("srd52:monster/zombie"))
val SRD_ONI = requireNotNull(ContentId.parse("srd52:monster/oni"))
val SRD_TROLL = requireNotNull(ContentId.parse("srd52:monster/troll"))

/** The Avatar of Death, whose Reaping Scythe adds 30 to hit. */
val AVATAR = ActorId("avatar")

/** A goblin warrior made up with an Armor Class of 30, which only a natural 20 or a Critical Hit can hit. */
val IRONCLAD = Monster(
    30, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)

/**
 * A goblin warrior made up with [response] for its defences, [hp] Hit Points, a Scimitar dealing [damage] whose hit
 * leaves a creature it drops to 0 Stable where it [stabilizes], its [creatureType] and the saving throws it is
 * proficient in ([saves]), under `test:monster/<name>`.
 */
private fun aGoblinWarriorWith(
    response: DamageResponse = DamageResponse.None,
    hp: Int = 10,
    damage: List<Damage> = listOf(printed("1d6", 2, DamageType.Slashing)),
    creatureType: CreatureType? = CreatureType.Fey,
    saves: Set<Ability> = emptySet(),
    stabilizes: Boolean = false,
    immuneToExhaustion: Boolean = false,
) = Monster(
    15, hp, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(Monster.Action("Scimitar", Attack(4, damage, Attack.Range(5, normal = null)), stabilizes = stabilizes)),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = response,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = emptySet(),
    creatureType = creatureType,
    saves = saves,
    immuneToExhaustion = immuneToExhaustion,
)

fun testMonster(name: String) = requireNotNull(ContentId.parse("test:monster/$name"))

private val SLASHING = setOf(DamageType.Slashing)

/** Goblin warriors made up with defences, other damage, no creature type or immunity to Exhaustion, under their test ids. */
val MADE_UP_GOBLINS = mapOf(
    "two-part" to aGoblinWarriorWith(
        damage = listOf(printed("1d6", 2, DamageType.Slashing), printed("1d4", null, DamageType.Poison)),
    ),
    "same-type" to aGoblinWarriorWith(
        damage = listOf(printed("1d6", 2, DamageType.Slashing), printed("1d4", null, DamageType.Slashing)),
    ),
    "weak" to aGoblinWarriorWith(
        damage = listOf(
            printed("1d4", -3, DamageType.Slashing), printed("1d4", -3, DamageType.Slashing),
            printed("1d6", null, DamageType.Poison),
        ),
    ),
    "slash-resistant" to aGoblinWarriorWith(damageResponse(resistances = SLASHING)),
    "slash-resistant-to-nonmagical" to aGoblinWarriorWith(damageResponse(nonmagicalResistances = SLASHING)),
    "slash-vulnerable" to aGoblinWarriorWith(damageResponse(vulnerabilities = SLASHING)),
    "slash-immune" to aGoblinWarriorWith(damageResponse(immunities = SLASHING)),
    "resist-and-vulnerable" to aGoblinWarriorWith(damageResponse(resistances = SLASHING, vulnerabilities = SLASHING)),
    "slash-absorbing" to aGoblinWarriorWith(damageResponse(absorbs = SLASHING), hp = 30),
    "necrotic-resistant" to aGoblinWarriorWith(damageResponse(resistances = setOf(DamageType.Necrotic)), hp = 60),
    "radiant-resistant" to aGoblinWarriorWith(damageResponse(resistances = setOf(DamageType.Radiant))),
    "radiant-immune" to aGoblinWarriorWith(damageResponse(immunities = setOf(DamageType.Radiant))),
    "acid-immune" to aGoblinWarriorWith(damageResponse(immunities = setOf(DamageType.Acid))),
    "untyped" to aGoblinWarriorWith(creatureType = null),
    "undead" to aGoblinWarriorWith(creatureType = CreatureType.Undead),
    "tireless" to aGoblinWarriorWith(immuneToExhaustion = true),
    "radiant-or-slashing" to aGoblinWarriorWith(
        damage = listOf(Damage(printed("1d6", 2, DamageType.Radiant).amount, DamageType.Radiant, listOf(DamageType.Radiant, DamageType.Slashing))),
    ),
    "radiant-or-slashing-and-poison" to aGoblinWarriorWith(
        damage = listOf(
            Damage(printed("1d6", 2, DamageType.Radiant).amount, DamageType.Radiant, listOf(DamageType.Radiant, DamageType.Slashing)),
            printed("1d4", null, DamageType.Poison),
        ),
    ),
    "poison-and-radiant-or-slashing" to aGoblinWarriorWith(
        damage = listOf(
            printed("1d4", null, DamageType.Poison),
            Damage(printed("1d6", 2, DamageType.Radiant).amount, DamageType.Radiant, listOf(DamageType.Radiant, DamageType.Slashing)),
        ),
    ),
    "radiant-immune-slash-resistant" to
        aGoblinWarriorWith(damageResponse(resistances = SLASHING, immunities = setOf(DamageType.Radiant))),
    "radiant-and-slash-resistant-slash-vulnerable" to
        aGoblinWarriorWith(damageResponse(resistances = SLASHING + DamageType.Radiant, vulnerabilities = SLASHING)),
    "orb-resistant-fire-vulnerable" to aGoblinWarriorWith(
        damageResponse(
            resistances = setOf(DamageType.Acid, DamageType.Cold, DamageType.Fire, DamageType.Lightning, DamageType.Poison, DamageType.Thunder),
            vulnerabilities = setOf(DamageType.Fire),
        ),
    ),
    "radiant-and-slash-resistant" to aGoblinWarriorWith(damageResponse(resistances = SLASHING + DamageType.Radiant)),
    "radiant-resistant-nonmagical-slash-resistant" to
        aGoblinWarriorWith(damageResponse(resistances = setOf(DamageType.Radiant), nonmagicalResistances = SLASHING)),
    "dexterity-saving" to aGoblinWarriorWith(saves = setOf(Ability.Dexterity)),
    "stabilizing" to aGoblinWarriorWith(stabilizes = true),
).mapKeys { (name, _) -> Monster.Id(testMonster(name)) }

/** The rulebook of a run with the SRD's pregens, monsters and gear, the ironclad, the Avatar of Death and goblins made up with defences. */
val ARENA_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + (Monster.Id(IRONCLAD_ID) to IRONCLAD) +
                (Monster.Id(AVATAR_OF_DEATH) to SrdMonsters.avatarOfDeath) + MADE_UP_GOBLINS + CONDITION_IMMUNE_GOBLINS + LIMITED_USE_GOBLINS + SWARMS + OCCASIONAL_BITERS + CROCODILES + WATCHERS + CHAINERS + SAVERS + BREATHERS + HOWLERS +
                (Monster.Id(XORN) to SrdMonsters.xorn) + (Monster.Id(GUARD_CAPTAIN) to SrdMonsters.guardCaptain) + (Monster.Id(SRD_ZOMBIE) to SrdMonsters.zombie) + (Monster.Id(SRD_ONI) to SrdMonsters.oni) + (Monster.Id(SRD_TROLL) to SrdMonsters.troll) +
                (Monster.Id(APPARATUS) to SrdMonsters.apparatusOfTheCrab) + (Monster.Id(GIANT_FLY) to SrdMonsters.giantFly) + SIZED_MONSTERS +
                (Monster.Id(SRD_ROC) to SrdMonsters.roc) + SPELL_ATTACKERS + RAY_CASTERS + LEGENDARY_GOBLINS + MAGIC_RESISTANT_GOBLINS + MENDERS + PARRYING_GOBLINS +
                CUTTING_GOBLINS + VEILERS + HIT_EFFECTERS + CHANGERS + TRIGGERED_REACTORS,
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The rules of a run under [ARENA_RULEBOOK]. */
val ARENA_RULES = DndSystem(ARENA_RULEBOOK)

/** The player as [pregen], in its gear, with [effects] on it, at [hp] unless the test says otherwise. */
fun thePlayer(
    pregen: Pregen,
    effects: List<ActiveEffect> = emptyList(),
    hp: Int? = null,
    exhaustion: Int = 0,
    failures: Int = 0,
): Actor {
    val chosen = aRunAs(pregen, DndSystem(rulebookOf(pregen))).player
    return chosen.copy(
        hp = hp ?: chosen.hp,
        effects = effects,
        exhaustion = Actor.Exhaustion.of(exhaustion),
        deathSaves = Actor.DeathSaves(0, failures),
    )
}

/** A goblin warrior (or [statBlock]) with [effects] on it. */
fun aGoblin(
    id: ActorId = GOBLIN,
    effects: List<ActiveEffect> = emptyList(),
    hp: Int = 10,
    exhaustion: Int = 0,
    statBlock: ContentId = GOBLIN_WARRIOR,
) = fighter(id, Actor.Side.Enemy, hp = hp, effects = effects, exhaustion = exhaustion, statBlock = statBlock)

/** An ally in the party: the fighter's build with nothing to hand, so Armor Class 11 and only its Unarmed Strike. */
fun anAlly(id: ActorId = ALLY, hp: Int = 12, failures: Int = 0) = fighter(id, hp = hp, failures = failures)

/** [condition] on a creature, given [by] a creature. */
fun given(condition: Condition, by: ActorId) =
    ActiveEffect(
        ActiveEffect.Source.of("test:effect"),
        by,
        ActiveEffect.What.Has(condition),
        ActiveEffect.Lasts.UntilEnded,
    )

/** The party's gold in an arena: enough for any costly component the fixtures' spells name. */
val ARENA_PURSE: Coins = Coins.of(100_000)

/**
 * A fight between the creatures [standing], each on its square, the first one's turn unless [index] says whose, on
 * [terrain] (open ground of 30 by 30 unless the test draws some), with no way out unless [options] give one, under the
 * [plan] its encounter set out, the party holding [ARENA_PURSE].
 */
fun anArena(
    vararg standing: Pair<Actor, Square>,
    terrain: Terrain = openGround(30, 30),
    options: Encounter.Options = NO_WAY_OUT,
    index: Int = 0,
    plan: FightPlan = FightPlan.NONE,
    lair: ActorId? = null,
): DndState {
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, index, 1,
        placed(terrain.grid.width, terrain.grid.height, *standing.map { (it, at) -> it.id to at }.toTypedArray()),
        terrain, options, null, 0, emptyMap(), null,
        emptyList(), plan = plan, lair = lair,
    )
    return DndState(standing.map { it.first }, ARENA_PURSE, combat = combat)
}

/** The same fight with [actor] in it but not in the Initiative order, on [square]. */
fun DndState.withOutsider(actor: Actor, square: Square): DndState {
    val combat = checkNotNull(combat)
    val placement = placed(
        combat.placement.grid.width, combat.placement.grid.height,
        *(combat.placement.positions + (actor.id to square)).toList().toTypedArray(),
    )
    return DndState(
        actors.values + actor, gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, placement, combat.terrain, combat.options,
            combat.loot, combat.calmRounds, emptyMap(), combat.partyShare,
            combat.dropped,
        ),
    )
}

/** The same fight on [actor]'s turn. */
fun DndState.onTurnOf(actor: ActorId): DndState {
    val combat = checkNotNull(combat)
    return DndState(actors.values.toList(), gold, difficulty, combat.at(combat.order.indexOf(actor), combat.round))
}

/** The same fight with [actor] still in it and in the order, but with no square (the map had no room for it). */
fun DndState.withoutSquare(actor: ActorId): DndState {
    val combat = checkNotNull(combat)
    val placement = placed(
        combat.placement.grid.width, combat.placement.grid.height,
        *(combat.placement.positions - actor).toList().toTypedArray(),
    )
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, placement, combat.terrain, combat.options,
            combat.loot, combat.calmRounds, emptyMap(), combat.partyShare,
            combat.dropped,
        ),
    )
}

/** What an attack roll came to, as a test compares it: what happened, and the d20s it took. */
data class Attacked(val events: List<Occurrence<DndEvent>>, val rolls: List<Int>)

/** [attacker]'s attack roll with [action] at [target] in [state], on d20s showing [faces] in turn. */
fun attacked(state: DndState, attacker: ActorId, action: KnownAction.Id, target: ActorId, vararg faces: Int): Attacked {
    val dice = ScriptedDice(faces.toList())
    val result = ARENA_RULES.runFrame(DndFrame.AttackRoll(attacker, action, target), state, dice)
    return Attacked(result.events, faces.take(faces.size - dice.left.size))
}

/**
 * [attacker]'s attack roll with [action] at [target] as the log keeps it: the d20, the total, the Armor Class, and what
 * came of it, and the d20 [setAside] beside the one that counted where two were rolled.
 */
fun reported(
    attacker: ActorId,
    action: KnownAction.Id,
    natural: Int,
    total: Int,
    target: ActorId,
    armorClass: Int,
    outcome: AttackOutcome,
    setAside: Int? = null,
): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(
        attacker, face(natural), total, DndEvent.RollReported.Against.Attack(target, armorClass, outcome, action),
        setAside?.let(::face),
    ),
)

/** The mark [attacker]'s attack with the Light weapon of [action] leaves on its turn as the roll is made. */
fun lightAttack(attacker: ActorId, action: KnownAction.Id): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.OncePerTurnUsed(attacker, Actor.TurnMark.LightAttack(action)))

val A_HIT = AttackOutcome.Hit(critical = false)
val A_CRITICAL_HIT = AttackOutcome.Hit(critical = true)
val A_MISS = AttackOutcome.Miss

/** The turn's option to attack [target] with the action named [key], which looks as [looks] says. */
fun attackOption(key: String, target: ActorId, looks: String) =
    Option(Option.Id("$key|${target.value}"), "$key: ${target.value} ($looks)")

/** The fighter's shortbow at each roadside goblin, both unhurt, as a turn offers them. */
val SHOOTING_THE_ROADSIDE_GOBLINS = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2).map {
    attackOption("weapon:srd52:item/shortbow", it, "unhurt")
}
