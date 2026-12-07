package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette

/**
 * The leather bar across the top of every screen: the game's name, the text size a step down and up ([onTextSize]),
 * and About ([onAbout]).
 */
@Composable
fun TopBar(textSize: TextSize, onTextSize: (TextSize) -> Unit, onAbout: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Palette.leather)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier.widthIn(max = PAGE).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Re-roll", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                val smaller = textSize.smaller
                val larger = textSize.larger
                BookButton("A−", { smaller?.let(onTextSize) }, look = ButtonLook.Leather, enabled = smaller != null, description = "A− Smaller text")
                BookButton("A+", { larger?.let(onTextSize) }, look = ButtonLook.Leather, enabled = larger != null, description = "A+ Larger text")
                BookButton("About", onAbout, look = ButtonLook.Leather)
            }
        }
        HorizontalDivider(thickness = 3.dp, color = Palette.gold)
    }
}

/** The widest the page's column grows, centred in a wider window. */
internal val PAGE = 1080.dp
