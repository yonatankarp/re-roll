package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Challenge
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Polymorph: a level 4 spell of 60 feet, held with Concentration for up to an hour, whose foe makes a Wisdom save
// against the caster's spell save DC (14 for the wizard at level 7: 8, +3 Intelligence, +3 proficiency; a goblin adds
// -1) or takes the form of a Beast its caster picks with a Challenge Rating no higher than its own, keeping its own
// creature type and Hit Points, with the Beast's Hit Points as Temporary Hit Points; once none are left the form ends,
// and any left vanish as it ends. The wizard knowing it on 5,5, a goblin of Challenge Rating 1/4 20 feet north on 5,1.

const val POLYMORPH_KEY = "spell:srd52:spell/polymorph"

/** Polymorph as the source of what it leaves. */
val POLYMORPHING: ActiveEffect.Source = ActiveEffect.Source.of(POLYMORPH_KEY)

/** Polymorph as srd52 writes it, into a Beast, keeping the creature type. */
val POLYMORPH = Spell(
    spellId("polymorph"), Spell.Level.of(4), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Polymorphs(setOf(CreatureType.Beast), setOf(Kept.Type))),
    seen = true,
    concentration = 60,
)

/**
 * A made-up stat block of [type] with [hp], an Armor Class of 11, a Bite of +3 for 1 Piercing, at [rating], played
 * [wholly] unless something of it is left out.
 */
private fun aStatBlock(hp: Int, rating: Double, type: CreatureType = CreatureType.Beast, wholly: Boolean = true) = Monster(
    11, hp, abilityScores(3, 13, 8, 2, 8, 3), 2, 1,
    listOf(action("Bite", 3, 5, printed(null, 1, DamageType.Piercing))),
    null,
    initiative = 1,
    speed = 20,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = type,
    challenge = Challenge(rating),
    wholly = wholly,
)

val FROG = Monster.Id(testMonster("frog"))
val TOAD = Monster.Id(testMonster("toad"))
val RAT = Monster.Id(testMonster("rat"))
val WOLF = Monster.Id(testMonster("wolf"))
val BEAR = Monster.Id(testMonster("bear"))
val PIXIE = Monster.Id(testMonster("pixie"))
val HALF_READ_BEETLE = Monster.Id(testMonster("half-read-beetle"))

/** A goblin warrior's stat block at Challenge Rating 1/4, a Humanoid. */
val RATED_GOBLIN = testMonster("rated-goblin")

/**
 * The Beasts a polymorph may pick from, with a goblin warrior that prints its Challenge Rating: a frog and a toad at
 * CR 0 with 1 Hit Point, a rat at CR 0 with 2, a wolf at CR 1/4 with 11, a bear at CR 1 with 34, a pixie, a Fey at CR 0,
 * and a beetle at CR 0 with 1 of which something is left out.
 */
private val FORMS = mapOf(
    FROG to aStatBlock(1, 0.0),
    TOAD to aStatBlock(1, 0.0),
    RAT to aStatBlock(2, 0.0),
    WOLF to aStatBlock(11, 0.25),
    BEAR to aStatBlock(34, 1.0),
    PIXIE to aStatBlock(1, 0.0, CreatureType.Fey),
    HALF_READ_BEETLE to aStatBlock(1, 0.0, wholly = false),
    Monster.Id(RATED_GOBLIN) to Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
        listOf(action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))),
        null,
        initiative = 2,
        speed = 30,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Humanoid,
        challenge = Challenge(0.25),
    ),
)

/** The rulebook of a run with the SRD's pregens and gear, the goblin warrior and the forms a polymorph may take. */
val POLYMORPH_RULEBOOK: Rulebook =
    when (val result = Rulebook.of(listOf(SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + FORMS, items = emptyMap())) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

val POLYMORPH_RULES = DndSystem(POLYMORPH_RULEBOOK)

/** The wizard pregen's build at level 7, knowing Polymorph from its seventh level. */
private val polymorphingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD, spells(POLYMORPH)),
    ),
).built()

