package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.same
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.api.lowlevel.Compose
import it.krzeminski.snakeyaml.engine.kmp.common.FlowStyle
import it.krzeminski.snakeyaml.engine.kmp.nodes.CollectionNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.MappingNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.Node
import it.krzeminski.snakeyaml.engine.kmp.nodes.NodeTuple
import it.krzeminski.snakeyaml.engine.kmp.nodes.ScalarNode
import it.krzeminski.snakeyaml.engine.kmp.nodes.SequenceNode
import java.util.IdentityHashMap

/** What rewriting a rules file to hold a merged entry came to. */
sealed interface Rewrite {
    /** The file holds the merged entry already. */
    data object Unchanged : Rewrite

    /** The file's [text] with the changed values rewritten in place. */
    data class Rewritten(val text: String) : Rewrite

    /** The changes at [paths] could not be written in place, so the file is left as it is. */
    data class Unplaced(val paths: List<String>) : Rewrite
}

/**
 * A rules file, whose first item is an entry, rewritten to hold [merged], with only the values that changed written
 * again and every other character left as it was: comments, blank lines, quoting, block text and flow collections. A
 * name taken away goes with its line, a name added comes after the mapping's last, a changed value is written again
 * with its name in block style, and a sequence of another length is written again whole. A change inside a flow
 * collection, under an anchor or an alias, a name added after an alias, or one that would take away the first name of a
 * sequence's item, cannot be
 * written in place: the file is left as it is and the change's path told. So is any rewrite that would not read back as
 * [merged].
 */
fun rewriteEntry(text: String, merged: Value?): Rewrite {
    val root = Compose(LoadSettings()).compose(text)
    val current = (readYamlValue(text) as? Value.Sequence)?.items?.firstOrNull()
    if (same(current, merged)) return Rewrite.Unchanged
    val entry = (root as? SequenceNode)?.takeIf { it.flowStyle == FlowStyle.BLOCK }?.value?.firstOrNull()
    if (entry == null || merged == null || current == null) return Rewrite.Unplaced(listOf("."))
    val rewriter = Rewriter(text, sharedNodes(root))
    rewriter.apply(entry, current, merged, "") { replacement -> rewriter.replaceNode(entry, replacement, after = 0) }
    if (rewriter.unplaced.isNotEmpty()) return Rewrite.Unplaced(rewriter.unplaced)
    val rewritten = rewriter.edited()
    val readBack = runCatching { (readYamlValue(rewritten) as? Value.Sequence)?.items?.firstOrNull() }.getOrNull()
    return if (same(readBack, merged)) Rewrite.Rewritten(rewritten) else Rewrite.Unplaced(listOf("."))
}

// The nodes reached more than once (an anchor's and its aliases') or that carry an anchor.
private fun sharedNodes(root: Node): Set<Node> {
    val seen = IdentityHashMap<Node, Int>()
    fun walk(node: Node) {
        seen[node] = (seen[node] ?: 0) + 1
        if (seen.getValue(node) > 1) return
        if (node is MappingNode) node.value.forEach {
            walk(it.keyNode)
            walk(it.valueNode)
        }
        if (node is SequenceNode) node.value.forEach(::walk)
    }
    walk(root)
    return seen.filter { (node, count) -> count > 1 || node.anchor != null }.keys.toCollection(java.util.Collections.newSetFromMap(IdentityHashMap()))
}

private class Edit(val start: Int, val end: Int, val text: String)

private class Rewriter(private val text: String, private val shared: Set<Node>) {
    val unplaced = mutableListOf<String>()
    private val edits = mutableListOf<Edit>()

    // A position in the text from a mark's count of code points.
    private fun at(codePoints: Int): Int = text.offsetByCodePoints(0, codePoints)

    private fun start(node: Node): Int = at(checkNotNull(node.startMark).index)

    // Where a node's own text ends: a scalar's last character (a block's line breaks after it left out), or a
    // collection's last item's; a flow collection's closing bracket. Null where the last is an alias: its node is its
    // anchor's, written earlier, so it starts before [after], where the name or sequence holding it starts.
    private fun end(node: Node, after: Int): Int? = when {
        start(node) < after -> null
        node is CollectionNode<*> && node.flowStyle == FlowStyle.FLOW -> at(checkNotNull(node.endMark).index)
        node is MappingNode && node.value.isNotEmpty() -> node.value.last().let { end(it.valueNode, start(it.keyNode)) }
        node is SequenceNode && node.value.isNotEmpty() -> end(node.value.last(), start(node))
        else -> {
            var end = at(checkNotNull(node.endMark).index)
            while (end > start(node) && text[end - 1] in "\n\r ") end -= 1
            end
        }
    }

