package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.system.castsBetweenFights
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private val AUTOMATION = mapOf("full" to Unit, "partial" to Unit, "text" to Unit)

private val SCHOOLS = Words.spellSchools.associateWith { it }

private val LEVEL: Reads<Spell.Level> = { value, at, found ->
    Values.whole(least = 0, most = 9)(value, at, found)?.let(Spell.Level::of)
}

/**
 * A spell read from its file: its name, its level, the classes that learn it, its rules text, and the spell the rules cast in a fight,
 * made of its activation, its upcast, its cantrip growth and its Concentration, and whether it has the Ritual tag.
 * Its school, casting time, range and components are kept to be read. Moving its mark once it is cast ([MARK_MOVE]) is read
 * where it says it moves what the spell left. Its Ritual tag goes with the spell the rules cast, which may then be cast
 * between fights without a slot.
 * Its components play: a Somatic or a Material one takes a hand, a Material one is fetched from a Component Pouch or
 * a Spellcasting Focus unless it has a cost, and a Verbal one needs a voice, which nothing that lets its caster act
 * takes away, as Silence's area is told where its spell is read. Every other thing a spell may do is told (any other
 * action while it lasts, its use between fights for a scene's checks, a companion it gives, and more). A spell whose casting time is longer than a
 * fight leaves (`outOfCombat: castingTime`), or whose activation is kept for outside one, is cast only between fights,
 * and plays only where it does something then. A spell that does nothing the rules play in a fight is read with no spell, and what it does told.
 */
internal fun readSpell(item: Yaml): Decoded<SpellEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val level = required("level", LEVEL)
    val school = required("school", Values.oneOf(SCHOOLS))
    val classes = required("classes", Values.list(Values.contentId))
    val castingTime = required("castingTime", Values.words)
    val ritual = optional("ritual", Values.trueOrFalse) == true
    val range = required("range", Values.words)
    val components = required("components", Values.words)
    val named = components?.let(::componentsOf).orEmpty()
    val material = optional("material", MATERIAL)
    // A component with a cost plays only with what it is worth written beside it, so no spell is cast without paying for it;
    // so does one the spell consumes, which no Component Pouch or focus stands in for.
    val unpaid = material == null && components != null && (COSTLY.containsMatchIn(components) || CONSUMED.containsMatchIn(components))
    if (unpaid && !has("material")) tellAt("components", "material")
    val lasts = required("duration", LASTS)
    val text = required("text", Values.words)
    required("automation", Values.oneOf(AUTOMATION))
    val cast = optional("activation", CAST)
    val upcast = optional("upcast", UPCAST)
    val cantrip = optional("cantrip", CANTRIP)
    val moved = if (written("lasting")?.let(::remarks) == true) optional("lasting", MARK_MOVE) else null.also { notPlayed("lasting") }
    notPlayed("scene", "granted", "spheres", "companion", "familiar")
    val other = tells {
        notPlayed("castRounds", "rolled")
        optional("outOfCombat", Values.oneOf(mapOf("castingTime" to Unit), setOf("utility")))
    }
    // A spell that takes longer to cast than a fight leaves, or whose activation is kept for outside one.
    val longCast = written("outOfCombat") == Yaml.Text("castingTime")
    if (!has("activation")) tellWhole("spell")
    val steps = Steps(upcast.orEmpty(), cantrip.orEmpty())
    val made = if (id != null && level != null && lasts != null && cast != null && !other && !unpaid) {
        val between = longCast || cast.betweenFights
        val takesAHand = SOMATIC in named || MATERIAL_COMPONENT in named
        spellOf(Spell.Id(id), level, lasts, cast, steps, moved, material, takesAHand, MATERIAL_COMPONENT in named, ritual, between)
    } else {
        null
    }
    // A spell cast only between fights plays only where it does something then; any other is told.
    val idle = made != null && made.onlyBetweenFights && !made.castsBetweenFights
    if (idle) tellAt(if (longCast) "outOfCombat" else "activation.outOfCombat", "outOfCombat")
    val spell = made.takeIf { !idle }
    steps.tellUntaken(this)
    if (id != null && name != null && level != null && classes != null && text != null && school != null &&
        castingTime != null && range != null && components != null
    ) {
        SpellEntry(
            id, replaces, library, name, level, classes, spell, text, acts(written("activation")), ritual, school, castingTime, range,
            components,
        )
    } else {
        null
    }
}

private const val SOMATIC = "S"
private const val MATERIAL_COMPONENT = "M"

/** The components [components] name, as "V, S, M (a feather)" names V, S and M. */
private fun componentsOf(components: String): Set<String> =
    components.substringBefore('(').split(',').map { it.trim() }.toSet()

// A price in a spell's components, as "worth 25+ GP", "1+ CP" or "25 gp".
private val COSTLY = Regex("""\d[\d,]*\+?\s*(GP|SP|CP|PP|EP)\b""", RegexOption.IGNORE_CASE)

// A component the spell consumes, as "which the spell consumes".
private val CONSUMED = Regex("""\bconsume""", RegexOption.IGNORE_CASE)

/**
 * A spell's costly Material components: all they are worth in gold pieces (`costGp`), which its caster must have, and
 * the part of that the spell consumes (`consumedGp`, none when not written), and the items that are the component
 * when carried, worth as much (`items`, ids). Components bought for each target (`perTarget`), and items for a spell
 * consuming only part of its components, are told, and the spell then does not play.
 */
private val MATERIAL: Reads<Spell.Material> = Keys.map {
    val worth = required("costGp", Gold.price)
    val consumes = optional("consumedGp", Gold.price) ?: Coins.None
    val each = optional("perTarget", Values.trueOrFalse) == true
    val items = optional("items", Values.list(Values.contentId, atLeastOne = true)).orEmpty().toSet()
    when {
        worth == null -> null
        worth == Coins.None -> refuse("costGp", Problem.NotPositive)
        consumes > worth -> refuse("consumedGp", Problem.TooBig(worth.copper / COPPER_A_GOLD))
        each -> tellAt("perTarget", "perTarget")
        // shortcut: which item a spell consuming only part of its components uses up is not read; upgrade when one plays.
        items.isNotEmpty() && consumes > Coins.None && consumes < worth -> tellAt("items", "items")
        else -> Spell.Material(worth, consumes, items)
    }
}

private const val COPPER_A_GOLD = 100

// Whether an action a spell gives while it lasts, written as [lasting], moves what the spell left (`remark`).
private fun remarks(lasting: Yaml): Boolean = when (lasting) {
    is Yaml.Mapping -> lasting["remark"] != null
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}
