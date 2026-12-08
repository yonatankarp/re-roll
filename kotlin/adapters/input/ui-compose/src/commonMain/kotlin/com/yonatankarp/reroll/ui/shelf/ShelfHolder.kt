package com.yonatankarp.reroll.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.ui.frame.bitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the shelf's [screen]: [ShelfScreen.Listing] at first, then the adventures [listAdventures] gives, asked once,
 * and once they are shown, their covers, read through [readPicture]; each in [scope], on [worker], off the thread that
 * draws. A cover that is missing or is no picture leaves its card without one.
 */
class ShelfHolder(
    listAdventures: ListAdventures,
    readPicture: ReadPicture,
    scope: CoroutineScope,
    worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<ShelfScreen>(ShelfScreen.Listing)

    val screen: StateFlow<ShelfScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch {
            val adventures = withContext(worker) { listAdventures() }
            shown.value = ShelfScreen.Listed(adventures)
            val covers = withContext(worker) {
                adventures.mapNotNull { card -> card.cover?.let { cover -> readPicture.bitmap(cover)?.let { card.id to it } } }.toMap()
            }
            shown.update { screen ->
                when (screen) {
                    ShelfScreen.Listing -> screen
                    is ShelfScreen.Listed -> screen.copy(covers = covers)
                }
            }
        }
    }

    /** Shows only the adventures whose title holds [text]. */
    fun filter(text: String) {
        shown.update { screen ->
            when (screen) {
                ShelfScreen.Listing -> screen
                is ShelfScreen.Listed -> screen.copy(filter = text)
            }
        }
    }
}
