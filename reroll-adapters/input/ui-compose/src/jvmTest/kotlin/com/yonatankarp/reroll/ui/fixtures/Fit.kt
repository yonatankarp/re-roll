package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.toSize
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.creation.YOUR_HERO
import com.yonatankarp.reroll.ui.frame.TextSize

/** The mocks' stress list (no-slop `fit/check.js`): each short name swapped for a long one, made-up words only. */
val LONG_NAMES = linkedMapOf(
    "Corin" to "Corisande Ashvale", "Tobin" to "Tobias Brightwater", "Bram" to "Bramwell Underbough", "Oren" to "Orenthal Greymantle",
    "Throw Dagger" to "Throw the Dagger of Returning", "Fire Bolt" to "Fire Bolt (cast at 2nd level)", "Shortbow" to "Shortbow of the Northern Wood",
    "Giant Ice Frog" to "Giant Ice Frog Matriarch", "Goblin Chief" to "Goblin Chief Grubnak the Unkind", "Thunderwave" to "Thunderwave (upcast)",
)

/** [words] with every short name of [LONG_NAMES] in them swapped for its long one. */
fun longer(words: String): String = LONG_NAMES.entries.fold(words) { said, (short, long) -> said.replace(short, long) }

/** [content] drawn with its text [size] times as large as the system's, as the game's own text size scales it. */
@Composable
fun AtTextSize(size: TextSize, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * size.percent / PERCENT), content = content)
}

/**
 * Every text drawn that does not fit, each said with how and its words: its words run past its own box ([overflow]), a
 * clip other than a scrolling surface's cuts it off, it runs out of the window where nothing scrolls it, or it lies over
 * another text of the same pane (a drawer or letter lies over the page by design, so only texts both in it or both
 * outside it are compared). Texts only measured, never placed, are left out. Where [inside] is given, only the texts
 * inside a node tagged so are looked at, and each must also lie inside the nearest one.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.textsThatDoNotFit(inside: String? = null): List<String> {
    val texts = onAllNodes(inside?.let { HAS_LAYOUT and hasAnyAncestor(hasTestTag(it)) } ?: HAS_LAYOUT, useUnmergedTree = true)
        .fetchSemanticsNodes().filter { it.isPlaced }
    val overflowing = texts.mapNotNull { node ->
        val layouts = mutableListOf<TextLayoutResult>()
        val _ = node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        layouts.firstNotNullOfOrNull(::overflow)?.let { "$it: ${node.words}" }
    }
    val cut = texts.filter { it.isCutOff() }.map { "out of its container: ${it.words}" }
    val outOfTheWindow = texts.filter { it.isOutOfTheWindow() }.map { "out of the window: ${it.words}" }
    val outOfItsBox = inside?.let { tag ->
        texts.filter { node ->
            val box = generateSequence(node.parent) { it.parent }.first { it.isTagged(tag) }
            !box.unclipped.holds(node.unclipped)
        }.map { "outside its $tag: ${it.words}" }
    }.orEmpty()
    val shown = texts.filter { it.boundsInRoot.width > HALF_PIXEL && it.boundsInRoot.height > HALF_PIXEL }
    val overlapping = shown.flatMapIndexed { at, one ->
        shown.drop(at + 1).filter { other ->
            one.top.id == other.top.id && one.pane == other.pane && !one.isAncestorOf(other) && !other.isAncestorOf(one) &&
                one.boundsInRoot.crosses(other.boundsInRoot)
        }
            .map { other -> "overlap: ${one.words} ${one.boundsInRoot.said} / ${other.words} ${other.boundsInRoot.said}" }
    }
    return overflowing + cut + outOfTheWindow + outOfItsBox + overlapping
}

/**
 * How [layout]'s words run past its box, if they do: cut short with an ellipsis, cut off past the lines it may take,
 * cut off below, or a line wider than the box. A line's width is compared, not where it ends, as a layout read back through the semantics may be laid out as wide
 * as it was once offered, its lines set aligned in that width, whatever its box now is.
 */
private fun overflow(layout: TextLayoutResult): String? = when {
    layout.isLineEllipsized(layout.lineCount - 1) -> "cut short"
    layout.multiParagraph.didExceedMaxLines -> "cut off past its last line (${layout.lineCount} lines)"
    layout.multiParagraph.height > layout.size.height + HALF_PIXEL -> "cut off below (${layout.multiParagraph.height} > ${layout.size.height})"
    else -> (0 until layout.lineCount).maxOfOrNull { layout.getLineRight(it) - layout.getLineLeft(it) }?.takeIf { it > layout.size.width + HALF_PIXEL }
        ?.let { "wider than its box ($it > ${layout.size.width})" }
}