/** The goblin of Challenge Rating 1/4, at [hp] and [tempHp], with [effects] on it, concentrating on [concentrating]. */
fun aRatedGoblin(hp: Int = 10, tempHp: Int = 0, effects: List<ActiveEffect> = emptyList(), concentrating: ActiveEffect.Source? = null): Actor =
    aGoblin(hp = hp, effects = effects, statBlock = RATED_GOBLIN).copy(tempHp = tempHp, concentratingOn = concentrating)

/** The wizard at level 7 knowing Polymorph, concentrating on [concentrating]. */
fun aPolymorphingWizard(concentrating: ActiveEffect.Source? = null): Actor =
    thePlayer(SRD_WIZARD).copy(build = polymorphingBuild, concentratingOn = concentrating)

/** The wizard on 5,5 facing [goblin] on 5,1, on the wizard's turn. */
fun theWizardFacingTheRatedGoblin(goblin: Actor = aRatedGoblin(), wizard: Actor = aPolymorphingWizard()): DndState =
    anArena(wizard to Square(5, 5), goblin to Square(5, 1))

/** The player casting Polymorph at the goblin. */
val POLYMORPH_AT_THE_GOBLIN: DndFrame = castingAt(POLYMORPH.id, GOBLIN)

/** The forms the wizard may give the goblin: the CR 0 Beasts by Hit Points then id, then the wolf at CR 1/4. */
val THE_GOBLINS_FORMS = listOf(FROG, TOAD, RAT, WOLF)

/** The wizard's choice of the goblin's form, as its save fails. */
val CHOOSING_THE_GOBLINS_FORM = ChooseForm(ActorId.PLAYER, POLYMORPHING, GOBLIN, THE_GOBLINS_FORMS)

/** The goblin given [form] by the wizard. */
fun theGoblinTurnedInto(form: Monster.Id): DndFrame = DndFrame.TakeForm(ActorId.PLAYER, POLYMORPHING, GOBLIN, form)

/** The wizard's Polymorph on the goblin as [form], running out with the wizard's turn 600 rounds on unless [runsOut] says otherwise. */
fun polymorphedInto(form: Monster.Id, runsOut: ActiveEffect.RunsOut? = ActiveEffect.RunsOut(ActorId.PLAYER, 601)) = ActiveEffect(
    POLYMORPHING, ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Form(form, setOf(Kept.Type), untilNoTempHp = true, tempHpVanish = true)),
    ActiveEffect.Lasts.WhileConcentrating, runsOut,
)

/** The goblin as a frog, with the frog's 1 Hit Point as Temporary Hit Points and [hp] of its own, the wizard concentrating on it. */
fun theFrogFight(hp: Int = 10, goblinConcentrating: ActiveEffect.Source? = null): DndState = theWizardFacingTheRatedGoblin(
    aRatedGoblin(hp, tempHp = 1, effects = listOf(polymorphedInto(FROG)), concentrating = goblinConcentrating),
    aPolymorphingWizard(POLYMORPHING),
)

/** The wizard's Fire Bolt at the goblin in its form. */
val FIRE_BOLT_AT_THE_FROG: DndFrame = DndFrame.AttackRoll(ActorId.PLAYER, CAST_FIRE_BOLT, GOBLIN)

/** The options the wizard's turn offers for the spell under [key]. */
fun DndState.polymorphOffered(key: String = POLYMORPH_KEY): List<Option> =
    checkNotNull(POLYMORPH_RULES.nextDecision(this)).options.filter { it.id.value.startsWith("$key|") }

/** [attack] run in this state on dice showing [faces], with the hit it lands, if any, and nothing after. */
fun DndState.struckBy(attack: DndFrame, vararg faces: Int): Played {
    val dice = ScriptedDice(faces.toList())
    val events = mutableListOf<Occurrence<DndEvent>>()
    var state = this
    val frames = ArrayDeque(listOf(attack))
    while (frames.isNotEmpty()) {
        val result = POLYMORPH_RULES.runFrame(frames.removeFirst(), state, dice)
        events += result.events
        state = result.events.filterIsInstance<Occurrence.Own<DndEvent>>().fold(state) { folded, it -> POLYMORPH_RULES.applyEvent(folded, it.event) }
        result.next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.filterIsInstance<DndFrame.ApplyHit>().asReversed().forEach(frames::addFirst)
    }
    return Played(events, state)
}
