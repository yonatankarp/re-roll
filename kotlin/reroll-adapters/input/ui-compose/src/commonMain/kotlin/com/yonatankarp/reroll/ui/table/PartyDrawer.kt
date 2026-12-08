package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * The party's sheets in a drawer, the player's first: each one's title over a gold rule, the line under it, its
 * figures, each as its label and value, and its words, such as its conditions. A sheet shows only what it has. On a
 * tablet or desktop the drawer opens [top] below the top of the game screen.
 */
@Composable
fun PartyDrawer(party: List<Sheet>, width: WidthClass, top: Dp, onClose: () -> Unit) {
    Drawer("Party", width, onClose, top = top) {
        party.forEach { sheet ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                Subheading(sheet.title)
                sheet.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
                sheet.summary.forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(row.label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text(row.value, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (sheet.tags.isNotEmpty()) Text(sheet.tags.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
