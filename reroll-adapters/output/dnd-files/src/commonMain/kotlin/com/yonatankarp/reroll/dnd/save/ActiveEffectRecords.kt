package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

// An effect on a creature as a save holds it: what gave it, who did, what it does, how long it lasts and what ends it;
// whether its caster extends it turn by turn, or damage gives its creature its save again, only when it does, as a save
// from before those were kept reads neither; a repeated save's worse condition only where it has one; and the check
// that breaks free of it only where there is one, how long it outlasts its fight only where it does, and the condition it
// ends with only where it ends with one, and the deeds of its creature's that end it only where any do, and that its
// caster's side's damage alone ends it only where it does. Dice a modifier
// adds are marked as subtracting only where they do, so a save from before Bane reads as it was.

internal val ActiveEffect.stored: Stored.Record
    get() = fieldsOf(
        "source" to source.toString().stored,
        "caster" to caster.value.stored,
        "what" to what.stored,
        "lasts" to lasts.name.stored,
        "runsOut" to runsOut?.let {
            fieldsOf("actor" to it.actor.value.stored, "round" to it.round.stored, "atItsTurnEnd" to it.atItsTurnEnd.takeIf { at -> at }?.stored)
        },
        "endsOnDamage" to endsOnDamage.stored,
        "shaken" to shaken.stored,
        "repeats" to repeats?.stored,
        "extendable" to extendable.takeIf { it }?.stored,
        "savesOnDamage" to savesOnDamage.takeIf { it }?.stored,
        "escape" to escape?.let { fieldsOf("skill" to it.skill.name.stored, "dc" to it.dc.value.stored) },
        "lingers" to lingers?.stored,
        "endsWith" to endsWith?.name?.stored,
        "endedBy" to names(endedBy).takeIf { endedBy.isNotEmpty() },
        "endsOnCasterSideDamage" to endsOnCasterSideDamage.takeIf { it }?.stored,
    )

internal fun Fields.activeEffect(): ActiveEffect = ActiveEffect(
    value("source", ::storedSource),
    value("caster", ::storedActorId),
    record("what") { it.oneOf(WHAT) },
    value("lasts") { named(ActiveEffect.Lasts.entries, it) },
    recordOrNull("runsOut") {
        ActiveEffect.RunsOut(it.value("actor", ::storedActorId), it.whole("round"), it.truthOrNull("atItsTurnEnd") ?: false)
    },
    truth("endsOnDamage"),
    truth("shaken"),
    recordOrNull("repeats") { it.repeatedSave() },
    truthOrNull("extendable") ?: false,
    truthOrNull("savesOnDamage") ?: false,
    recordOrNull("escape") { ActiveEffect.Escape(it.value("skill", ::skill), it.dc("dc")) },
    recordOrNull("lingers") { it.oneOf(LINGERS) },
    valueOrNull("endsWith", ::condition),
    listOrNull("endedBy", Fields.Item.value { named(Deed.entries, it) })?.toSet().orEmpty(),
    truthOrNull("endsOnCasterSideDamage") ?: false,
).also(::heldWhole)

/**
 * Refuses [effect] where no run could have left it: a breath held that never runs out, a form that lasts other than
 * until ended or while its caster concentrates, or a light or darkness from no spell of the content that holds no light
 * in hand (one with no spell level).
 */
private fun heldWhole(effect: ActiveEffect) {
    require(effect.what != ActiveEffect.What.HoldingBreath || effect.runsOut != null) { "A breath held runs out" }
    val formed = (effect.what as? ActiveEffect.What.Changes)?.modifier is Modifier.Form
    require(!formed || effect.lasts in FORM_LASTS) { "A form lasts until it is ended or while its caster concentrates" }
    val lit = (effect.what as? ActiveEffect.What.Changes)?.modifier as? Modifier.Lit ?: return
    val known = when (lit.level) {
        null -> effect.source == CARRIED_LIGHT
        else -> effect.source.origin is ActiveEffect.Source.Origin.Entry
    }
    require(known) { "A light comes from a spell or from a light held in hand" }
}

private val FORM_LASTS = setOf(ActiveEffect.Lasts.UntilEnded, ActiveEffect.Lasts.WhileConcentrating)

/** Where a light held in hand reads in effects. */
internal val CARRIED_LIGHT = ActiveEffect.Source.of("light")

