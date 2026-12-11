package com.yonatankarp.reroll.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.bitmap
import com.yonatankarp.reroll.ui.saves.agoOf
import com.yonatankarp.reroll.ui.saves.dateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Holds the shelf's [screen]: [ShelfScreen.Listing] at first, then the adventures [listAdventures] gives, asked once,
 * and once they are shown, their covers, read through [readPicture], and the saves [listSaves] gives, asked again each
 * time the shelf is shown ([showSaves]), the newest that plays on told by when it was kept as [clock] and [zone] have
 * it, and its scene's painting then read; each in [scope], on [worker], off the thread that draws. A cover that is missing or is no picture leaves its card
 * without one.
 */
class ShelfHolder(
    listAdventures: ListAdventures,
    private val readPicture: ReadPicture,
    private val listSaves: ListSaves,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel(scope) {
    private val shown = MutableStateFlow<ShelfScreen>(ShelfScreen.Listing)
    private var saves: List<ListedSave> = emptyList()
    private var continuing: ShelfScreen.Continuing? = null

    val screen: StateFlow<ShelfScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch {
            val adventures = withContext(worker) { listAdventures() }
            shown.value = ShelfScreen.Listed(adventures, saves = saves, continuing = continuing)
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

    /** Lists the saves again, as they are now, for the shelf being shown. */
    fun showSaves() {
        viewModelScope.launch {
            saves = withContext(worker) { listSaves() }
            continuing = continuingOf(saves, clock.now())
            showContinuing()
            val latest = continuing?.save ?: return@launch
            val painting = latest.card?.picture?.let { withContext(worker) { readPicture.bitmap(it) } } ?: return@launch
            // The saves may have been listed again while it was read, with another to continue.
            continuing = continuing?.takeIf { it.save == latest }?.copy(painting = painting) ?: return@launch
            showContinuing()
        }
    }

    private fun showContinuing() {
        shown.update { screen ->
            when (screen) {
                ShelfScreen.Listing -> screen
                is ShelfScreen.Listed -> screen.copy(saves = saves, continuing = continuing)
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

    // Who and where read as the save's card does, "Ash, Human fighter · 9 of 12 Hit points · The Ring".
    private fun continuingOf(saves: List<ListedSave>, now: Instant): ShelfScreen.Continuing? = saves.firstNotNullOfOrNull { save ->
        when (save) {
            is ListedSave.Kept -> save.card?.takeIf { !it.ended }?.let { card ->
                ShelfScreen.Continuing(
                    save,
                    where = listOfNotNull(card.hero, card.scene).joinToString(" · ").ifEmpty { null },
                    kept = agoOf(card.savedAt, now) ?: dateOf(card.savedAt, zone),
                )
            }
            is ListedSave.Damaged -> null
        }
    }
}
