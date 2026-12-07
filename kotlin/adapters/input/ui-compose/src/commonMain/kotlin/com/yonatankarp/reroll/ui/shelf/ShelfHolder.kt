package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the shelf's [screen]: [ShelfScreen.Listing] at first, then the adventures [listAdventures] gives, asked once,
 * in [scope], on [worker], off the thread that draws.
 */
class ShelfHolder(listAdventures: ListAdventures, scope: CoroutineScope, worker: CoroutineContext = Dispatchers.Default) {
    private val shown = MutableStateFlow<ShelfScreen>(ShelfScreen.Listing)

    val screen: StateFlow<ShelfScreen> = shown.asStateFlow()

    init {
        scope.launch { shown.value = ShelfScreen.Listed(withContext(worker) { listAdventures() }) }
    }
}
