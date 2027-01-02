package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.Leap
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Afflicts
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Modifies
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Outlines
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Picked
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Polymorphs
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/** How a spell does what it does once cast, as the rules play it, before whom it reaches is put with it. */
internal sealed interface SpellResolved {
    /**
     * A spell attack roll: [damage] on a hit, what a hit leaves, half on a miss when it [halvesOnAMiss], and the [leap]
     * a hit makes, if any.
     */
    class Attack(val damage: DiceDamage, val onHit: OnHit?, val halvesOnAMiss: Boolean, val leap: Leap? = null) : SpellResolved

    /**
     * A save of [ability] against the spell save DC, whose failure deals [damage] and leaves [rider], if anything, and
     * whose success takes half the damage when it is [halved], going worse for the creatures its [edges] name.
     */
    class SaveDamage(
        val ability: Ability,
        val damage: DiceDamage,
        val rider: Rider?,
        val halved: Boolean,
        val edges: List<SaveEdge> = emptyList(),
    ) : SpellResolved

    /**
     * A save of [ability] against the spell save DC, whose failure [afflicts], the ground its area roughens, if any, and
     * whether a creature its caster fights saves with [advantage].
     */
    class SaveAffliction(val ability: Ability, val afflicts: Afflicts, val roughZone: RoughZone?, val advantage: Boolean = false) : SpellResolved

    /** A save of [ability] against the spell save DC, whose failure [modifies] the creature's rolls. */
    class SaveModifier(val ability: Ability, val modifies: Modifies) : SpellResolved

    /** A save of [ability] against the spell save DC, whose failure [outlines] the creature. */
    class SaveOutline(val ability: Ability, val outlines: Outlines) : SpellResolved

    /** A save of [ability] against the spell save DC, whose failure leaves a command for the caster to pick. */
    class SaveCommand(val ability: Ability, val commanded: Commanded) : SpellResolved

    /** A save of [ability] against the spell save DC, whose failure leaves a condition for the caster to pick. */
    class SavePick(val ability: Ability, val picked: Picked) : SpellResolved

    /** A save of [ability] against the spell save DC, whose failure gives the creature a form its caster picks ([polymorphs]). */
    class SaveForm(val ability: Ability, val polymorphs: Polymorphs) : SpellResolved

    /** No roll: it [gives] each creature it strikes something. */
    class Automatic(val gives: Gift) : SpellResolved
}

private val HALF = mapOf("half" to true)

/**
 * A spell's resolution, by its `kind`: a spell attack, a save against the spell save DC, or effects landing without a
 * roll. What a hit or a failed save leaves besides beyond what the rules play of it ([ON_HIT], [SAVE_RIDER]), what a
 * successful save leaves, and a miss's effects are told and left off, and the spell plays without them; so are the
 * creatures that save otherwise to their cost ([EDGE]), while those spared an affliction's save succeed without a roll;
 * any other piece is told, and it does not play.
 */
internal val SPELL_RESOLUTION: Reads<SpellResolved> = kinded(
    mapOf(
        "attack" to { attack() },
        "save" to { save() },
        "automatic" to { automatic() },
    ),
    KnownKinds.resolutions,
)

private fun Keys.attack(): SpellResolved? {
    val spellAttack = required("attack", SPELL_ATTACK)
    val damage = required("damage", every(ATTACK_DAMAGE))
    val onHit = optional("onHit", Values.list(ON_HIT)).orEmpty()
    notPlayed("onMiss")
    val halves = optional("missDamage", Values.oneOf(HALF)) ?: false
    val leap = optional("leap", LEAP)
    val other = tells {
        notPlayed("onHitSave", "onHitOncePerTurn", "drain", "burst", "natural20", "breaksConcentration", "vs", "sworn")
    }
    if (damage != null && damage.size != 1) tellAt("damage", "damage")
    if (onHit.size > 1) tellAt("onHit", "onHit")
    val dealt = damage?.singleOrNull()
    val leaps = !has("leap") || leap != null
    return if (spellAttack != null && dealt != null && onHit.size <= 1 && !other && leaps) {
        SpellResolved.Attack(dealt, onHit.singleOrNull(), halves, leap)
    } else {
        null
    }
}

/**
 * A hit's leap to another creature within `feet` of the one hit, as often as the level of the slot (`max: slotLevel`); a
 * leap with no limit is told whole.
 */
private val LEAP: Reads<Leap> = Keys.map {
    val feet = required("feet", Values.whole(least = LEAP_LEAST))
    val bySlot = optional("max", Values.oneOf(mapOf("slotLevel" to Unit))) != null
    if (feet != null && !bySlot) tellWhole("leap")
    feet?.takeIf { bySlot }?.let(::Leap)
}

