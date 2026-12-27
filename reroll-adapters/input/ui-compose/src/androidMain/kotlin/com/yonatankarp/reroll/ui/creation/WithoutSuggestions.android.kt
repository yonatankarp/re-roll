package com.yonatankarp.reroll.ui.creation

import android.text.InputType
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest

/**
 * [content], each keyboard it opens told to suggest nothing (`TYPE_TEXT_FLAG_NO_SUGGESTIONS`), keeping every other flag
 * Compose set, such as capitalising each word.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun WithoutSuggestions(content: @Composable () -> Unit) = InterceptPlatformTextInput(
    interceptor = { request, next ->
        next.startInputMethod(
            PlatformTextInputMethodRequest { attributes ->
                request.createInputConnection(attributes).also { attributes.inputType = attributes.inputType or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS }
            },
        )
    },
    content = content,
)
