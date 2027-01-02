package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting

// A run of the D&D rules driven as the engine will drive it: the run made, the choice of character answered, its frame
// run and every event the rules gave folded in, in order. Nothing here rolls unless a test hands it dice.

/** The monsters the shipped encounters field, under their content ids, as the rulebook knows them. */
val SRD_MONSTERS = mapOf(
    Monster.Id(requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))) to SrdMonsters.goblinWarrior,
    Monster.Id(requireNotNull(ContentId.parse("goblin-ambush:monster/chief"))) to SrdMonsters.goblinChief,
    Monster.Id(requireNotNull(ContentId.parse("srd52:monster/ape"))) to SrdMonsters.ape,
)

/** The weapons the pregens start with, under their SRD item ids, as the rulebook knows them. */
val SRD_WEAPONS = mapOf(
    srdItem("longsword") to SrdEquipment.longsword,
    srdItem("shortbow") to SrdEquipment.shortbow,
    srdItem("shortsword") to SrdEquipment.shortsword,
    srdItem("mace") to SrdEquipment.mace,
    srdItem("dagger") to SrdEquipment.dagger,
)

/** The shield the fighter and the cleric start with, under its SRD item id. */
val SRD_SHIELDS = mapOf(srdItem("shield") to SrdEquipment.shield)

/** The armour the pregens start in, under its SRD item ids, as the rulebook knows it. */
val SRD_ARMOUR = mapOf(
    srdItem("chain-mail") to SrdEquipment.chainMail,
    srdItem("leather-armor") to SrdEquipment.leatherArmor,
    srdItem("scale-mail") to SrdEquipment.scaleMail,
)

fun rulebookOf(vararg pregens: Pregen): Rulebook =
    when (val result = Rulebook.of(pregens.toList(), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS, SrdItems.catalogue)) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The SRD's pregens in the order its content lists them. */
val SRD_RULEBOOK = rulebookOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD)

val THE_RULES = DndSystem(SRD_RULEBOOK)

val THE_PLAYER = RunSetup.Member(ActorId.PLAYER, "Pat", RunSetup.Member.Role.Player)

val SUCCESS = Outcomes.Key("success")
val FAILURE = Outcomes.Key("failure")

val DIFFICULTY = SystemSetting.Id("difficulty")

/** Dice that fail the test if anything rolls them. */
fun noDice(): Dice = ScriptedDice(emptyList())

fun seeded(seed: String) = SeededDice(RngState.fromSeed(seed))

/** What starting a run is given: the player alone, and no settings chosen, unless the test says otherwise. */
fun setup(settings: Map<SystemSetting.Id, Option.Id> = emptyMap(), party: List<RunSetup.Member> = listOf(THE_PLAYER)) =
    RunSetup(settings, party, noDice())

/** A run just made: the player with no character yet. */
fun aNewRun(rules: DndSystem = THE_RULES): DndState = rules.createRun(setup())

/** How the choice of character names [pregen]. */
fun optionFor(pregen: Pregen) = Option.Id(pregen.id.toString())

/** A new run once the player has chosen [pregen], as the engine plays it: the choice answered and its frame run. */
fun aRunAs(pregen: Pregen, rules: DndSystem = THE_RULES): DndState {
    val start = aNewRun(rules)
    val frame = requireNotNull(rules.nextDecision(start)) { "No choice of character" }.answered(optionFor(pregen))
    return start.after(rules.runFrame(frame, start, noDice()).events)
}

/** The state after folding the rules' own events among [events], in order. */
fun DndState.after(events: List<Occurrence<DndEvent>>): DndState = events.fold(this) { state, occurrence ->
    when (occurrence) {
        is Occurrence.Own -> state.apply(occurrence.event)
        is Occurrence.Told -> state
    }
}

val DndState.player: Actor get() = actors.getValue(ActorId.PLAYER)

