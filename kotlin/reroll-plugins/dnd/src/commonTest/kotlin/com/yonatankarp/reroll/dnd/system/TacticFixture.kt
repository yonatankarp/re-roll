package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence

// The options a turn offers besides attacking and moving, as the turn labels them, goblins made up to take other
// tactics, and fights set up by hand for them, on open ground of 30 by 30 as the attack rolls' are.

/** Move, with [feet] of this turn's movement left. */
fun moveOption(feet: Int) = Option(Option.Id("move"), "Move ($feet ft left)")

/** Dash with the action, for [feet] more movement this turn. */
fun dashOption(feet: Int = 30) = Option(Option.Id("tactic:dash"), "Dash ($feet ft more this turn)")

val DODGE_OPTION = Option(Option.Id("tactic:dodge"), "Dodge (attacks against you have Disadvantage)")

val DISENGAGE_OPTION = Option(Option.Id("tactic:disengage"), "Disengage (no Opportunity Attacks this turn)")

val BONUS_DISENGAGE_OPTION =
    Option(Option.Id("tactic:bonus-disengage"), "Disengage as a Bonus Action (no Opportunity Attacks this turn)")

/** Dash with the Bonus Action, for [feet] more movement this turn. */
fun bonusDashOption(feet: Int = 30) =
    Option(Option.Id("tactic:bonus-dash"), "Dash as a Bonus Action ($feet ft more this turn)")

val BONUS_DODGE_OPTION =
    Option(Option.Id("tactic:bonus-dodge"), "Dodge as a Bonus Action (attacks against you have Disadvantage)")

val HIDE_OPTION = Option(Option.Id("tactic:hide"), "Hide (Stealth, DC 15)")

val BONUS_HIDE_OPTION = Option(Option.Id("tactic:bonus-hide"), "Hide as a Bonus Action (Stealth, DC 15)")

/** Study [foe] with a check of [skill], Arcana for a goblin. */
fun studyOption(foe: ActorId, skill: String = "Arcana") = Option(Option.Id("tactic:study|${foe.value}"), "Study ${foe.value} ($skill)")

/** Distract [foe] for the next attack against it. */
fun helpAttackOption(foe: ActorId) = Option(Option.Id("tactic:help|${foe.value}"), "Help an ally attack ${foe.value}")

/** Help [ally] with its next check. */
fun helpCheckOption(ally: ActorId) = Option(Option.Id("tactic:help|${ally.value}"), "Help ${ally.value} with a check")

/** Make the dying [ally] Stable. */
fun stabiliseOption(ally: ActorId) =
    Option(Option.Id("tactic:help|${ally.value}"), "Stabilize ${ally.value} (Medicine, DC 10)")

/** Pick up the [item] lying at [place]. */
fun pickUpOption(place: Int, item: String) = Option(Option.Id("pickUp|$place"), "Pick up $item")

/** Stand up from Prone for [feet] of movement. */
fun standUpOption(feet: Int = 15) = Option(Option.Id("tactic:stand"), "Stand up ($feet ft of movement)")

/** Run from the fight, giving [attacks] Opportunity Attacks. */
fun fleeOption(attacks: Int = 0) = Option(
    Option.Id("flee"),
    when (attacks) {
        0 -> "Flee the fight"
        1 -> "Flee the fight (1 opportunity attack)"
        else -> "Flee the fight ($attacks opportunity attacks)"
    },
)

/** What the player may do with its whole turn besides attacking and moving: Dash its 30 feet, Dodge or Disengage. */
val THE_PLAYERS_TACTICS = listOf(dashOption(), DODGE_OPTION, DISENGAGE_OPTION)

/** What a goblin warrior may do with its whole turn besides attacking and moving: Nimble Escape's Disengage, Dash, Dodge. */
val A_GOBLINS_TACTICS = listOf(BONUS_DISENGAGE_OPTION, dashOption(), DODGE_OPTION)

/** What any creature the rules play other than a goblin may do with its whole turn: Dash or Dodge. */
val THE_PLAIN_TACTICS = listOf(dashOption(), DODGE_OPTION)

/**
 * A goblin warrior made up with [bonusTactics] for its Bonus Action, a walking [speed], its [actions], its [strength]
 * and [dexterity], under `test:monster/<name>`.
 */
private fun aGoblinWarriorWho(
    bonusTactics: Set<Tactic> = emptySet(),
    speed: Int = 30,
    actions: List<Monster.Action> = SCIMITAR_AND_SHORTBOW,
    strength: Int = 8,
    dexterity: Int = 15,
) = Monster(
    15, 10, abilityScores(strength, dexterity, 10, 10, 8, 8), 2, 1, actions, null,
    initiative = 2,
    speed = speed,
    damageResponse = DamageResponse.None,
    advantageDamage = DiceExpression.of("1d4"),
    bonusTactics = bonusTactics,
    creatureType = CreatureType.Fey,
)

