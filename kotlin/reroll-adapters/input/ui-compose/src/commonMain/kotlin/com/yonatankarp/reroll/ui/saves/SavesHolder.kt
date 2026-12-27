package com.yonatankarp.reroll.ui.saves

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import com.yonatankarp.reroll.ui.frame.told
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
 * Holds the saves screen's [screen]: [SavesScreen.Listing] at first, then the saves [listSaves] gives, shelved by
 * adventure, the autosave of the run [playing] marked as current when the saves are opened from one, each told by
 * when it was kept as [clock] and [zone] have it, the first selected, and once they are shown,
 * their scenes' paintings, decoded through [pictures]; a save thrown away through [deleteSave] once the player has
 * said so, the saves listed again and the one that takes its place selected, no other asked about meanwhile; each in
 * [scope], on [worker], off the thread that draws. Where listing the saves throws, the screen has failed, until the
 * player tries again ([retry]); where deleting one throws, it is told as not deleted.
 */
class SavesHolder(
    private val listSaves: ListSaves,
    private val deleteSave: DeleteSave,
    private val pictures: PictureCache,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZoneContext.System.currentTimeZone(),
    private val playing: Session? = null,
) : ViewModel(scope) {
    private val shown = MutableStateFlow<SavesScreen>(SavesScreen.Listing)
    private var attempts = 0

    val screen: StateFlow<SavesScreen> = shown.asStateFlow()

    init {
        viewModelScope.launch { list() }
    }

    /** Lists the saves afresh once listing them has failed; a second press while they are listed does nothing. */
    fun retry() {
        if (shown.value !is SavesScreen.Failed) return
        attempts++
        shown.value = SavesScreen.Listing
        viewModelScope.launch { list() }
    }

    /** Selects [save], to load or delete. */
    fun select(save: SaveEntry) {
        listed { it.copy(selected = save.name) }
    }

    /** Asks whether to throw [save] away. */
    fun askToDelete(save: SaveEntry) {
        listed { if (it.busy) it else it.copy(deleting = save, refusal = null) }
    }

    /** Keeps the save asked about. */
    fun keep() {
        listed { it.copy(deleting = null) }
    }

    /** Throws away the save asked about, then lists the saves again, or tells why it could not be. */
    fun delete() {
        val screen = when (val now = shown.value) {
            SavesScreen.Listing, is SavesScreen.Failed -> null
            is SavesScreen.Listed -> now
        } ?: return
        val save = screen.deleting ?: return
        listed { it.copy(deleting = null, busy = true) }
        viewModelScope.launch {
            when (val deleted = told({ said -> Deleted.NotDeleted(said) }) { withContext(worker) { deleteSave(save.name) } }) {
                Deleted.Gone -> {
                    list(place = screen.saves.indexOf(save))
                    listed { it.copy(deleted = save) }
                }
                is Deleted.NotDeleted ->
                    listed { it.copy(refusal = Notice("${save.label} couldn't be deleted.", listOf(deleted.said)), busy = false) }
            }
        }
    }

    /** Lists the saves, the one selected kept selected, or where it is gone, the one now at its [place], or the first. */
    private suspend fun list(place: Int = 0) {
        val now = clock.now()
        val listedSaves = told({ said ->
            shown.value = SavesScreen.Failed(Notice(SOMETHING_WRONG, listOf(said)), attempts)
            return
        }) {
            withContext(worker) { listSaves(playing) }
        }
        val saves = listedSaves.map { entryOf(it, now) }.groupBy { it.name.adventure }.values.flatten()
        val before = shown.value
        // The paintings shown so far stay while the saves are listed again, so a save thrown away blanks none.
        val (shownPictures, selected) = when (before) {
            SavesScreen.Listing, is SavesScreen.Failed -> emptyMap<PicturePath, ImageBitmap>() to null
            is SavesScreen.Listed -> before.pictures to before.selected
        }
        val kept = selected?.takeIf { name -> saves.any { it.name == name } }
            ?: saves.getOrNull(place.coerceAtMost(saves.size - 1).coerceAtLeast(0))?.name
        shown.value = SavesScreen.Listed(saves, shownPictures, kept)
        val wanted = saves.mapNotNull { save ->
            when (save) {
                is SaveEntry.Loadable -> save.picture
                is SaveEntry.Damaged -> null
            }
        }.distinct()
        val unread = wanted.filter { it !in shownPictures }
        val read = withContext(worker) { unread.mapNotNull { path -> pictures.bitmap(path)?.let { path to it } }.toMap() }
        // What another listing read meanwhile stays, and only the paintings of the saves listed are kept.
        listed { screen -> screen.copy(pictures = (screen.pictures + read).filterKeys { it in wanted }) }
    }

    private fun entryOf(save: ListedSave, now: Instant): SaveEntry = when (save) {
        is ListedSave.Kept -> {
            val card = save.card
            val ago = card?.let { agoOf(it.savedAt, now) }
            val date = card?.let { dateOf(it.savedAt, zone) }
            val who = when (card?.kind) {
                SaveCard.Kind.Autosave -> if (save.earlierAutosave) "Earlier autosave" else "Autosave"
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
                current = save.current,
            )
        }
        is ListedSave.Damaged -> SaveEntry.Damaged(save.name, "${save.name.adventure.value}, ${save.name.name}", save.said)
    }

    private fun listed(change: (SavesScreen.Listed) -> SavesScreen.Listed) {
        shown.update { screen ->
            when (screen) {
                SavesScreen.Listing, is SavesScreen.Failed -> screen
                is SavesScreen.Listed -> change(screen)
            }
        }
    }
}
