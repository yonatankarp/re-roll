package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

/** A legendary action read: its activation, without a cost of its own, and each part of its text left out. */
class LegendaryAction(val activation: Value.Mapping, val left: List<String>)

private val afterShapeShift = JsRegex("""^[^.]+ uses Shape-Shift to [^.]+, then uses the following effect\.\s*(.*)$""", "s")
private val automaticFailure = JsRegex("""\s*\([^)]*automatically fail[^)]*\)""")
private val disadvantageAside = JsRegex("""\(with Disadvantage if [^)]*\)""")
private val disadvantageAsideWithSpace = JsRegex("""\s*\(with Disadvantage if [^)]*\)""")
private val underwater = JsRegex(""" while it is underwater\.""")
private val thenMoves = JsRegex("""\s*The [^.]+ then moves up to its Speed\.""")
private val putsTheCursedToSleep = JsRegex(
    """^[^.]+ targets one creature it can see within (\d+) feet that[’']s cursed by its ([^.]+?)\. The target takes (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage and has the (\w+) condition for (\d+) (hour|minute)s?, until it takes damage\b""",
)
private val damagesThoseInside = JsRegex("""^[^.]+ deals (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage to each creature (engulfed|swallowed) by it\.""")
private val holdingAction = JsRegex("""^(?:Engulf|Swallow)\b""")
private val hidesAndHurts = JsRegex(
    """^[^.]+ uses [^,]+, and one creature of its choice that it can see within (\d+) feet of it takes (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage\.""",
)
private val quake = JsRegex(
    """^[^.]+ moves up to its Speed\. At the end of this movement, [^.]+ in a (\d+)-foot Emanation originating from itself\. Creatures in that area lose Concentration and, if (\w+) or smaller, have the Prone condition\b""",
)

private fun costless(parsed: ParsedAction): Value.Mapping = Value.Mapping(listOf("cost" to sequence()) + parsed.fields.entries)

private fun costless(targeting: Value, resolution: Value): Value.Mapping =
    mapping("cost" to sequence(), "targeting" to targeting, "resolution" to resolution)

/**
 * What a legendary action's [text] holds that the general readers do not take: a save after a change of shape,
 * Temporary Hit Points for a friend, going unseen, a target its curse marked, damage to those it holds; null where
 * none. [actionNames] are the stat block's actions, one of which may hold those it damages.
 */
fun oneOffLegendary(text: String, actionNames: List<String>, readers: Readers): LegendaryAction? {
    val left = mutableListOf<String>()
    val lead = afterShapeShift.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    if (lead != null) {
        val parsed = readers.save.read(automaticFailure.replace(lead, ""), left)
        if (parsed != null) {
            left += "its change of shape first"
            return LegendaryAction(costless(parsed), left)
        }
    }
    // Disadvantage for what the target holds is left out of the save.
    if (disadvantageAside.test(text)) {
        val parsed = readers.save.read(disadvantageAsideWithSpace.replace(text, ""), left)
        if (parsed != null) {
            left += "Disadvantage for what the target holds"
            return LegendaryAction(costless(parsed), left)
        }
    }
    val boon = boonOf(text)
    if (boon != null) {
        left += boon.left
        return LegendaryAction(costless(boon.targeting, automaticOf(boon.effects)), left)
    }
    val unseen = invisibleOf(text)
    if (unseen != null) {
        left += unseen.left
        return LegendaryAction(costless(SELF_TARGET, automaticOf(listOf(unseen.effect))), left)
    }
    // A save only underwater, with a move after it.
    if (" while it is underwater." in text) {
        val parsed = readers.save.read(thenMoves.replace(underwater.replace(text, "."), ""), left)
        if (parsed != null) {
            left += listOf("needing water", "its move after")
            return LegendaryAction(costless(parsed), left)
        }
    }
    // Damage and sleep for one its curse marked.
    val cursed = putsTheCursedToSleep.find(text)
    val cursedType = damageTypeOf(cursed?.groups?.get(4))
    val cursedCondition = conditionOf(cursed?.groups?.get(5))
    if (cursed != null && cursed.groupValues[3].isNotEmpty() && cursedType != null && cursedCondition != null) {
        left += "waking by a shake"
        val minutes = cursed.groupValues[6].toDouble() * if (cursed.groupValues[7] == "hour") 60 else 1
        return LegendaryAction(
            costless(
                mapping(
                    "creatures" to 1.number,
                    "range" to cursed.groupValues[1].toDouble().number,
                    "side" to "enemy".text,
                    "afflicted" to cursed.groupValues[2].text,
                ),
                automaticOf(
                    listOf(
                        mapping(
                            "kind" to "applyCondition".text,
                            "condition" to cursedCondition.text,
                            "duration" to mapping("minutes" to minutes.number),
                            "repeatSave" to false.flag,
                            "endsOnDamage" to true.flag,
                        ),
                    ),
                    listOf(mapping("amount" to amountIn(cursed.groupValues[3]), "type" to cursedType.text)),
                ),
            ),
            left,
        )
    }
    // Damage to each creature it has engulfed or swallowed.
    val inside = damagesThoseInside.find(text)
    val insideType = damageTypeOf(inside?.groups?.get(2))
    val holder = actionNames.firstOrNull { holdingAction.test(it) }
    if (inside != null && inside.groupValues[1].isNotEmpty() && insideType != null && holder != null) {
        return LegendaryAction(
            costless(
                mapping("creatures" to 6.number, "range" to 5.number, "side" to "enemy".text, "afflicted" to holder.text),
                automaticOf(emptyList(), listOf(mapping("amount" to amountIn(inside.groupValues[1]), "type" to insideType.text))),
            ),
            left,
        )
    }
    // Hiding first, then damage to one creature near.
    val veil = hidesAndHurts.find(text)
    val veilType = damageTypeOf(veil?.groups?.get(3))
    if (veil != null && veil.groupValues[2].isNotEmpty() && veilType != null) {
        left += "hiding first"
        return LegendaryAction(
            costless(
                mapping("creatures" to 1.number, "range" to veil.groupValues[1].toDouble().number, "side" to "enemy".text),
                automaticOf(emptyList(), listOf(mapping("amount" to amountIn(veil.groupValues[2]), "type" to veilType.text))),
            ),
            left,
        )
    }
    // A move ending in a shock wave that knocks those near Prone.
    val shaken = quake.find(text)
    if (shaken != null) {
        left += listOf("breaking Concentration", "its size limit", "a full Speed's move")
        return LegendaryAction(
            costless(
                mapping("area" to mapping("shape" to "emanation".text, "radius" to shaken.groupValues[1].toDouble().number), "range" to "self".text, "side" to "enemy".text),
                automaticOf(
                    listOf(
                        mapping(
                            "kind" to "applyCondition".text,
                            "condition" to "prone".text,
                            "duration" to mapping("minutes" to 1.number),
                            "repeatSave" to false.flag,
                            "endsOnDamage" to false.flag,
                        ),
                    ),
                ),
            ),
            left,
        )
    }
    return null
}
