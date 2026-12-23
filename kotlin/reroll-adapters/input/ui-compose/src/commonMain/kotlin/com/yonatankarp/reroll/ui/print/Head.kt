package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed

/** The head of [sheet]'s first printed page: its title, the line under it and its words, over a heavy rule. */
@Composable
internal fun Head(sheet: Sheet, look: Printed) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Printed.NEAR / 2)) {
        Text(sheet.title, style = look.name)
        sheet.subtitle?.let { Text(it, style = look.subtitle) }
        if (sheet.tags.isNotEmpty()) Text(sheet.tags.joinToString(" · "), style = look.tags)
        Box(Modifier.padding(top = Printed.NEAR).fillMaxWidth().height(Printed.BOX_RULE).background(Printed.INK))
    }
}
