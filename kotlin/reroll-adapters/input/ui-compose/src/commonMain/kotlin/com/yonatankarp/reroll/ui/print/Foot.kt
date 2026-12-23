package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/** A printed page's foot, under a hairline: the [adventure] it was printed from, and the game and which [page] of [pages] it is. */
@Composable
internal fun Foot(adventure: String, page: Int, pages: Int, look: Printed) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
        Box(Modifier.fillMaxWidth().height(Printed.HAIRLINE).background(Printed.INK))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(adventure, Modifier.weight(1f), style = look.small)
            Text("Re-roll · page $page of $pages", style = look.small)
        }
    }
}
