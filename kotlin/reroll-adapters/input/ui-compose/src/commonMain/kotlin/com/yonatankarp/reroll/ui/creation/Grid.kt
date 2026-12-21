package com.yonatankarp.reroll.ui.creation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * [items] laid out in rows of [columns], each as [cell] draws it in the room it is given, the cells of a row as tall as
 * its tallest and a short last row keeping the others' widths; the arrow keys walk it. Under the row holding the item
 * [inserted] picks, [insert] spans the grid, told which column the item stands in. The grid leaves room above and to
 * its left for the seals on its tiles' corners.
 */
@Composable
internal fun <T> Grid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    inserted: (T) -> Boolean = { false },
    insert: @Composable (column: Int) -> Unit = {},
    cell: @Composable (T, Modifier) -> Unit,
) {
    Column(
        modifier.fillMaxWidth().padding(start = Sizes.near, top = Sizes.near).movedByArrows(),
        verticalArrangement = Arrangement.spacedBy(Sizes.apart),
    ) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Sizes.apart)) {
                row.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
            row.indexOfFirst(inserted).takeIf { it >= 0 }?.let { insert(it) }
        }
    }
}
