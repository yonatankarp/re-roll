package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** The words a tooltip draws, for tests to read: no screen reader is told of them. */
internal val TipWords = SemanticsPropertyKey<String>("TipWords")

private var SemanticsPropertyReceiver.tipWords by TipWords

/** The [words] naming a compact control and its key, hung under it while [shown]. Screen readers hear them from the control. */
@Composable
internal fun KeyTip(words: String, shown: Boolean, above: Boolean = false) {
    if (!shown) return
    val below = with(LocalDensity.current) { Sizes.fingertip.roundToPx() }
    Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, if (above) -below else below)) {
        Text(
            words,
            Modifier.clearAndSetSemantics { tipWords = words }
                .background(Palette.vellum, MaterialTheme.shapes.small)
                .border(Sizes.line, Palette.edge, MaterialTheme.shapes.small)
                .padding(Sizes.near),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
