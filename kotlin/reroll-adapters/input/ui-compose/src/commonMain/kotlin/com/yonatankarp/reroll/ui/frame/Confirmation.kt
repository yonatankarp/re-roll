package com.yonatankarp.reroll.ui.frame

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import androidx.compose.ui.unit.dp

/**
 * A question put to the player before something that cannot be taken back, a letter on the panel over the dimmed book: [keep], the safe answer, is the prominent
 * one, and putting the question away answers it too; [leave] is plain.
 */
@Composable
fun Confirmation(question: String, keep: String, leave: String, onKeep: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        shape = MaterialTheme.shapes.small,
        containerColor = Palette.panel,
        tonalElevation = 0.dp,
        text = { Text(question, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { BookButton(keep, onKeep, look = ButtonLook.Filled) },
        dismissButton = { BookButton(leave, onLeave) },
    )
}
