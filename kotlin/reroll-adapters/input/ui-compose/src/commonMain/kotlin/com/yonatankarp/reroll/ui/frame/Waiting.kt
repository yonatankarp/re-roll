package com.yonatankarp.reroll.ui.frame

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

/** The [words] a screen says while the game reads what it will show, told when the reader is free, so it is never blank. */
@Composable
fun Waiting(words: String, modifier: Modifier = Modifier) {
    Text(words, modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge)
}