    private fun lineStart(position: Int): Int = text.lastIndexOf('\n', position - 1) + 1

    private fun column(position: Int): Int = position - lineStart(position)

    fun replaceNode(node: Node, replacement: Value, after: Int) {
        val written = yamlItem(replacement, " ".repeat(column(start(node))))
        val end = end(node, after)
        if (written == null || end == null) unplaced += "." else edits += Edit(start(node), end, written)
    }

    private fun replacePair(pair: NodeTuple, name: String, replacement: Value, path: String) {
        val keyStart = start(pair.keyNode)
        val written = yamlPair(name, replacement, " ".repeat(column(keyStart)))
        val end = end(pair.valueNode, keyStart)
        if (written == null || end == null) unplaced += path else edits += Edit(keyStart, end, written)
    }

    /** Rewrites [node], which holds [from], to hold [to], through [replace] where it is written again whole. */
    fun apply(node: Node, from: Value, to: Value, path: String, replace: (Value) -> Unit) {
        if (same(from, to)) return
        if (node in shared || (node is CollectionNode<*> && node.flowStyle == FlowStyle.FLOW && (from.isCollection() && to.isCollection()))) {
            unplaced += path.ifEmpty { "." }
            return
        }
        when {
            node is MappingNode && from is Value.Mapping && to is Value.Mapping -> mapping(node, from, to, path)
            node is SequenceNode && from is Value.Sequence && to is Value.Sequence && from.items.size == to.items.size ->
                node.value.forEachIndexed { index, item ->
                    apply(item, from.items[index], to.items[index], "$path[$index]") { replacement ->
                        if (item in shared) unplaced += "$path[$index]" else replaceNode(item, replacement, start(node))
                    }
                }
            else -> replace(to)
        }
    }

    private fun mapping(node: MappingNode, from: Value.Mapping, to: Value.Mapping, path: String) {
        val pairs = node.value.associateBy { (it.keyNode as? ScalarNode)?.value }
        for ((name, _) in from.entries) {
            if (to.entries.any { it.first == name }) continue
            val pair = pairs[name]
            if (pair == null) {
                unplaced += "$path.$name"
                continue
            }
            remove(pair, "$path.$name")
        }
        for ((name, value) in to.entries) {
            val was = from.entries.firstOrNull { it.first == name }?.second
            val pair = pairs[name]
            when {
                was == null -> add(node, name, value, "$path.$name")
                pair == null -> unplaced += "$path.$name"
                else -> apply(pair.valueNode, was, value, "$path.$name") { replacement -> replacePair(pair, name, replacement, "$path.$name") }
            }
        }
    }

    // A pair taken away with its lines, where it starts a line of its own.
    private fun remove(pair: NodeTuple, path: String) {
        val keyStart = start(pair.keyNode)
        val from = lineStart(keyStart)
        if (text.substring(from, keyStart).isNotBlank()) {
            unplaced += path
            return
        }
        val end = end(pair.valueNode, keyStart)
        if (end == null) {
            unplaced += path
            return
        }
        // The line's own comment goes with it.
        val lineEnd = text.indexOf('\n', end)
        edits += Edit(from, if (lineEnd == -1) text.length else lineEnd + 1, "")
    }

    // A pair added on a line of its own after the mapping's last, at its names' depth.
    private fun add(node: MappingNode, name: String, value: Value, path: String) {
        val first = node.value.firstOrNull()
        val at = node.value.lastOrNull()?.let { end(it.valueNode, start(it.keyNode)) }
        if (node.flowStyle == FlowStyle.FLOW || first == null || at == null) {
            unplaced += path
            return
        }
        val indent = " ".repeat(column(start(first.keyNode)))
        val written = yamlPair(name, value, indent)
        // After the last value's line, its comment included.
        val lineEnd = text.indexOf('\n', at).takeIf { it != -1 } ?: text.length
        if (written == null) unplaced += path else edits += Edit(lineEnd, lineEnd, "\n$indent$written")
    }

    /** The text with every edit made, the last first so the earlier ones' places hold. */
    fun edited(): String = edits.sortedWith(compareByDescending<Edit> { it.start }.thenByDescending { it.end })
        .fold(StringBuilder(text)) { built, edit -> built.replace(edit.start, edit.end, edit.text) }.toString()
}

private fun Value.isCollection(): Boolean = this is Value.Sequence || this is Value.Mapping
