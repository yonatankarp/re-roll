package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow

/** The pinned strip at the foot of a phone's or a tablet's page: a strip of page, lifted, holding the next step in reach of a thumb. */
@Composable
fun Pinned(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().shadow(Sizes.lift).paper().padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
        horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
        content = content,
    )
}
