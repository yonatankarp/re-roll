package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * What a sheet in the party's drawer offers of paper: [sheet] put on paper the platform's [way] ([onPrint]), and, only
 * where [paper] has the official sheet in the player's content folder, that sheet filled from it ([onFill]); side by
 * side on a desktop and a tablet, one above the other across a phone's folio. Neither is taken while a sheet is being
 * put on paper. What went wrong the last time is told under them. The official sheet is looked for as they are shown
 * ([onLook]), so it is offered as the folder holds it each time the drawer opens.
 */
@Composable
fun PaperRow(
    paper: Paper,
    sheet: Sheet,
    way: PaperWay,
    width: WidthClass,
    onLook: () -> Unit,
    onPrint: (Sheet) -> Unit,
    onFill: (Sheet) -> Unit,
) {
    LaunchedEffect(Unit) { onLook() }
    val across = if (width == WidthClass.Phone) Modifier.fillMaxWidth() else Modifier
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
            BookButton(
                way.label, { onPrint(sheet) }, across, ButtonLook.Quiet, enabled = !paper.working,
                description = way.description(sheet.title), glyph = Glyph.Print,
            )
            if (paper.official) {
                BookButton(
                    FILL_OFFICIAL, { onFill(sheet) }, across, ButtonLook.Quiet, enabled = !paper.working,
                    description = "Fill the official sheet with ${sheet.title}'s numbers", glyph = Glyph.Document,
                )
            }
        }
        paper.notice?.let { NoticeLine(it) }
    }
}

/** The button that fills the rule system's own sheet. */
const val FILL_OFFICIAL = "Fill official sheet"