private val SCIMITAR_AND_SHORTBOW = listOf(
    action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
    action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
)

/** A goblin warrior made up with a Spit reaching [spit] feet and a Bite, whose Multiattack makes two Bite attacks. */
private fun aBiter(spit: Int = 5) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 2,
    listOf(
        action("Spit", 4, spit, printed("1d6", 2, DamageType.Slashing)),
        action("Bite", 4, 5, printed("1d6", 2, DamageType.Slashing)),
    ),
    "Actions Multiattack. The biter makes two Bite attacks. ",
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)

/** Goblin warriors made up to take other tactics, move slower, or fight otherwise, under their test ids. */
val TACTIC_GOBLINS = mapOf(
    "swift" to aGoblinWarriorWho(bonusTactics = setOf(Tactic.Dodge, Tactic.Dash)),
    "slow" to aGoblinWarriorWho(bonusTactics = setOf(Tactic.Disengage), speed = 5),
    "archer" to aGoblinWarriorWho(actions = SCIMITAR_AND_SHORTBOW.drop(1)),
    "pike" to aGoblinWarriorWho(actions = listOf(action("Scimitar", 4, 10, printed("1d6", 2, DamageType.Slashing)))),
    "spear" to aGoblinWarriorWho(
        actions = SCIMITAR_AND_SHORTBOW.reversed() + action("Glaive", 4, 10, printed("1d6", 2, DamageType.Slashing)),
    ),
    "brute" to aGoblinWarriorWho(strength = 14, dexterity = 14),
    "glaive" to aGoblinWarriorWho(
        actions = SCIMITAR_AND_SHORTBOW.take(1) + action("Glaive", 4, 10, printed("1d6", 2, DamageType.Slashing)),
    ),
    "biter" to aBiter(),
    "spitter" to aBiter(spit = 30),
    "unarmed" to aGoblinWarriorWho(actions = emptyList()),
    "thrower" to aGoblinWarriorWho(actions = listOf(action("Javelin", 4, 30, printed("1d6", 2, DamageType.Piercing)))),
).mapKeys { (name, _) -> Monster.Id(testMonster(name)) }

/** The rules of a run with the SRD's pregens, monsters and gear and the goblins made up for tactics. */
val TACTIC_RULES = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + TACTIC_GOBLINS,
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

/** A goblin warrior its stat block lets Dodge and Dash with its Bonus Action, named in that order. */
fun aSwiftGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("swift"))

/** A goblin warrior that walks only 5 feet. */
fun aSlowGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("slow"))

/** A goblin warrior with only its shortbow. */
fun anArcherGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("archer"))

/** A goblin warrior whose scimitar reaches 10 feet. */
fun aPikeGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("pike"))

/** A goblin warrior as strong as it is quick: Strength and Dexterity both 14. */
fun aBruteGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("brute"))

/** A goblin warrior with its scimitar, reaching 5 feet, and after it a glaive reaching 10. */
fun aGlaiveGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("glaive"))

/** The glaive goblin's second printed action, its Glaive. */
val GLAIVE = KnownAction.Id.Printed(1)

/** A goblin warrior with its shortbow, its scimitar and a glaive reaching 10 feet, printed in that order. */
fun aSpearGoblin(id: ActorId = GOBLIN) = aGoblin(id, statBlock = testMonster("spear"))

/** The spear goblin's second printed action, its Scimitar. */
val SCIMITAR_AFTER_A_SHORTBOW = KnownAction.Id.Printed(1)

/** The spear goblin's third printed action, its Glaive. */
val GLAIVE_LAST = KnownAction.Id.Printed(2)

/** An effect that changes nothing a fight reads, [by] a creature: a deafness. */
fun aDeafness(by: ActorId = ActorId("deafener")) = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), by, ActiveEffect.What.Has(Condition.Deafened), ActiveEffect.Lasts.UntilEnded,
)

/** The mark [tactic] leaves on a creature, taken by [by] until its next turn. */
fun tookThe(tactic: Tactic, by: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("tactic:${tactic.name.lowercase()}"),
    by,
    ActiveEffect.What.Took(tactic),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

val ACTION_SPENT = Actor.Budget(action = false, bonusAction = true, reaction = true)
val BONUS_ACTION_SPENT = Actor.Budget(action = true, bonusAction = false, reaction = true)
val ACTION_AND_BONUS_ACTION_SPENT = Actor.Budget(action = false, bonusAction = false, reaction = true)
val REACTION_SPENT = Actor.Budget(action = true, bonusAction = true, reaction = false)

/** The same fight, which the story lets the party run from. */
fun DndState.thatThePartyMayFlee(standOffWins: Boolean = false, defeatContinues: Boolean = false): DndState {
    val combat = checkNotNull(combat)
    val options = Encounter.Options(canFlee = true, standOffWins = standOffWins, defeatContinues = defeatContinues)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain, options,
            combat.loot, combat.calmRounds, emptyMap(), combat.partyShare,
            combat.dropped, combat.picture,
        ),
    )
}

