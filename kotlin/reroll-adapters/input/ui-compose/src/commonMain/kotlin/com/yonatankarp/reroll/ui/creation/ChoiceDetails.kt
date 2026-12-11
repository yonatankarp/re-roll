package com.yonatankarp.reroll.ui.creation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass

/**
 * The details of [choice] in a drawer headed by its label: the line under its label, then all there is to it.
 * It is put away by [onClose].
 */
@Composable
fun ChoiceDetails(choice: Creation.Choice, width: WidthClass, onClose: () -> Unit) {
    Drawer(choice.label, width, onClose) {
        choice.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        choice.detail?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
}
