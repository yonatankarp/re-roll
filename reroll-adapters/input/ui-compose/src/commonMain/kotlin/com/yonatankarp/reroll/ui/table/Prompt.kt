package com.yonatankarp.reroll.ui.table

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** What the decision waited on asks, heading its choices in bold sans. */
@Composable
internal fun Prompt(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall)
}
