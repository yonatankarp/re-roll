package com.yonatankarp.reroll.importer.dnd.srd

/** The subclass the SRD gives each class, by the class's name. */
internal val SUBCLASSES = mapOf(
    "Barbarian" to "Path of the Berserker", "Bard" to "College of Lore", "Cleric" to "Life Domain",
    "Druid" to "Circle of the Land", "Fighter" to "Champion", "Monk" to "Warrior of the Open Hand",
    "Paladin" to "Oath of Devotion", "Ranger" to "Hunter", "Rogue" to "Thief", "Sorcerer" to "Draconic Sorcery",
    "Warlock" to "Fiend Patron", "Wizard" to "Evoker",
)

/** A subclass's heading, `<Class> Subclass: <name>`, its class and its name. */
internal val SUBCLASS = Regex("""(?U)^(\w+) Subclass: (.+)$""")

/** The [lines] of the classes' chapter with each subclass's heading, which the text breaks over lines, on one. */
internal fun subclassLines(lines: List<String>): List<String> {
    val out = mutableListOf<String>()
    var at = 0
    while (at < lines.size) {
        val line = lines[at]
        val begun = BEGUN.find(line)
        val name = begun?.let { SUBCLASSES[it.groupValues[1]] }
        if (begun != null && name != null) {
            var got = begun.groupValues[2]
            var end = at
            while (got != name && end + 1 < lines.size && name.startsWith("$got ${lines[end + 1]}".trim())) {
                end++
                got = "$got ${lines[end]}".trim()
            }
            if (got == name) {
                out += "${begun.groupValues[1]} Subclass: $name"
                at = end + 1
                continue
            }
        }
        out += line
        at++
    }
    return out
}

private val BEGUN = Regex("""(?U)^(\w+) Subclass:(?: (.*))?$""")
