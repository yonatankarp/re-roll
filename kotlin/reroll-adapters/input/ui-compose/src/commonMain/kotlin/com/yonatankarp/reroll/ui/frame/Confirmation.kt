package com.yonatankarp.reroll.ui.frame

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook

/**
 * A question put to the player before something that cannot be taken back, a letter over the dimmed book: its
 * [question] as its title and what comes of it ([body]) under it; [keep], the safe answer, on the leading side with
 * the Esc keycap, holding the keyboard as it opens, and putting the letter away answers it too; [leave] on the
 * trailing side, destructive: a quiet button in danger's red words.
 */
@Composable
fun Confirmation(question: String, body: String, keep: String, leave: String, onKeep: () -> Unit, onLeave: () -> Unit) {
    Letter(question, onKeep, body = { Text(body, style = MaterialTheme.typography.bodyLarge) }) { first ->
        BookButton(keep, onKeep, first, keycap = ESC)
        BookButton(leave, onLeave, look = ButtonLook.Quiet, destructive = true)
    }
}
