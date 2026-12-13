package com.yonatankarp.reroll.ui.creation

import androidx.compose.runtime.Composable

/** [content] as it is: a desktop's keyboard suggests nothing. */
@Composable
internal actual fun WithoutSuggestions(content: @Composable () -> Unit) = content()
