package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Autosave
import com.yonatankarp.reroll.application.port.input.save.DeleteSave
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.ListSaves
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.LoadRun
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.SaveRun
import com.yonatankarp.reroll.application.port.input.save.Saved
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Noon on the eighth of December 2026, when the tests' first save is kept. */
val NOON: Instant = Instant.parse("2026-12-08T12:00:00Z")

/**
 * The tests' saves, kept in memory: each run saved, or autosaved under its seed's autosave, kept under its name with a
 * card of the scene it was kept in, each a minute after the one before from noon; every save refused for [refusal]
 * while one is given, which a test may change as the disk fills or is mended. They are
 * listed newest first, the autosave of the run being played told as current, with [alsoListed] after them, loaded as the session kept, and thrown away through
 * [deleteSave], or refused for [undeletable] when one is given; listing or deleting throws while [unlistable] or
 * [undeletableDisk] is given. It keeps every name the player saved
 * under, every session autosaved, every name loaded and every name thrown away, in order. Every load is answered with
 * [restored] when one is given, as a save the game refuses to take up would be.
 */
class Chest(
    var refusal: String? = null,
    private val alsoListed: List<ListedSave> = emptyList(),
    private val undeletable: String? = null,
    private val restored: Restored? = null,
) : SaveRun, Autosave, LoadRun, ListSaves {
    /** What listing the saves throws while it is given, as a disk that cannot be read would. */
    var unlistable: String? = null

    /** What throwing a save away throws while it is given, as a disk taken out would. */
    var undeletableDisk: String? = null

    private val kept = linkedMapOf<SaveName, Pair<Session, SaveCard>>()
    val saved = mutableListOf<String>()
    val autosaved = mutableListOf<Session>()
    val loaded = mutableListOf<SaveName>()
    val deleted = mutableListOf<SaveName>()
    var listed = 0
        private set

    /** The names kept as runs' earlier autosaves. */
    private val earlier = mutableSetOf<SaveName>()

    /**
     * [session] kept under [name] as the kind of save [kind] is, naming [hero], and [ended] or not, as though saved
     * before the test began.
     */
    fun keep(session: Session, name: String, kind: SaveCard.Kind = SaveCard.Kind.Manual, ended: Boolean = false, hero: String? = null) {
        kept[SaveName(session.adventure, name)] = session to cardOf(session, kind).copy(ended = ended, hero = hero)
    }

    /** [session] kept under [name] as its run's earlier autosave, as though put aside before the test began. */
    fun keepAsTheEarlierAutosave(session: Session, name: String) {
        keep(session, name, SaveCard.Kind.Autosave)
        earlier += SaveName(session.adventure, name)
    }

    override fun invoke(session: Session, name: String): Saved {
        saved += name
        return write(SaveName(session.adventure, name), session, SaveCard.Kind.Manual)
    }

    override fun invoke(session: Session): Saved {
        autosaved += session
        return write(SaveName(session.adventure, "${session.seed}-autosave"), session, SaveCard.Kind.Autosave)
    }

    override fun invoke(name: SaveName): Restored {
        loaded += name
        restored?.let { return it }
        return kept[name]?.let { (session) -> Restored.Playing(session) } ?: Restored.NoSuchSave
    }

    override fun invoke(playing: Session?): List<ListedSave> {
        listed++
        unlistable?.let { throw IllegalStateException(it) }
        val current = playing?.let { SaveName(it.adventure, "${it.seed}-autosave") }
        return kept.entries.reversed().map { (name, kept) ->
            ListedSave.Kept(name, cardOf(name.adventure.value), kept.second, name in earlier, name == current)
        } + alsoListed
    }

    /** Throwing away what is kept here, or refusing to for [undeletable] when one is given. */
    val deleteSave: DeleteSave = object : DeleteSave {
        override fun invoke(name: SaveName): Deleted {
            undeletableDisk?.let { throw IllegalStateException(it) }
            if (undeletable != null) return Deleted.NotDeleted(undeletable)
            deleted += name
            kept -= name
            return Deleted.Gone
        }
    }

    private fun write(name: SaveName, session: Session, kind: SaveCard.Kind): Saved {
        refusal?.let { return Saved.NotKept(it) }
        kept.remove(name)
        kept[name] = session to cardOf(session, kind)
        return Saved.Kept
    }

    private fun cardOf(session: Session, kind: SaveCard.Kind) =
        SaveCard(kind, NOON + kept.size.minutes, session.sceneTitle, session.picture, null, session.ended != null)
}
