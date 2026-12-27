package com.yonatankarp.reroll.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.ui.frame.CANT_READ_MENU
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import com.yonatankarp.reroll.ui.frame.told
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
import kotlinx.datetime.TimeZoneContext
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Holds the shelf's [screen]: [ShelfScreen.Listing] at first, then the adventures [listAdventures] gives, asked once,
 * with a notice for each of its folders that is a link elsewhere and is not read,
 * and once they are shown, their covers, decoded through [pictures], and the saves [listSaves] gives, asked again each
 * time the shelf is shown ([showSaves]), the newest that plays on told by when it was kept as [clock] and [zone] have
 * it, and its scene's painting then read; each in [scope], on [worker], off the thread that draws. A cover that is
 * missing or is no picture leaves its card without one. Where listing the adventures or the saves throws, the shelf
 * is [ShelfScreen.Failed], until the player tries again ([retry]), which lists both afresh. The adventures are listed
 * again, the shelf kept as it is meanwhile, whenever the window comes back to the player ([windowFocused]), who may have
 * put some in their content folder. Where the game has one, through [content], the shelf offers to show it
 * ([openFolder]) and to install a zip the player picks in it ([installZip]), told by what came of it, and the
 * adventures listed again once one is installed.
 */
class ShelfHolder(
    private val listAdventures: ListAdventures,
    private val pictures: PictureCache,
    private val listSaves: ListSaves,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZoneContext.System.currentTimeZone(),
    private val content: ContentCases? = null,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<ShelfScreen>(ShelfScreen.Listing)
    private var saves: List<ListedSave> = emptyList()
    private var continuing: ShelfScreen.Continuing? = null
    private var attempts = 0
    private var away = false
    private var storeLefts = 0

    val screen: StateFlow<ShelfScreen> = shown.asStateFlow()

    init {
        listTheAdventures()
    }

    private fun listTheAdventures() {
        viewModelScope.launch {
            val (adventures, outside) = told({ said ->
                failed(said)
                return@launch
            }) {
                withContext(worker) { listAdventures() to listAdventures.rootsOutside() }
            }
            val unread = outside.map(::linkedAway)
            shown.update { screen ->
                when (screen) {
                    ShelfScreen.Listing -> ShelfScreen.Listed(
                        adventures, saves = saves, continuing = continuing, unread = unread,
                        install = content?.let { ShelfScreen.Install.Offered },
                    )
                    is ShelfScreen.Listed -> screen.copy(adventures = adventures, unread = unread)
                    is ShelfScreen.Failed -> screen
                }
            }
            val covers = withContext(worker) {
                adventures.mapNotNull { card -> card.cover?.let { cover -> pictures.bitmap(cover)?.let { card.id to it } } }.toMap()
            }
            listed { it.copy(covers = covers) }
        }
    }

    /** Lists the saves again, as they are now, for the shelf being shown. */
    fun showSaves() {
        viewModelScope.launch {
            saves = told({ said ->
                failed(said)
                return@launch
            }) { withContext(worker) { listSaves() } }
            continuing = continuingOf(saves, clock.now())
            showContinuing()
            val latest = continuing?.save ?: return@launch
            val painting = latest.card?.picture?.let { withContext(worker) { pictures.bitmap(it) } } ?: return@launch
            // The saves may have been listed again while it was read, with another to continue.
            continuing = continuing?.takeIf { it.save == latest }?.copy(painting = painting) ?: return@launch
            showContinuing()
        }
    }

    /** Lists the adventures and the saves afresh once the shelf has failed; a second press while they are listed does nothing. */
    fun retry() {
        if (shown.value !is ShelfScreen.Failed) return
        attempts++
        shown.value = ShelfScreen.Listing
        listTheAdventures()
        showSaves()
    }

    private fun failed(said: String) {
        shown.value = ShelfScreen.Failed(Notice(CANT_READ_MENU, listOf(said)), attempts)
    }

    private fun showContinuing() {
        listed { it.copy(saves = saves, continuing = continuing) }
    }

    private fun listed(change: (ShelfScreen.Listed) -> ShelfScreen.Listed) {
        shown.update { screen ->
            when (screen) {
                ShelfScreen.Listing, is ShelfScreen.Failed -> screen
                is ShelfScreen.Listed -> change(screen)
            }
        }
    }

    /** Lists the adventures again when the window comes back to the player, having been left ([focused] false). */
    fun windowFocused(focused: Boolean) {
        if (!focused) {
            away = true
        } else if (away && shown.value is ShelfScreen.Listed) {
            away = false
            listTheAdventures()
        }
    }

    /**
     * Lists the adventures again once the Store has been left [times] times in all, more than when last told, as it
     * may have installed some; told the same count again, as when the shelf is shown again after a setup, it does
     * nothing, and before they were first listed it only counts, their first listing being under way.
     */
    fun storeLeft(times: Int) {
        if (times <= storeLefts) return
        storeLefts = times
        if (shown.value is ShelfScreen.Listed) listTheAdventures()
    }

    /** Shows the content folder; where it cannot be shown, says so. */
    fun openFolder() {
        val cases = content ?: return
        viewModelScope.launch {
            told({ said -> installing(ShelfScreen.Install.Failed(Notice(CANT_SHOW_FOLDER, listOf(said)))) }) {
                withContext(worker) { cases.open() }
            }
        }
    }

    /**
     * Installs the zip the player picks in the content folder, telling what was installed and listing the adventures
     * again, or why nothing was; a press while a zip is picked or installed does nothing.
     */
    fun installZip() {
        val cases = content ?: return
        val listed = shown.value as? ShelfScreen.Listed ?: return
        if (listed.install == ShelfScreen.Install.Working) return
        installing(ShelfScreen.Install.Working)
        viewModelScope.launch {
            val came = told({ said -> ShelfScreen.Install.Failed(Notice(SOMETHING_WRONG, listOf(said))) }) {
                when (val installed = withContext(worker) { cases.install() }) {
                    ZipInstalled.NonePicked -> ShelfScreen.Install.Offered
                    is ZipInstalled.Installed -> ShelfScreen.Install.Installed("Installed ${installed.names.joinToString(", ")}.")
                    is ZipInstalled.Refused -> ShelfScreen.Install.Failed(Notice(installed.said))
                }
            }
            installing(came)
            if (came is ShelfScreen.Install.Installed) listTheAdventures()
        }
    }

    private fun installing(install: ShelfScreen.Install) {
        listed { it.copy(install = install) }
    }

    /** Shows only the adventures whose title holds [text]. */
    fun filter(text: String) {
        listed { it.copy(filter = text) }
    }

    // Who and where read as the save's card does, "Ash, Human fighter · 9 of 12 Hit points · The Ring".
    private fun continuingOf(saves: List<ListedSave>, now: Instant): ShelfScreen.Continuing? = saves.firstNotNullOfOrNull { save ->
        when (save) {
            // A run's earlier autosave is taken up only by choosing it among the saves.
            is ListedSave.Kept -> save.card?.takeIf { !it.ended && !save.earlierAutosave }?.let { card ->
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

/** The words for a content folder the system could not show. */
internal const val CANT_SHOW_FOLDER = "The content folder couldn't be opened."
