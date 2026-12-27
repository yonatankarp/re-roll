package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/** A printed [block] whole, in a column of the first page's band: its heading and each of its rows or lines. */
@Composable
internal fun WholeBlock(block: Block, look: Printed) {
    Column(Modifier.fillMaxWidth()) {
        when (block) {
            is Block.Section -> {
                SectionHeading(block.section.title, look)
                block.section.rows.forEach { SectionRow(it, block.section.layout, look) }
            }
            is Block.Table -> {
                SectionHeading(block.title, look)
                TableHeads(block.columns, look)
                block.lines.forEach { TableCells(block.columns, it, look) }
            }
        }
    }
}
