package com.yonatankarp.reroll.importer.page

/** A saved page read: its [title] and its text as [blocks]. */
class Page(val title: String, val blocks: List<Block>)

// Tags with no end, and tags whose contents are not the book's text.
private val VOID = setOf("br", "img", "hr", "meta", "link", "input", "col")
private val SKIPPED = setOf("head", "script", "style", "svg", "figure", "nav")

// Tags that end the text before them and start a new block.
private val BREAKS = setOf(
    "p", "li", "ul", "ol", "div", "aside", "blockquote", "section", "article", "table", "thead", "tbody", "tr",
    "caption", "h1", "h2", "h3", "h4", "h5", "h6",
)

// The classes of read-aloud boxes and sidebars, which become quotes; of them, the boxed text read aloud to the players.
private val quoteClass = JsRegex("quote-box|aside|sidebar|rules-text|read-?aloud", "i")
private val readAloudClass = JsRegex("quote-box|read-?aloud", "i")
private val classNames = JsRegex("""\sclass="([^"]*)"""")

// A read-aloud box some pages print without its class: an <aside> with none, named for its area.
private val asideId = JsRegex("""\sid="[^"]*Aside"""")
private val titleTag = JsRegex("""<title>([\s\S]*?)<\/title>""")
private val anyTag = JsRegex("<[^>]*>", "g")
private val token = JsRegex("""<(\/?)([a-z][a-z0-9]*)\b([^>]*)>|([^<]+)|<!--[\s\S]*?-->""", "gi")
private val headingTag = JsRegex("^h[1-6]$")
private val colspan = JsRegex("""colspan="(\d+)"""")
private val headingId = JsRegex("""\bid="([^"]*)"""")
private val pipe = JsRegex("""\|""", "g")
private val star = JsRegex("""\*""", "g")

/**
 * A saved page read by its tags alone, with no document model: the text of its headings, paragraphs, list items and
 * tables, in order, each paragraph, item and table marked where it stands in a read-aloud box or a sidebar, and which. Bold and
 * italics are kept as `**` and `*` (and taken out of headings); a heading inside a table only names the table; a cell
 * spanning columns is followed by empty ones; the head, scripts, styles, pictures, figures and navigation are left out.
 */
fun blocksOf(html: String): Page = PageReader().read(html)

private class PageReader {
    private class Frame(val name: String, val quote: Boolean, val readAloud: Boolean)

    private class TableBeingRead(var caption: String = "", val rows: MutableList<List<String>> = mutableListOf()) {
        var row: MutableList<String> = mutableListOf()
    }

    private class HeadingBeingRead(val level: Int, val id: String)

    private val blocks = mutableListOf<Block>()
    private val stack = mutableListOf<Frame>()
    private var skip = 0
    private var buffer = StringBuilder()
    private var heading: HeadingBeingRead? = null
    private var table: TableBeingRead? = null
    private var cellSpan: Int? = null
    private var ordered = false

    private fun quote(): Boolean = stack.any { it.quote }

    // Read aloud where the innermost box it stands in is a read-aloud box, so a sidebar inside one is not.
    private fun readAloud(): Boolean = stack.lastOrNull { it.quote }?.readAloud == true

    private fun taken(): String = buffer.toString().also { buffer = StringBuilder() }

    private fun flush() {
        // A block inside a cell parts the cell's words, which stay in the cell.
        if (cellSpan != null) {
            buffer.append(' ')
            return
        }
        val text = tidy(taken())
        if (text.isEmpty() || table != null) return
        blocks += Block.Paragraph(text, quote(), readAloud())
    }

    fun read(html: String): Page {
        val title = tidy(anyTag.replace(titleTag.find(html)?.groupValues?.get(1).orEmpty(), ""))
        token.findAll(html).forEach(::step)
        flush()
        return Page(title, blocks)
    }

    private fun step(match: JsMatch) {
        val text = match.groups[4]
        if (text != null) {
            if (skip == 0) buffer.append(text)
            return
        }
        val rawName = match.groups[2] ?: return
        val name = rawName.lowercase()
        val attributes = match.groups[3].orEmpty()
        if (match.groupValues[1] == "/") close(name) else open(name, attributes)
    }

    private fun open(name: String, attributes: String) {
        if (name in SKIPPED) {
            if (name !in VOID) skip += 1
            return
        }
        if (skip != 0) return
        if (name == "br") {
            buffer.append(' ')
            return
        }
        if (name in VOID) return
        when (name) {
            "strong", "b" -> buffer.append("**")
            "em", "i" -> buffer.append('*')
            "ol" -> ordered = true
            "ul" -> ordered = false
        }
        val isHeading = headingTag.test(name)
        // A heading inside a table caption only names that table.
        if (name in BREAKS && !(table != null && isHeading)) flush()
        val classes = classNames.find(attributes)?.groupValues?.get(1).orEmpty()
        val unclassedBox = name == "aside" && classes.isEmpty() && asideId.test(attributes)
        stack += Frame(name, unclassedBox || quoteClass.test(classes), unclassedBox || readAloudClass.test(classes))
        val reading = table
        when {
            name == "table" -> table = TableBeingRead()
            name == "tr" && reading != null -> reading.row = mutableListOf()
            (name == "td" || name == "th") && reading != null -> {
                cellSpan = colspan.find(attributes)?.groupValues?.get(1)?.let { it.toIntOrNull() ?: Int.MAX_VALUE } ?: 1
                buffer = StringBuilder()
            }
            isHeading && reading == null ->
                heading = HeadingBeingRead(name[1].digitToInt(), headingId.find(attributes)?.groupValues?.get(1).orEmpty())
        }
    }

    private fun close(name: String) {
        if (name in SKIPPED) {
            skip = maxOf(0, skip - 1)
            return
        }
        if (skip != 0) return
        val at = stack.indexOfLast { it.name == name }
        val frame = stack.getOrNull(at)
        when (name) {
            "strong", "b" -> buffer.append("**")
            "em", "i" -> buffer.append('*')
        }
        val reading = table
        val span = cellSpan
        val open = heading
        when {
            reading != null && (name == "td" || name == "th") && span != null -> {
                reading.row += pipe.replace(tidy(taken()), "\\|")
                repeat(maxOf(0, span - 1)) { reading.row += "" }
                cellSpan = null
            }
            reading != null && name == "tr" -> if (reading.row.isNotEmpty()) reading.rows += reading.row
            reading != null && name == "caption" -> reading.caption = tidy(taken())
            name == "table" && reading != null -> {
                blocks += Block.Table(reading.caption, reading.rows.toList(), quote(), readAloud())
                table = null
                cellSpan = null
            }
            open != null && name == "h${open.level}" -> {
                val text = star.replace(tidy(taken()), "")
                if (text.isNotEmpty()) blocks += Block.Heading(open.level, open.id, text)
                heading = null
            }
            name == "li" && span == null -> {
                val text = tidy(taken())
                val marker = if (ordered) "1." else "-"
                if (text.isNotEmpty()) blocks += Block.ListItem("$marker $text", frame?.quote ?: quote(), frame?.readAloud ?: readAloud())
            }
            name in BREAKS && !(reading != null && headingTag.test(name)) -> flush()
        }
        // Popped only now, so text standing loose in a box, outside any <p>, is quoted like the box's paragraphs.
        if (at >= 0) stack.subList(at, stack.size).clear()
    }
}
