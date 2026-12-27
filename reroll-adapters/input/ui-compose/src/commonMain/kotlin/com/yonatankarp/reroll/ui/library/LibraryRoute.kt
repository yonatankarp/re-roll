package com.yonatankarp.reroll.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.ui.frame.LocalWidthClass
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlin.coroutines.CoroutineContext

/**
 * The book library as the frame shows it: its holder over [cases], its work done on [worker], drawn at the frame's
 * width class, sending up the way back to where it was opened from ([onBack]).
 */
@Composable
fun LibraryRoute(cases: LibraryCases, worker: CoroutineContext, onBack: () -> Unit) {
    val scope = holderScope()
    val holder = viewModel { LibraryHolder(cases, scope(), worker) }
    val screen by holder.screen.collectAsState()
    Library(screen, LocalWidthClass.current, holder::openBook, holder::search, holder::read, holder::closeSection, holder::ruling, onBack, holder::retry)
}
