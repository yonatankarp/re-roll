package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics

/** The divider under a scene's title: a brass rule with the fleuron at its middle, as a new chapter opens. It is not read out. */
@Composable
fun Divider(modifier: Modifier = Modifier) {
    val brass = Palette.brass
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(Sizes.line).background(brass))
        Icon(Glyph.Fleuron.vector, null, Modifier.size(Sizes.fleuronWidth, Sizes.fleuronHeight), tint = brass)
        Box(Modifier.weight(1f).height(Sizes.line).background(brass))
    }
}
