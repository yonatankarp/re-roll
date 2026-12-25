package com.yonatankarp.reroll.importer.dnd.srd

/** A stat block's ability, its score, its modifier and its save, on a line of their own. */
internal val ABILITY_ROW = Regex("""^(Str|Dex|Con|Int|Wis|Cha) ?(\d+) ([+−-]\d+) ([+−-]?\d+)$""")

/** The abilities in the order a stat block gives them. */
internal val ABILITIES = listOf("Str", "Dex", "Con", "Int", "Wis", "Cha")

/** The parts a stat block is cut into, each heading its own. */
internal val STAT_PARTS = setOf("Traits", "Actions", "Bonus Actions", "Reactions", "Legendary Actions")

/** The labels a stat block's lines start with, each set in bold. */
internal val STAT_LABELS = listOf(
    "AC", "Initiative", "HP", "Speed", "Skills", "Senses", "Languages", "CR", "Immunities", "Resistances",
    "Vulnerabilities", "Gear", "Saving Throws",
)

/** The labels a spell's lines start with, each set in bold. */
internal val SPELL_LABELS = listOf("Casting Time:", "Range:", "Components:", "Component:", "Duration:")

/** The labels that start a line of their own, in bold: a spell's, and a trap's "Trigger:" beside its "Duration:". */
internal val LINE_LABELS = SPELL_LABELS + "Trigger:"

/** The header of a stat block's table of abilities. */
internal const val ABILITY_HEADER = "| Ability | Score | Modifier | Save |"

/** [blocks] with a stat block's ability rows set as one table, Str to Cha, where the first of them stood. */
internal fun withAbilityTable(blocks: List<String>): List<String> {
    val rows = mutableMapOf<String, List<String>>()
    val out = mutableListOf<String?>()
    var at: Int? = null
    for (block in blocks) {
        val row = ABILITY_ROW.matchEntire(block)
        if (row == null) {
            out += block
            continue
        }
        rows[row.groupValues[1]] = row.groupValues.drop(2)
        if (at == null) {
            at = out.size
            out += null
        }
    }
    val place = at ?: return blocks
    val table = listOf(ABILITY_HEADER, "|---|---|---|---|") +
        ABILITIES.mapNotNull { ability -> rows[ability]?.let { "| $ability | ${it.joinToString(" | ")} |" } }
    out[place] = table.joinToString("\n")
    return out.filterNotNull()
}