/**
 * Whether less of this is drawn than its window and the surfaces scrolling it leave in view: a clip cuts it off.
 */
private fun SemanticsNode.isCutOff(): Boolean {
    val inView = scrollers.fold(unclipped.intersect(top.boundsInRoot)) { seen, scroller -> seen.intersect(scroller.boundsInRoot) }
    if (inView.width <= HALF_PIXEL || inView.height <= HALF_PIXEL) return false
    return boundsInRoot.width < inView.width - HALF_PIXEL || boundsInRoot.height < inView.height - HALF_PIXEL
}

/** Whether this runs past its window's sides where nothing scrolls it across, or past its foot where nothing scrolls it down. */
private fun SemanticsNode.isOutOfTheWindow(): Boolean {
    val window = top.boundsInRoot
    val across = scrollers.any { it.scrollsAcross }
    val down = scrollers.any { it.scrollsDown }
    return (!across && (unclipped.left < window.left - HALF_PIXEL || unclipped.right > window.right + HALF_PIXEL)) ||
        (!down && (unclipped.top < window.top - HALF_PIXEL || unclipped.bottom > window.bottom + HALF_PIXEL))
}

// shortcut: every pane but the hero card counts as a layer over the page; mark drawers apart if another pane ever sits beside text.

/**
 * The id of the nearest pane (a node with a pane title: a drawer, a letter) this lies in, or null on the page. The hero
 * card is titled a pane for the screen reader, but it sits beside the page's text, not over it, so it is no layer.
 */
private val SemanticsNode.pane: Int?
    get() = generateSequence(parent) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsProperties.PaneTitle).let { title -> title != null && title != YOUR_HERO } }?.id

private val Rect.said: String get() = "(${left.toInt()},${top.toInt()} ${width.toInt()}x${height.toInt()})"

/** The surfaces above this that scroll, either way, the fight's board among them, which pans and zooms its map under its frame. */
private val SemanticsNode.scrollers: List<SemanticsNode>
    get() = generateSequence(parent) { it.parent }.filter { it.scrollsAcross || it.scrollsDown }.toList()

/** Whether this is the fight's board, or the frame its map and tokens are drawn in. */
private val SemanticsNode.isBoard: Boolean get() = isTagged(BOARD) || children.any { it.isTagged(BOARD) }

private fun SemanticsNode.isTagged(tag: String): Boolean = config.getOrNull(SemanticsProperties.TestTag) == tag

/** Whether this is drawn: it and every layout it lies in are placed, as against measured only, unseen, as a slot to size others by. */
private val SemanticsNode.isPlaced: Boolean get() = generateSequence(layoutInfo) { it.parentInfo }.all { it.isPlaced }

private val SemanticsNode.scrollsAcross: Boolean get() = isBoard || SemanticsProperties.HorizontalScrollAxisRange in config

private val SemanticsNode.scrollsDown: Boolean get() = isBoard || SemanticsProperties.VerticalScrollAxisRange in config

private val SemanticsNode.top: SemanticsNode get() = generateSequence(this) { it.parent }.last()

private fun SemanticsNode.isAncestorOf(other: SemanticsNode): Boolean = generateSequence(other.parent) { it.parent }.any { it.id == id }

private val SemanticsNode.words: String
    get() = (config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: config.getOrNull(SemanticsProperties.EditableText)?.text).orEmpty()

/** Where this is drawn, whatever clips it: its place in the root and its own size. */
private val SemanticsNode.unclipped: Rect get() = Rect(positionInRoot, size.toSize())

/** Whether [inner] lies inside this, give or take half a pixel. */
private fun Rect.holds(inner: Rect): Boolean = inner.left >= left - HALF_PIXEL && inner.top >= top - HALF_PIXEL &&
    inner.right <= right + HALF_PIXEL && inner.bottom <= bottom + HALF_PIXEL

/** Whether this and [other] share more than a pixel each way. */
private fun Rect.crosses(other: Rect): Boolean = intersect(other).let { it.width > 1f && it.height > 1f }

private val HAS_LAYOUT = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

private const val HALF_PIXEL = 0.5f
private const val PERCENT = 100f
