package com.yonatankarp.reroll.ui.store

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlin.coroutines.CoroutineContext

/**
 * The Store as the frame shows it: its holder over [cases], its work done on [worker], drawn at the frame's width
 * class, what it tells said of the machine that width is, sending up the way back to the menu ([onBack]).
 */
@Composable
fun StoreRoute(cases: StoreCases, worker: CoroutineContext, onBack: () -> Unit) {
    val scope = holderScope()
    val width = LocalWidthClass.current
    val holder = viewModel { StoreHolder(cases, scope(), worker, deviceAt(width)) }
    val screen by holder.screen.collectAsState()
    Store(screen, width, StoreIntents(holder), onBack)
}
