package com.yonatankarp.reroll.ui.table

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.Palette

/** What the decision waited on asks, heading its choices in small capitals, in the page's red. */
@Composable
internal fun Prompt(text: String) {
    Text(text, color = Palette.accent, style = MaterialTheme.typography.titleSmall)
}
