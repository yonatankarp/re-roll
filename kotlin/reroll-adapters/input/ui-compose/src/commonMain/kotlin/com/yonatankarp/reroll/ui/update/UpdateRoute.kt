package com.yonatankarp.reroll.ui.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yonatankarp.reroll.ui.frame.holderScope
import kotlin.coroutines.CoroutineContext

/**
 * An update as the shelf tells it: its holder over [cases], kept by the shelf's entry so the game looks once a launch,
 * its work done on [worker]; once the installer is running, [onHandedOver] is told, so the game can close.
 */
@Composable
fun UpdateRoute(cases: UpdateCases, worker: CoroutineContext, onHandedOver: () -> Unit) {
    val scope = holderScope()
    val holder = viewModel { UpdateHolder(cases, scope(), worker) }
    val screen by holder.screen.collectAsState()
    LaunchedEffect(screen) {
        when (screen) {
            UpdateScreen.HandedOver -> onHandedOver()
            UpdateScreen.Quiet, is UpdateScreen.Offered, is UpdateScreen.Installing, is UpdateScreen.Refused -> Unit
        }
    }
    UpdateOffer(screen, holder::install, holder::later, holder::cancel)
}
