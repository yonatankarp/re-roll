package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag

/**
 * The book open on the table, as a desktop shows it: two equal pages, [left] and [right], each with its margin, in a
 * tooled leather cover, the spine at the middle. One light falls from above the spread's middle: the pages lift under
 * it, curve down into the spine and fall off toward their corners, and their fore-edges and foot are gilt; the table
 * is lit in a pool and darkens toward the window's edges.
 */
@Composable
fun Book(left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit, modifier: Modifier = Modifier) {
    val scheme = Palette
    Box(modifier.fillMaxSize().table(scheme)) {
        Row(
            Modifier.fillMaxSize()
                .padding(start = Sizes.bookSide, end = Sizes.bookSide, top = Sizes.bookTop, bottom = Sizes.bookFoot)
                .shadow(Sizes.float, COVER, ambientColor = Color.Black, spotColor = Color.Black)
                .background(Brush.verticalGradient(listOf(scheme.cover, scheme.coverDeep)), COVER)
                .drawBehind { tooled(scheme) }
                .padding(Sizes.cover),
        ) {
            Page(spineAtRight = true, Modifier.weight(1f).fillMaxHeight(), left)
            Page(spineAtRight = false, Modifier.weight(1f).fillMaxHeight(), right)
        }
    }
}

/** One page of the open book, [content] inside its margin, its spine on the right ([spineAtRight]) or on the left. */
@Composable
private fun Page(spineAtRight: Boolean, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = Palette
    Column(modifier.drawBehind { lit(scheme, spineAtRight) }.padding(Sizes.pagePad).testTag(PAGE), content = content)
}

/** The table under the book: lit in a pool a little above the window's middle, dark at its edges. */
private fun Modifier.table(scheme: Scheme): Modifier = drawBehind {
    drawRect(scheme.table)
    drawRect(Brush.radialGradient(0f to scheme.tableLit, TABLE_POOL to scheme.table, center = Offset(size.width / 2, size.height * LIGHT_Y), radius = size.maxDimension * TABLE_REACH))
}

/** The line tooled into the cover a little in from its edge: dark, with a light lower lip. */
private fun DrawScope.tooled(scheme: Scheme) {
    val inset = Sizes.tooling.toPx()
    val line = Sizes.line.toPx()
    val corner = CornerRadius(Sizes.rule.toPx())
    val box = Size(size.width - inset * 2, size.height - inset * 2)
    drawRoundRect(scheme.toolingLip, Offset(inset, inset + line), box, corner, style = Stroke(line))
    drawRoundRect(scheme.tooling, Offset(inset, inset), box, corner, style = Stroke(line))
}

/**
 * A page under the one light: lighter where the light falls, toward the spread's middle, falling off toward its outer
 * corners, curving down into the spine on the side [spineAtRight] says, its fore-edge and foot gilt. The curve's shade
 * lies inside the page's margin, so no text is written on it.
 */
private fun DrawScope.lit(scheme: Scheme, spineAtRight: Boolean) {
    val spine = if (spineAtRight) size.width else 0f
    val outer = size.width - spine
    drawRect(scheme.parchment)
    drawRect(Brush.radialGradient(listOf(scheme.pageCentre, Color.Transparent), Offset(size.width * if (spineAtRight) LIT_NEAR else 1 - LIT_NEAR, size.height * LIGHT_Y), size.width * LIT_REACH))
    drawRect(Brush.radialGradient(FALL_OFF to Color.Transparent, 1f to scheme.pageDeep, center = Offset(spine, size.height * LIGHT_Y), radius = size.width * FALL_REACH))
    val fold = Sizes.gutterFold.toPx() / size.width
    val shade = Sizes.gutterShade.toPx() / size.width
    val curve = arrayOf(0f to scheme.gutter, fold to scheme.pageDeep, shade to Color.Transparent)
    drawRect(Brush.horizontalGradient(*curve, startX = spine, endX = outer))
    val edge = Sizes.giltEdge.toPx()
    drawRect(scheme.gilt, Offset(if (spineAtRight) 0f else size.width - edge, 0f), Size(edge, size.height))
    val stack = Sizes.pageStack.toPx()
    drawRect(scheme.gilt, Offset(0f, size.height - stack), Size(size.width, stack))
    drawRect(scheme.giltDeep, Offset(0f, size.height - Sizes.line.toPx()), Size(size.width, Sizes.line.toPx()))
}

/** The tag of a page's room inside its margin, where all it holds is written, for the tests that look for it. */
const val PAGE = "page"

/** The cover's corners. */
private val COVER = RoundedCornerShape(Sizes.near / 2)

/** How far down the window the one light falls, from the top. */
private const val LIGHT_Y = 0.42f

/** How far the table's lit pool reaches before the table is dark, and how wide its light is. */
private const val TABLE_POOL = 0.78f
private const val TABLE_REACH = 0.6f

/** Where on a page the light falls hardest, from its spine, and how far its light reaches. */
private const val LIT_NEAR = 0.6f
private const val LIT_REACH = 0.75f

/** Where a page starts to fall off toward its corners, and how far from its spine it reaches its darkest. */
private const val FALL_OFF = 0.55f
private const val FALL_REACH = 1.3f