private const val LEAP_LEAST = 5

// A spell attack roll, made with the caster's spellcasting ability and Proficiency Bonus.
private val SPELL_ATTACK: Reads<Unit> = Keys.map {
    val spell = required("type", Values.oneOf(mapOf("spell" to Unit), setOf("weapon")))
    val other = tells {
        notPlayed("ability", "flatBonus", "proficient", "itemBonus", "normalRange")
        notPlayedWhenTrue("bypassCover", "unarmed", "finesse", "shadowAdvantage")
    }
    spell?.takeIf { !other }
}

private fun Keys.save(): SpellResolved? {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", Values.checked(FORMULA))
    val damage = if (has("damage")) required("damage", every(DICE_DAMAGE)) else emptyList()
    val halved = optional("onSuccessDamage", Values.oneOf(mapOf("none" to false, "half" to true), setOf("full")))
    val edges = optional("edges", Values.list(EDGE)).orEmpty()
    // With no damage, a failure that gives a form is what it does.
    val forms = damage?.isEmpty() == true && givesAForm(written("onFail"))
    // A willing creature may fail its save on purpose; a form plays only on foes, who never do.
    if (forms) optional("willing", Values.trueOrFalse)
    // A creature its caster is fighting saves with Advantage: it plays where the failure gives a condition alone, none
    // picked, as every foe a fight's spell strikes is fought.
    val fought = damage?.isEmpty() == true && givesAConditionAlone(written("onFail")) && !givesConditions(written("onFail"))
    val advantage = if (fought) optional("advantage", Values.trueOrFalse) == true else false
    val other = tells {
        // What a success does besides, when it does anything.
        notPlayed("onSuccess")
        // The rules play a save against the caster's spell save DC only.
        if (dc != null && !AmountShapes.formulaOfTermAlone(dc, "spellSaveDc")) notPlayed("dc")
        if (!fought) notPlayedWhenTrue("advantage")
        notPlayedWhenTrue("heard", *if (forms) emptyArray() else arrayOf("willing"))
        notPlayed("hpAtMost", "slayAtMost", "chosen", "damageWithin", "burst", "fissure")
    }
    // With no damage, the failure's conditions, those to pick from or commands are what it does; with damage, what a failure leaves besides
    // is its rider, when it is one the rules play.
    val dealsNothing = damage?.isEmpty() == true
    val picks = dealsNothing && givesConditions(written("onFail"))
    val commanded = if (dealsNothing && !picks && givesCommands(written("onFail"))) required("onFail", COMMANDS) else null
    val picked = if (picks) required("onFail", PICKED) else null
    val polymorphs = if (forms) required("onFail", POLYMORPHS) else null
    val riders = if (dealsNothing) emptyList() else optional("onFail", Values.list(SAVE_RIDER)).orEmpty()
    if (riders.size > 1) tellAt("onFail", "onFail")
    val failures = when {
        !dealsNothing -> null
        givesCommands(written("onFail")) -> null
        forms -> null
        else -> failures()
    }
    val afflicted = failures?.filterIsInstance<Afflicted>()
    val lowered = failures.orEmpty().filterIsInstance<Lowered>()
    // Ground roughened with no condition given is no affliction; dice off rolls play alone, each kind of roll once.
    val modifies = lowered.takeIf { it.isNotEmpty() && it.size == failures?.size }?.map { it.bonus }
        ?.takeIf { bonuses -> bonuses.distinctBy { it.to } == bonuses }?.let(::Modifies)
    val outlines = failures?.outline()?.let(::Outlines)
    val changesAlone = modifies != null || outlines != null
    if (afflicted != null && afflicted.isEmpty() && failures.isNotEmpty() && !changesAlone) tellAt("onFail", "onFail")
    if (failures.orEmpty().any { it is Lowered || it is Outlining } && afflicted?.isNotEmpty() == true) tellAt("onFail", "onFail")
    val spared = edges.mapNotNull { it.spares }
    // Creatures spared a save are played only where the failure afflicts; elsewhere they would take what it does.
    if (spared.isNotEmpty() && (afflicted == null || changesAlone)) tellAt("edges", "edges")
    val afflicts = afflicted?.takeIf { failures.none { failure -> failure is Lowered || failure is Outlining } }?.let { afflictionOf(it, spared) }
    val worse = edges.mapNotNull { it.worse }
    // One that only hampers the target is left off a save that deals no damage, which plays weaker without it.
    if (worse.isNotEmpty() && dealsNothing) tellAt("edges", "edges")
    val fair = edges.none { it.favoursTheTarget } && (spared.isEmpty() || (afflicted != null && !changesAlone))
    val zones = failures.orEmpty().filterIsInstance<RoughZone>()
    if (zones.size > 1) tellAt("onFail", "onFail")
    val readOnSuccess = halved != null || !has("onSuccessDamage")
    return when {
        ability == null || dc == null || damage == null || !readOnSuccess || other || !fair -> null
        damage.size == 1 -> SpellResolved.SaveDamage(ability, damage.single(), riders.singleOrNull(), halved == true, worse)
        damage.isEmpty() -> commanded?.let { SpellResolved.SaveCommand(ability, it) }
            ?: picked?.let { SpellResolved.SavePick(ability, it) }
            ?: polymorphs?.let { SpellResolved.SaveForm(ability, it) }
            ?: modifies?.let { SpellResolved.SaveModifier(ability, it) }
            ?: outlines?.let { SpellResolved.SaveOutline(ability, it) }
            ?: afflicts?.takeIf { zones.size <= 1 }?.let { SpellResolved.SaveAffliction(ability, it, zones.singleOrNull(), advantage) }
        else -> tellAt("damage", "damage")
    }
}