/** The same fight on the turn of the creature at [index] in the order. */
fun DndState.onTurn(index: Int): DndState {
    val combat = checkNotNull(combat)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, index, combat.round, combat.placement, combat.terrain, combat.options,
            combat.loot, combat.calmRounds, emptyMap(), combat.partyShare,
            combat.dropped,
        ),
    )
}

/** The options of the turn going on in this fight, as [TACTIC_RULES] offer them. */
fun DndState.offeredTurn(): List<Option> = requireNotNull(TACTIC_RULES.nextDecision(this)).options

/** What [actor] taking [choice] gives in this fight: what happened, and the frames to run next. */
fun DndState.taking(actor: ActorId, choice: TurnChoice) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(actor, choice), this, noDice()).let { it.events to it.next }

/** One frame run in a frame played out: the frame, and what happened. */
data class FrameRun(val frame: DndFrame, val events: List<Occurrence<DndEvent>>)

/**
 * [first] run in this fight on dice showing [faces] in turn, and every frame it gives after it, depth first, each one's
 * events folded in, as the engine runs them. Stops at the first decision asked, which ends the list as its id.
 */
fun DndState.playedOut(first: DndFrame, vararg faces: Int): Pair<List<FrameRun>, String?> {
    val dice = ScriptedDice(faces.toList())
    var now = this
    val ran = mutableListOf<FrameRun>()
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val frame = frames.removeFirst()
        val result = TACTIC_RULES.runFrame(frame, now, dice)
        ran += FrameRun(frame, result.events)
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> return ran to next.decision.id
            }
        }
    }
    return ran to null
}

/** What hiding left on [hider]: the Invisible condition and the mark of having hidden with a Stealth total of [stealth]. */
fun hiding(hider: ActorId, stealth: Int = 17) = listOf(
    ActiveEffect(
        ActiveEffect.Source.of("tactic:hide"), hider, ActiveEffect.What.Has(Condition.Invisible),
        ActiveEffect.Lasts.UntilEnded,
    ),
    ActiveEffect(
        ActiveEffect.Source.of("tactic:hide"), hider, ActiveEffect.What.Hidden(Dc.of(stealth)),
        ActiveEffect.Lasts.UntilEnded,
    ),
)

/** Help's effect, left by [helper]: Advantage on the next attack against the creature it is on. */
fun openedBy(helper: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("tactic:help"), helper, ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

/** Help's effect, left by [helper]: Advantage on the checks of the creature it is on. */
fun helpedWithChecksBy(helper: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("tactic:help"), helper, ActiveEffect.What.Changes(Modifier.AdvantageOnChecks),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

/** Grapple [foe], against [dc]. */
fun grappleOption(foe: ActorId, dc: Int = 13) = Option(Option.Id("tactic:grapple|${foe.value}"), "Grapple ${foe.value} (DC $dc)")

/** Shove [foe] prone, against [dc]. */
fun shoveProneOption(foe: ActorId, dc: Int = 13) =
    Option(Option.Id("tactic:shove|${foe.value}|prone"), "Shove ${foe.value} prone (DC $dc)")

/** Shove [foe] 5 feet away, against [dc]. */
fun shoveAwayOption(foe: ActorId, dc: Int = 13) =
    Option(Option.Id("tactic:shove|${foe.value}|push"), "Shove ${foe.value} 5 ft away (DC $dc)")

/** What the player may do to [foe] beside it with an Unarmed Strike, against [dc]: grapple it and shove it either way. */
fun grapplingAndShoving(foe: ActorId, dc: Int = 13, away: Boolean = true) =
    listOf(grappleOption(foe, dc), shoveProneOption(foe, dc)) + if (away) listOf(shoveAwayOption(foe, dc)) else emptyList()

/** Escape [grappler]'s grapple left by [source], against [dc]. */
fun escapeOption(grappler: ActorId, dc: Int, source: String = "test:effect") = Option(
    Option.Id("tactic:escape|${grappler.value}|$source"),
    "Escape ${grappler.value}'s grapple (Athletics or Acrobatics, DC $dc)",
)

/** A grapple made with an Unarmed Strike, by [by]. */
fun grappledBy(by: ActorId) = ActiveEffect(
    ActiveEffect.Source.of("tactic:grapple"), by, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded,
)
