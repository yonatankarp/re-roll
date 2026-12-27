package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.yonatankarp.reroll.ui.look.Keycap
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** The board's zoom keys on a slip of vellum under the board: "[[] []] zoom [F] fit", read out as one sentence. */
@Composable
fun ZoomKeyHint(modifier: Modifier = Modifier) {
    if (LocalKeyNames.current == null) return
    Row(
        modifier.clearAndSetSemantics { contentDescription = ZOOM_KEYS }
            .background(Palette.vellum, MaterialTheme.shapes.small)
            .padding(horizontal = Sizes.near, vertical = Sizes.near / 2),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Keycap(name = "[")
        Keycap(name = "]")
        Text("zoom", Modifier.padding(end = Sizes.near / 2), style = MaterialTheme.typography.bodyMedium)
        Keycap(name = "F")
        Text("fit", style = MaterialTheme.typography.bodyMedium)
    }
}

/** What the board's zoom keys are, read out. */
internal const val ZOOM_KEYS = "Press ] to zoom in, [ to zoom out and F to fit the map."