// Whether a failed save, as written, gives one condition and does nothing else.
private fun givesAConditionAlone(onFail: Yaml?): Boolean =
    ((onFail as? Yaml.Sequence)?.items?.singleOrNull() as? Yaml.Mapping)?.get("kind").let { (it as? Yaml.Text)?.text == "applyCondition" }

// The pieces of what a failed save does, when it deals no damage: the conditions it gives, the ground it roughens and
// the dice it takes off rolls.
private fun Keys.failures(): List<Failure>? {
    val onFail = if (has("onFail")) required("onFail", every(FAILURE)) else emptyList()
    if (onFail != null && onFail.isEmpty()) tellAt("onFail", "onFail")
    return onFail
}

private fun Keys.automatic(): SpellResolved? {
    val damage = if (has("damage")) required("damage", every(DEALT)) else emptyList()
    val parts = if (has("effects")) required("effects", every(PART)) else emptyList()
    val other = tells { notPlayed("burst") }
    val gift = when {
        damage == null || parts == null || other -> null
        damage.isEmpty() -> giftOf(parts) ?: tellAt("effects", "effects")
        damage.size == 1 && parts.isEmpty() -> Gift.Darts(damage.single())
        else -> tellAt("damage", "damage")
    }
    return gift?.let(SpellResolved::Automatic)
}

/**
 * How the save goes otherwise for creatures of some types or peoples, as `creatureTypes` names them, or those immune to
 * Exhaustion (`immuneTo: exhaustion`): those it [spares]
 * succeed without a roll; those of types named whose save goes [worse] make it with Disadvantage or fail it without a
 * roll ([SAVE_EDGE]). Any other edge is told, and it [favoursTheTarget] where leaving it off would play the spell
 * stronger than printed (a success, Advantage, or no save at all), which keeps the spell from playing; one that only
 * hampers the target (a failure, Disadvantage) is left off, and the spell plays weaker.
 */
private class Edge(val spares: Spared?, val favoursTheTarget: Boolean, val worse: SaveEdge? = null)

private val TOWARD_THE_TARGET = setOf("succeed", "advantage", "immune")

private val EDGE: Reads<Edge> = { value, at, found ->
    if (goesWorse(value)) SAVE_EDGE(value, at, found)?.let { Edge(null, favoursTheTarget = false, it) } else SPARING_EDGE(value, at, found)
}

private val SPARING_EDGE: Reads<Edge> = Keys.map {
    val words = optional("creatureTypes", Values.list(Values.words, atLeastOne = true))
    val succeeds = required("roll", Values.oneOf(mapOf("succeed" to Unit), setOf("fail", "advantage", "disadvantage", "immune")))
    // Immunity to Exhaustion plays; one to a condition is told by the read itself.
    val exhaustion = optional("immuneTo", Values.oneOf(mapOf("exhaustion" to true), Words.conditions.keys)) == true
    val other = tells {
        notPlayed("minSize", "maxScore")
        notPlayedWhenTrue("charmedByCaster")
        // Creatures named with an immunity besides: whether it means both or either is unwritten.
        if (words != null && exhaustion) notPlayed("immuneTo")
    } || (has("immuneTo") && !exhaustion)
    val spares = (words != null || exhaustion).takeIf { it && succeeds != null && !other }?.let {
        val written = words.orEmpty()
        Spared(written.mapNotNull(Words.creatureTypes::get).toSet(), written.filterNot(Words.creatureTypes::containsKey).toSet(), exhaustion)
    }
    if (succeeds != null && spares == null && !other) tellWhole("edges")
    Edge(spares, spares == null && writtenText("roll") in TOWARD_THE_TARGET)
}