/** The same run with the player changed as [change] says. */
fun DndState.withPlayer(change: (Actor) -> Actor): DndState =
    DndState(
        actors.values.map { if (it.id == ActorId.PLAYER) change(it) else it }, gold, difficulty, combat,
        shopBought, sinceLongRest, surprise, revealed, xp,
    )

val PERCEPTION_TO_SPOT_THE_AMBUSH = DndCheck.OfSkill(Skill.Perception, Dc.of(12))
val ATHLETICS_TO_FORCE_THE_DOOR = DndCheck.OfSkill(Skill.Athletics, Dc.of(13))
val PERSUASION_TO_CHARM_THE_PEDDLER = DndCheck.OfSkill(Skill.Persuasion, Dc.of(10))

/** What a check came to, as a test compares it: its outcome, what happened, and every die rolled for it. */
data class Checked(val outcome: Outcomes.Key, val events: List<Occurrence<DndEvent>>, val rolls: List<Dice.Roll>)

/** The player's [check] in [state] on the seed named. */
fun checked(state: DndState, check: DndCheck, seed: String): Checked {
    val dice = seeded(seed)
    val result = THE_RULES.resolveCheck(check, state, dice)
    return Checked(result.outcome, result.events, dice.rolls)
}

/** The player's [check] in [state] on d20s showing [faces] in turn; the rolls are the faces it took. */
fun checkedOn(state: DndState, check: DndCheck, vararg faces: Int): Checked {
    val dice = ScriptedDice(faces.toList())
    val result = THE_RULES.resolveCheck(check, state, dice)
    return Checked(result.outcome, result.events, faces.take(faces.size - dice.left.size).map(::d20))
}

/** The player's roll for [check] as the log keeps it, with the d20 [setAside] beside it where two were rolled, and the face it [counted] as. */
fun rolled(check: DndCheck.Rolled, natural: Int, total: Int, setAside: Int? = null, counted: Int? = null): Occurrence<DndEvent> {
    val made = when (check) {
        is DndCheck.OfSkill -> DndEvent.RollReported.Against.Check.Made.WithSkill(check.skill)
        is DndCheck.OfAbility -> DndEvent.RollReported.Against.Check.Made.OfAbility(check.ability)
    }
    return rolled(made, natural, total, check.dc.value, setAside, counted)
}

/** The player's roll of a check [made] so, against [dc], as the log keeps it, the d20 [setAside] where two were rolled and the face it [counted] as. */
fun rolled(
    made: DndEvent.RollReported.Against.Check.Made,
    natural: Int,
    total: Int,
    dc: Int,
    setAside: Int? = null,
    counted: Int? = null,
): Occurrence<DndEvent> =
    Occurrence.Own(
        DndEvent.RollReported(
            ActorId.PLAYER, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), made), setAside?.let(::face), counted?.let(::face),
        ),
    )

/** A d20 drawn from seeded dice, by the face it showed. */
fun d20(face: Int) = Dice.Roll(20, face - 1)

/** The player as a run starts: in the party with no character, 1 Hit Point, a whole turn and nothing else. */
fun aPlayerWithNoCharacter(id: ActorId = ActorId.PLAYER, name: String = THE_PLAYER.name) = Actor(
    id = id,
    side = Actor.Side.Party,
    hp = 1,
    tempHp = 0,
    deathSaves = Actor.DeathSaves.None,
    effects = emptyList(),
    exhaustion = Actor.Exhaustion.of(0),
    budget = Actor.Budget(action = true, bonusAction = true, reaction = true),
    usedThisTurn = emptyList(),
    spent = Actor.Spent.Nothing,
    inventory = Actor.Inventory(emptyList(), emptyList()),
    build = null,
    heroicInspiration = false,
    monster = null,
    name = name,
)

/** A check with Athletics to escape a grapple, as the log keeps it. */
val ESCAPED_WITH_ATHLETICS = DndEvent.RollReported.Against.Check.Made.ToEscape(Skill.Athletics)
