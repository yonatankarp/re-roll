package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext

/**
 * How a screen's holder gets the scope it works in: its own, which ends only when the holder is cleared, on the thread
 * that draws the screen, so the holder's state is only ever changed there. The drawing thread is the composition's
 * own, since not every platform has a main dispatcher (the desktop has none).
 */
@Composable
fun holderScope(): () -> CoroutineScope {
    val drawing = rememberCoroutineScope().coroutineContext[ContinuationInterceptor] ?: EmptyCoroutineContext
    return { CoroutineScope(SupervisorJob() + drawing) }
}
