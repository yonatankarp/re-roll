package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/** A page's heading, in deep red small capitals. */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}

/** A section's heading, over a gold rule. */
@Composable
fun Subheading(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
        Text(text, Modifier.padding(bottom = Sizes.rule), style = MaterialTheme.typography.titleMedium)
        HorizontalDivider(thickness = Sizes.rule, color = Palette.gold)
    }
}
