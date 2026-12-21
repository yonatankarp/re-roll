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

/** A page's title, one to a page, in the title face: a size smaller on a [phone]. */
@Composable
fun Display(text: String, phone: Boolean, modifier: Modifier = Modifier) {
    val style = if (phone) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge
    Text(text, modifier.semantics { heading() }, style = style)
}

/** A screen's, a folio's or a letter's heading, in the title face. */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}

/** A group's head, in small capitals, over a hairline. */
@Composable
fun Subheading(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
        Text(text, Modifier.padding(bottom = Sizes.near / 2), style = MaterialTheme.typography.titleSmall, color = Palette.label)
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
    }
}