private val ActiveEffect.Lingers.stored: Stored.Record
    get() = when (this) {
        is ActiveEffect.Lingers.Hours -> tagged("hours", "hours" to hours.stored)
        ActiveEffect.Lingers.UntilCured -> tagged("untilCured")
        ActiveEffect.Lingers.UntilALongRest -> tagged("untilALongRest")
        is ActiveEffect.Lingers.Lasting -> tagged("lasting", "hours" to hours.stored)
    }

private val LINGERS: Map<String, (Fields) -> ActiveEffect.Lingers> = mapOf(
    "hours" to { fields -> ActiveEffect.Lingers.Hours(fields.whole("hours")) },
    "untilCured" to { _ -> ActiveEffect.Lingers.UntilCured },
    "untilALongRest" to { _ -> ActiveEffect.Lingers.UntilALongRest },
    "lasting" to { fields -> ActiveEffect.Lingers.Lasting(fields.whole("hours")) },
)

private val ActiveEffect.What.stored: Stored.Record
    get() = when (this) {
        is ActiveEffect.What.Has -> tagged("has", "condition" to condition.name.stored)
        is ActiveEffect.What.Changes -> tagged("changes", "modifier" to modifier.stored)
        is ActiveEffect.What.Took -> tagged("took", "tactic" to tactic.name.stored)
        is ActiveEffect.What.Hidden -> tagged("hidden", "stealth" to stealth.value.stored)
        ActiveEffect.What.HoldingBreath -> tagged("holdingBreath")
        ActiveEffect.What.Suffocated -> tagged("suffocated")
    }

private val WHAT: Map<String, (Fields) -> ActiveEffect.What> = mapOf(
    "has" to { fields -> ActiveEffect.What.Has(fields.value("condition", ::condition)) },
    "changes" to { fields -> ActiveEffect.What.Changes(fields.record("modifier") { it.oneOf(MODIFIERS) }) },
    "took" to { fields -> ActiveEffect.What.Took(fields.value("tactic") { named(Tactic.entries, it) }) },
    "hidden" to { fields -> ActiveEffect.What.Hidden(fields.dc("stealth")) },
    "holdingBreath" to { _ -> ActiveEffect.What.HoldingBreath },
    "suffocated" to { _ -> ActiveEffect.What.Suffocated },
)

private val Modifier.stored: Stored.Record
    get() = when (this) {
        Modifier.NoHealing -> tagged("noHealing")
        Modifier.NoOpportunityAttacks -> tagged("noOpportunityAttacks")
        Modifier.OpenToTheNextAttack -> tagged("openToTheNextAttack")
        Modifier.AdvantageOnChecks -> tagged("advantageOnChecks")
        Modifier.AdvantageOnItsNextAttack -> tagged("advantageOnItsNextAttack")
        Modifier.DisadvantageOnItsNextAttack -> tagged("disadvantageOnItsNextAttack")
        Modifier.Vexed -> tagged("vexed")
        Modifier.Slowed -> tagged("slowed")
        Modifier.CannotMove -> tagged("cannotMove")
        Modifier.NoReactions -> tagged("noReactions")
        Modifier.OneActionOrBonusAction -> tagged("oneActionOrBonusAction")
        Modifier.HalfSpeed -> tagged("halfSpeed")
        Modifier.Outlined -> tagged("outlined")
        Modifier.Halted -> tagged("halted")
        is Modifier.RoughGround -> tagged("roughGround", "at" to at.stored, "side" to side.stored)
        is Modifier.Lit ->
            tagged("lit", "glow" to glow.stored, "at" to at?.stored, "level" to level?.stored, "fuelLeft" to fuelLeft?.stored)
        is Modifier.Adds ->
            tagged("adds", "to" to bonus.to.name.stored, "dice" to bonus.dice.stored, "subtracts" to bonus.subtracts.takeIf { it }?.stored)
        is Modifier.ArmorClassBase -> tagged("armorClassBase", "base" to base.stored)
        is Modifier.ArmorClassBonus -> tagged("armorClassBonus", "bonus" to bonus.stored)
        is Modifier.MaxHpBonus -> tagged("maxHpBonus", "bonus" to bonus.stored)
        is Modifier.DamageAtTurnEnd -> tagged("damageAtTurnEnd", "dice" to dice.stored, "type" to type.name.stored)
        is Modifier.Marked -> tagged("marked", "dice" to dice.stored, "type" to type.name.stored)
        is Modifier.Favored -> tagged("favored", "dice" to dice.stored, "type" to type.name.stored)
        is Modifier.DisadvantageOnChecksWith -> tagged("disadvantageOnChecksWith", "ability" to ability.name.stored)
        is Modifier.Resists -> tagged("resists", "type" to type.name.stored)
        is Modifier.DamageBonus -> tagged("damageBonus", "ability" to ability.name.stored, "bonus" to bonus.stored)
        is Modifier.AdvantageOnChecksWith -> tagged("advantageOnChecksWith", "ability" to ability.name.stored)
        is Modifier.AdvantageOnSavesWith -> tagged("advantageOnSavesWith", "ability" to ability.name.stored)
        Modifier.NoSpells -> tagged("noSpells")
        is Modifier.AdvantageOnSpellAttacksOf -> tagged("advantageOnSpellAttacksOf", "class" to characterClass.toString().stored)
        is Modifier.SpellSaveDcBonusFor ->
            tagged("spellSaveDcBonusFor", "class" to characterClass.toString().stored, "bonus" to bonus.stored)
        is Modifier.ImmuneAfterSave -> tagged("immuneAfterSave", "of" to of.stored)
        is Modifier.Form -> tagged(
            "form", "monster" to monster.toString().stored,
            "keeps" to keeps.takeIf { it.isNotEmpty() }?.let { kept -> texts(Kept.entries.filter { it in kept }.map { it.word }) },
            "untilIncapacitated" to untilIncapacitated.takeIf { it }?.stored,
            "untilNoTempHp" to untilNoTempHp.takeIf { it }?.stored,
            "tempHpVanish" to tempHpVanish.takeIf { it }?.stored,
        )
    }

