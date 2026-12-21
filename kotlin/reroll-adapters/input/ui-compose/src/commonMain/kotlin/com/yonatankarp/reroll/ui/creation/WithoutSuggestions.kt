package com.yonatankarp.reroll.ui.creation

import androidx.compose.runtime.Composable

/**
 * [content], its text field asking the platform's keyboard to suggest no words, as a name is rarely one. Compose's
 * keyboard options turn off correction but not the suggestions over the keys, so each platform asks in its own way.
 */
@Composable
internal expect fun WithoutSuggestions(content: @Composable () -> Unit)
