package com.yonatankarp.reroll.importer.dnd.srd

import com.yonatankarp.reroll.importer.library.Library
import com.yonatankarp.reroll.importer.library.LibraryEntry
import com.yonatankarp.reroll.importer.library.LibraryKind
import com.yonatankarp.reroll.importer.library.slugOf
import com.yonatankarp.reroll.importer.library.wordCount

/** The title of the SRD 5.2.1's library. */
const val SRD_TITLE = "System Reference Document 5.2.1"

/**
 * The SRD 5.2.1's library from the text of its chapters, read by [chapterText] from each chapter's file name: each
 * chapter cut at its headings, a class's own under the class and a subclass's under both, each section's paragraphs,
 * tables and stat blocks in Markdown. A paragraph that a heading or a box cut in two is made whole, and a heading met
 * again is told apart by the heading before it.
 */
fun srdLibrary(chapterText: (String) -> String): Library {
    val sections = mutableListOf<Section>()
    for (chapter in SrdChapter.entries) sections += sectionsOf(chapter, chapterText(chapter.file), sections)
    val files = LinkedHashMap<String, String>()
    val entries = mutableListOf<LibraryEntry>()
    val seen = mutableSetOf<List<String>>()
    var previous = emptyList<String>()
    for (section in sections) {
        val path = if (section.path in seen) section.path.dropLast(1) + previous.last() + section.path.last() else section.path
        seen += section.path
        previous = path
        val text = "### ${section.title}\n\n" + section.blocks.joinToString("\n\n") + "\n"
        val file = "${(entries.size + 1).toString().padStart(4, '0')}-${slugOf(section.title)}.md"
        files[file] = text
        entries += LibraryEntry(path, "", file, wordCount(text), section.kind)
    }
    return Library(SRD_TITLE, files, entries)
}

// A section: its heading's [path], its [title], its [kind] and its Markdown [blocks].
private class Section(val path: List<String>, val title: String, val kind: LibraryKind, val blocks: MutableList<String>)

// The sections of one [chapter] from its [text], a paragraph cut in two made whole with what came [before].
private fun sectionsOf(chapter: SrdChapter, text: String, before: MutableList<Section>): List<Section> {
    val read = linesOf(text).dropWhile { it.isEmpty() || it == chapter.title || it in chapter.title.split(" ") }
    val lines = if (chapter == SrdChapter.Classes) subclassLines(read) else read
    // A trap's kind line marks its name as an entry's does, though traps are no run of entries the chapter ends with.
    val entry = chapter.entry ?: TRAP.takeIf { chapter == SrdChapter.GameplayToolbox }
    val tables = tableRunsIn(lines, entry)
    val inTable = BooleanArray(lines.size).also { marks -> tables.forEach { range -> range.forEach { marks[it] = true } } }
    val heads = headsOf(chapter, lines, inTable)
    val bounds = listOf(null to 0) + heads.map { lines[it] to it }
    val found = mutableListOf<Section>()
    var klass: String? = null
    var subclass: String? = null
    for ((n, bound) in bounds.withIndex()) {
        val (heading, at) = bound
        val end = bounds.getOrNull(n + 1)?.second ?: lines.size
        val start = if (heading == null) at else at + 1
        val sub = heading?.let { SUBCLASS.matchEntire(it) }
        if (chapter == SrdChapter.Classes && heading in CLASSES) {
            klass = heading
            subclass = null
        } else if (sub != null) {
            klass = sub.groupValues[1]
            subclass = sub.groupValues[2]
        }
        val statBlock = heading != null && chapter.kind == LibraryKind.Monster
        val blocks = sectionBlocks(lines, start until end, tables, entry, statBlock).filter { it.isNotEmpty() }.toMutableList()
        mendCuts(blocks, (before + found).takeLast(2).map { it.blocks })
        if (blocks.isEmpty()) continue
        val title = if (sub != null) sub.groupValues[2] else heading ?: chapter.title
        val path = when {
            heading == null -> listOf(chapter.title)
            sub != null -> listOfNotNull(chapter.title, klass, subclass)
            else -> listOfNotNull(chapter.title, klass?.takeIf { it != heading }, subclass, heading)
        }
        found += Section(path, title, if (heading == null) LibraryKind.Rules else chapter.kind, blocks)
    }
    return found
}

private val CLASSES = SUBCLASSES.keys

// The lines of [lines] that head a section of [chapter].
private fun headsOf(chapter: SrdChapter, lines: List<String>, inTable: BooleanArray): List<Int> {
    val heads = mutableListOf<Int>()
    var afterEnded = true
    var seenEntry = false
    val entry = chapter.entry
    for ((at, s) in lines.withIndex()) {
        val next = lines.drop(at + 1).firstOrNull { it.isNotEmpty() }.orEmpty()
        // An entry's kind line may wrap, as a magic item's list of weapons does, the line left open at a comma or a bracket.
        val wraps = next.endsWith(",") || next.count { it == '(' } > next.count { it == ')' }
        val kind = if (wraps) lines.asSequence().drop(at + 1).filter { it.isNotEmpty() }.take(2).joinToString(" ") else next
        var heading = when {
            entry != null && s.isNotEmpty() && s.length < 50 && entry.containsMatchIn(kind) && !entry.containsMatchIn(s) -> {
                seenEntry = true
                true
            }
            chapter == SrdChapter.Feats && s.endsWith(" Feats") && titleCase(s) -> true
            chapter == SrdChapter.GameplayToolbox && s.isNotEmpty() && s.length < 50 && TRAP.containsMatchIn(next) && !TRAP.containsMatchIn(s) -> true
            !seenEntry -> isHeading(lines, at, afterEnded, inTable[at])
            else -> false
        }
        // The line under a subclass's heading is its tagline.
        if (heading && heads.lastOrNull() == at - 1 && SUBCLASS.matches(lines[at - 1])) heading = false
        if (chapter == SrdChapter.Classes && ((s in CLASSES && next == "Core $s Traits") || SUBCLASS.matches(s) || (s.endsWith(" Spell List") && s.removeSuffix(" Spell List") in CLASSES))) heading = true
        if (heading) {
            heads += at
            afterEnded = true
        } else if (s.isNotEmpty()) {
            afterEnded = ended(s)
        } else if (at > 0 && lines[at - 1].isNotEmpty()) {
            afterEnded = true
        }
    }
    return heads
}

// A trap's kind line, under its name: "Deadly Trap (Levels 1–4)", "Nuisance Trap (Levels 1–4)".
private val TRAP = Regex("""^(?:Deadly|Nuisance) Trap \(Levels""")
