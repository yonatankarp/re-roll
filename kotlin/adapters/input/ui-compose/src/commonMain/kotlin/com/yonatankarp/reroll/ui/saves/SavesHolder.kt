package com.yonatankarp.reroll.ui.saves

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.bitmap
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
 * Holds the saves screen's [screen]: [SavesScreen.Listing] at first, then the saves [listSaves] gives, each told by
 * when it was kept as [clock] and [zone] have it, and once they are shown, their scenes' paintings, read through
 * [readPicture]; a save thrown away through [deleteSave] once the player has said so, and the saves listed again; each
 * in [scope], on [worker], off the thread that draws.
 */
class SavesHolder(
    private val listSaves: ListSaves,
    private val deleteSave: DeleteSave,
    private val readPicture: ReadPicture,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel(scope) {
    private val shown = MutableStateFlow<SavesScreen>(SavesScreen.Listing)

    val screen: StateFlow<SavesScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch { list() }
    }

    /** Asks whether to throw [save] away. */
    fun askToDelete(save: SaveEntry) {
        listed { it.copy(deleting = save, refusal = null) }
    }

    /** Keeps the save asked about. */
    fun keep() {
        listed { it.copy(deleting = null) }
    }

    /** Throws away the save asked about, then lists the saves again, or tells why it could not be. */
    fun delete() {
        val screen = shown.value
        val save = when (screen) {
            SavesScreen.Listing -> null
            is SavesScreen.Listed -> screen.deleting
        } ?: return
        keep()
        viewModelScope.launch {
            when (val deleted = withContext(worker) { deleteSave(save.name) }) {
                Deleted.Gone -> list()
                is Deleted.NotDeleted -> listed { it.copy(refusal = Notice("${save.label} couldn't be deleted.", listOf(deleted.said))) }
            }
        }
    }

    private suspend fun list() {
        val now = clock.now()
        val saves = withContext(worker) { listSaves() }.map { entryOf(it, now) }
        val pictures = when (val before = shown.value) {
            SavesScreen.Listing -> emptyMap()
            is SavesScreen.Listed -> before.pictures
        }
        shown.value = SavesScreen.Listed(saves, pictures)
        val wanted = saves.mapNotNull { save ->
            when (save) {
                is SaveEntry.Loadable -> save.picture
                is SaveEntry.Damaged -> null
            }
        }.distinct().filter { it !in pictures }
        val read = withContext(worker) { wanted.mapNotNull { path -> readPicture.bitmap(path)?.let { path to it } }.toMap() }
        listed { it.copy(pictures = it.pictures + read) }
    }

    private fun entryOf(save: ListedSave, now: Instant): SaveEntry = when (save) {
        is ListedSave.Kept -> {
            val card = save.card
            val ago = card?.let { agoOf(it.savedAt, now) }
            val date = card?.let { dateOf(it.savedAt, zone) }
            val who = when (card?.kind) {
                SaveCard.Kind.Autosave -> "Autosave"
                SaveCard.Kind.Manual, null -> "Saved"
            }
            SaveEntry.Loadable(
                save.name, save.adventure,
                heading = card?.hero ?: save.adventure.title,
                adventureTitle = save.adventure.title.takeIf { card?.hero != null },
                scene = card?.scene,
                kept = listOfNotNull(who, ago ?: date).joinToString(" · "),
                date = date,
                picture = card?.picture,
            )
        }
        is ListedSave.Damaged -> SaveEntry.Damaged(save.name, "${save.name.adventure.value}, ${save.name.name}", save.said)
    }

    private fun listed(change: (SavesScreen.Listed) -> SavesScreen.Listed) {
        shown.update { screen ->
            when (screen) {
                SavesScreen.Listing -> screen
                is SavesScreen.Listed -> change(screen)
            }
        }
    }
}