private val MODIFIERS: Map<String, (Fields) -> Modifier> = mapOf(
    "noHealing" to { _ -> Modifier.NoHealing },
    "noOpportunityAttacks" to { _ -> Modifier.NoOpportunityAttacks },
    "openToTheNextAttack" to { _ -> Modifier.OpenToTheNextAttack },
    "advantageOnChecks" to { _ -> Modifier.AdvantageOnChecks },
    "advantageOnItsNextAttack" to { _ -> Modifier.AdvantageOnItsNextAttack },
    "disadvantageOnItsNextAttack" to { _ -> Modifier.DisadvantageOnItsNextAttack },
    "vexed" to { _ -> Modifier.Vexed },
    "slowed" to { _ -> Modifier.Slowed },
    "cannotMove" to { _ -> Modifier.CannotMove },
    "noReactions" to { _ -> Modifier.NoReactions },
    "oneActionOrBonusAction" to { _ -> Modifier.OneActionOrBonusAction },
    "halfSpeed" to { _ -> Modifier.HalfSpeed },
    "outlined" to { _ -> Modifier.Outlined },
    "halted" to { _ -> Modifier.Halted },
    "roughGround" to { fields -> Modifier.RoughGround(fields.record("at") { it.square() }, fields.whole("side")) },
    "lit" to { fields ->
        Modifier.Lit(
            fields.record("glow") { it.oneOf(GLOWS) },
            fields.recordOrNull("at") { it.square() },
            fields.wholeOrNull("level")?.let(Spell.Level::of),
            fields.wholeOrNull("fuelLeft"),
        )
    },
    "adds" to { fields ->
        Modifier.Adds(
            RollBonus(
                fields.value("to") { named(RollBonus.Roll.entries, it) },
                fields.value("dice", DiceExpression::parse),
                fields.truthOrNull("subtracts") ?: false,
            ),
        )
    },
    "armorClassBase" to { fields -> Modifier.ArmorClassBase(fields.whole("base")) },
    "armorClassBonus" to { fields -> Modifier.ArmorClassBonus(fields.whole("bonus")) },
    "maxHpBonus" to { fields -> Modifier.MaxHpBonus(fields.whole("bonus")) },
    "damageAtTurnEnd" to { fields ->
        Modifier.DamageAtTurnEnd(fields.value("dice", DiceExpression::parse), fields.value("type") { named(DamageType.entries, it) })
    },
    "marked" to { fields ->
        Modifier.Marked(fields.value("dice", DiceExpression::parse), fields.value("type") { named(DamageType.entries, it) })
    },
    "favored" to { fields ->
        Modifier.Favored(fields.value("dice", DiceExpression::parse), fields.value("type") { named(DamageType.entries, it) })
    },
    "disadvantageOnChecksWith" to { fields -> Modifier.DisadvantageOnChecksWith(fields.value("ability", ::ability)) },
    "resists" to { fields -> Modifier.Resists(fields.value("type") { named(DamageType.entries, it) }) },
    "damageBonus" to { fields -> Modifier.DamageBonus(fields.value("ability", ::ability), fields.whole("bonus")) },
    "advantageOnChecksWith" to { fields -> Modifier.AdvantageOnChecksWith(fields.value("ability", ::ability)) },
    "advantageOnSavesWith" to { fields -> Modifier.AdvantageOnSavesWith(fields.value("ability", ::ability)) },
    "noSpells" to { _ -> Modifier.NoSpells },
    "advantageOnSpellAttacksOf" to { fields -> Modifier.AdvantageOnSpellAttacksOf(fields.value("class", ::classId)) },
    "spellSaveDcBonusFor" to { fields -> Modifier.SpellSaveDcBonusFor(fields.value("class", ::classId), fields.whole("bonus")) },
    "immuneAfterSave" to { fields -> Modifier.ImmuneAfterSave(fields.record("of") { it.oneOf(IMMUNE_OF) }) },
    "form" to { fields -> fields.form() },
)

