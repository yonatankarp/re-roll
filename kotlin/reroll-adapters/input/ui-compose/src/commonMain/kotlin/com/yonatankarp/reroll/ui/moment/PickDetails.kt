package com.yonatankarp.reroll.ui.moment

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook

/**
 * The whole of a pick in a drawer headed by its label: the line under it, all there is to say of it, and the button
 * that chooses it ([onPick]), put away by its Close ([onClose]). On a tablet or desktop it opens [top] below the top of
 * the game screen.
 */
@Composable
fun PickDetails(choice: Creation.Choice, width: WidthClass, top: Dp, onPick: (Option.Id) -> Unit, onClose: () -> Unit) {
    Drawer(choice.label, width, onClose, top = top) {
        choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        choice.detail?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        BookButton("Choose ${choice.label}", { onPick(choice.option) }, look = ButtonLook.Filled)
    }
}