// A form as a save holds it: what it keeps of the creature's own, each word once and the list left out when it keeps
// nothing, and what ends it, each left out when it does not.
private fun Fields.form(): Modifier.Form {
    val keeps = listOrNull("keeps", Item.value(::kept))
    require(keeps == null || keeps.isNotEmpty()) { "A form that keeps nothing writes no keeps" }
    require(keeps == null || keeps.distinct() == keeps) { "A form keeps each thing once" }
    return Modifier.Form(
        value("monster", ::monsterId),
        keeps.orEmpty().toSet(),
        untilIncapacitated = truthOrNull("untilIncapacitated") ?: false,
        untilNoTempHp = truthOrNull("untilNoTempHp") ?: false,
        tempHpVanish = truthOrNull("tempHpVanish") ?: false,
    )
}

private val Kept.word: String get() = name.lowercase()

private fun kept(word: String): Kept? = Kept.entries.find { it.word == word }

// A spell's light as a save holds it: Bright and Dim Light by their feet, or Darkness by its radius.
private val Glow.stored: Stored.Record
    get() = when (this) {
        is Glow.Shining -> tagged("shining", "bright" to bright.stored, "dim" to dim.stored)
        is Glow.Darkness -> tagged("darkness", "radius" to radius.stored)
    }

private val GLOWS: Map<String, (Fields) -> Glow> = mapOf(
    "shining" to { fields -> Glow.Shining(fields.whole("bright"), fields.whole("dim")).withinTheLargestMap() },
    "darkness" to { fields -> Glow.Darkness(fields.whole("radius")).withinTheLargestMap() },
)

/** [this] glow, reaching no farther than across the largest battlemap; one reaching farther is refused. */
private fun <T : Glow> T.withinTheLargestMap(): T = also {
    require(reaches <= LARGEST_MAP_SIDE * FEET_A_SQUARE) { "A light or darkness reaches no farther than across the largest map, not $reaches feet" }
}

private const val FEET_A_SQUARE = 5

/** Dice are written as the rules write them, as 2d6. */
internal val DiceExpression.stored: Stored.Text get() = "${count}d${die.sides}".stored

internal fun condition(name: String): Condition? = named(Condition.entries, name)

/** The DC under [key]. */
internal fun Fields.dc(key: String): Dc = Dc.of(whole(key))

// A class named by its content id, which need not be in the run's content to be read.
private fun classId(text: String): CharacterClass.Id? = ContentId.parse(text)?.let(CharacterClass::Id)

// What a save a creature succeeded on spares it from: its giver's action at a place, any of a stat block's at a place,
// or a spell.
private val Modifier.ImmuneAfterSave.Of.stored: Stored.Record
    get() = when (this) {
        is Modifier.ImmuneAfterSave.Of.Giver -> tagged("giver", "place" to place.stored)
        is Modifier.ImmuneAfterSave.Of.Kin -> tagged("kin", "monster" to monster.toString().stored, "place" to place.stored)
        is Modifier.ImmuneAfterSave.Of.Spell -> tagged("spell", "spell" to spell.toString().stored)
    }

private val IMMUNE_OF: Map<String, (Fields) -> Modifier.ImmuneAfterSave.Of> = mapOf(
    "giver" to { fields -> Modifier.ImmuneAfterSave.Of.Giver(fields.whole("place")) },
    "kin" to { fields -> Modifier.ImmuneAfterSave.Of.Kin(fields.value("monster", ::monsterId), fields.whole("place")) },
    "spell" to { fields -> Modifier.ImmuneAfterSave.Of.Spell(fields.value("spell", ::spellId)) },
)

private fun monsterId(text: String): Monster.Id? = ContentId.parse(text)?.let(Monster::Id)
