package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.NONE_PLAYED
import com.yonatankarp.reroll.ui.board.standing
import com.yonatankarp.reroll.ui.board.turnStanding
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.moment.ShopTab

/**
 * What the game screen shows of a run of [adventure]: where the [run] stands, the scene's painting or else the
 * adventure's cover once read ([picture]), the last answer refused in the words the player is told ([refusal]), what
 * is [open] over the page, if anything, whether the run as it stands is [kept] in a save, and what came of the
 * player's last save, until the next answer, or of the last autosave that failed, until a save is kept ([note]). The
 * journal shows its [tab], the one last shown, and marks as new each clue found at or after the step [leadsSeen], the
 * run's inputs counted when its leads were last looked at, or when the run was begun or taken up. The party's drawer
 * shows the sheet of [sheet], the one last turned to, or the player's when none was or it is no longer in the party.
 * While a character is made, the player looks at the ways in as [making] says, and the hero's name typed on the step
 * that asks it and not yet given is [typed], until the next page. A merchant's stall shows the wares of
 * its tab [wares], Buy as each stall opens. While the game has worked on something long enough to be seen waiting, the
 * screen is [busy]. A fight's battle map and tokens are drawn from [pieces], those of the fight going on read so far,
 * by their paths, and the fighter tapped on its board is [picked], the choices then narrowed to those aimed at it, until
 * it is tapped again, the board elsewhere, Esc pressed or the next page shown. The dice [thrown] for the player's own
 * rolls by the last answer roll on the table until they are put away, none for a run begun, taken up or taken back;
 * after them the [cues] of the last answer play over the board until they are put away, the fight drawn as it was
 * [held] before the answer, even one the answer ended, each token changing as its cue plays, the one [playing] by its
 * place, none before the first begins, kept here so a board drawn again, as when the window changes width, goes on from it
 * and none is heard twice; and the [sighted], the kinds of
 * foe the answer brought the party its first sight of in the run, stand on a plate over the page until it is put away.
 * While a fight goes on, its board may be shown alone ([mapped]), as the phone's Map shows it, until the page is shown
 * again, a fighter is picked on it or the fight ends. What the books the scene links mark to be read aloud to the
 * players is [fromTheBook], each box in the order the scene links its sections, read once for the scene; the sections'
 * headings, the DM's, are never kept here. The pin chosen on the journal's map is [pin], until it is chosen again.
 */
data class PlayScreen(
    val adventure: AdventureCard,
    val run: Run = Run.Opening,
    val picture: ImageBitmap? = null,
    val refusal: String? = null,
    val open: Open? = null,
    val kept: Boolean = false,
    val note: Note? = null,
    val tab: JournalTab = JournalTab.Story,
    val leadsSeen: Int = 0,
    val making: Making = Making.AllWaysIn,
    val typed: String? = null,
    val sheet: ActorId? = null,
    val wares: ShopTab = ShopTab.Buy,
    val busy: Boolean = false,
    val pieces: Map<PicturePath, ImageBitmap> = emptyMap(),
    val picked: ActorId? = null,
    val thrown: List<Roll> = emptyList(),
    val cues: List<Cue> = emptyList(),
    val held: Combat? = null,
    val playing: Int? = null,
    val sighted: List<Combat.Fighter.Kind> = emptyList(),
    val chapter: ChapterOpening? = null,
    val mapped: Boolean = false,
    val fromTheBook: List<String> = emptyList(),
    val pin: Scene.Id? = null,
) {
    /** The pin chosen on the journal's map, while the page's map has it. */
    val pinned: AdventureMap.Pin? get() = pin?.let { scene -> page?.map?.pins?.firstOrNull { it.scene == scene } }

    /** The fighter picked on the board, while the fight on the page has it. */
    val pickedFighter: Combat.Fighter? get() = picked?.let { id -> page?.combat?.fighters?.firstOrNull { it.id == id } }

    /** While a fighter is picked, the page's choices aimed at it, each in its group, groups left with none left out; else none. */
    val aimed: List<ChoiceGroup>?
        get() = pickedFighter?.let { fighter ->
            page?.choices.orEmpty().mapNotNull { group ->
                group.choices.filter { it.option in fighter.aimedAt }.takeIf { it.isNotEmpty() }?.let { ChoiceGroup(group.title, it, group.note) }
            }
        }

    /** The choice that ends the player's turn, as the fight on the page marks it, pinned at the foot of the actions apart from the rest. */
    val endTurn: ChoiceGroup.Choice? get() = page?.let { shown -> shown.combat?.endTurn?.let(shown::choiceOf) }

    /** The choices listed: those aimed at the fighter picked, else every one of the page, but for the turn's end pinned apart; groups left with none left out. */
    val listed: List<ChoiceGroup>
        get() = (aimed ?: page?.choices.orEmpty()).mapNotNull { group ->
            group.choices.filter { it != endTurn }.takeIf { it.isNotEmpty() }?.let { ChoiceGroup(group.title, it, group.note) }
        }

    /**
     * The choices the number keys pick, in the order drawn: those aimed at the fighter picked, else every one the page
     * numbers; the turn's end, pinned at the foot, numbered last among them.
     */
    val numbered: List<ChoiceGroup.Choice>
        get() {
            val drawn = aimed?.flatMap { it.choices } ?: page?.numbered.orEmpty()
            val pinned = listOfNotNull(endTurn?.takeIf { it in drawn })
            return drawn - pinned.toSet() + pinned
        }

    /** The number key that picks the turn's end, where it is among the choices numbered. */
    val endTurnKey: Int? get() = endTurn?.let { numbered.indexOf(it) + 1 }?.takeIf { it > 0 }

    /** The place of the cue the board stands at: none while the cues wait for the player's own dice or none has begun. */
    private val standingAt: Int get() = playing.takeIf { thrown.isEmpty() } ?: NONE_PLAYED

    /** The fighter whose turn the head of the fight's actions tells: the one acting on the board as it stands while the cues play. */
    val acting: Combat.Fighter?
        get() = page?.combat?.let { fight -> standing(held, fight, cues, standingAt).firstOrNull { it.acting } }

    /** What the turn told at the head of the fight's actions has left, as the board stands while the cues play. */
    val turnLeft: Combat.Turn? get() = page?.combat?.let { fight -> turnStanding(held, fight, cues, standingAt) }

    /**
     * What the decision waited on asks, over its choices, where the page shows it; held back while the board plays what
     * the last answer brought about, so it never tells of the fight ahead of the board.
     */
    val prompt: String? get() = page?.prompt?.takeIf { cues.isEmpty() }

    /** The page shown, once the run is under way or has ended. */
    val page: Page?
        get() = when (run) {
            Run.Opening, is Run.Refused -> null
            is Run.Playing -> run.page
        }

    /** Whether the story goes on: a page is shown and it has not ended. */
    val underWay: Boolean get() = page?.let { it.closing == null } == true

    /** Whether leaving now would lose where the story stands: it goes on and is not kept in a save. */
    val unkept: Boolean get() = underWay && !kept

    /** Whether a question is put to the player over the page, as against a drawer, the camp or nothing being open. */
    val asking: Boolean
        get() = when (open) {
            null, Open.Party, Open.Journal, Open.FromTheBook, Open.Camp, Open.Menu, Open.More, is Open.Details -> false
            Open.Leaving, Open.Restarting, is Open.EndingEarly -> true
        }

    /**
     * Whether a press giving [option] is taken with what is open over the page: anything with nothing open, and with a
     * pick's details open only that pick, which puts them away; nothing while anything else is open.
     */
    fun takes(option: Option.Id): Boolean = when (val open = open) {
        null -> true
        is Open.Details -> open.choice.option == option
        Open.Party, Open.Journal, Open.FromTheBook, Open.Camp, Open.Menu, Open.More, Open.Leaving, Open.Restarting, is Open.EndingEarly -> false
    }

    /** Whether the journal has a clue to mark as new: one found since its leads were last looked at. */
    val newLeads: Boolean get() = page?.leads.orEmpty().any { lead -> lead.clues.any(::isNew) }

    /** Whether [clue] is marked as new: it was found since the journal's leads were last looked at. */
    fun isNew(clue: Lead.Clue): Boolean = clue.step >= leadsSeen

    /** Where the run stands. */
    sealed interface Run {
        /** The run is being started. */
        data object Opening : Run

        /**
         * The run cannot be begun, or the save taken up again, for what [notice] tells the player; Try again is offered
         * only where trying again [retries] could work, never for a save the game read and refused or no longer has.
         */
        data class Refused(val notice: Notice, val retries: Boolean = true) : Run

        /** The run is under way, or has ended, at [page]. */
        data class Playing(val page: Page) : Run
    }

    /** What is open over the page, which takes no choice while it is. */
    sealed interface Open {
        /** The party's sheets, in their drawer. */
        data object Party : Open

        /** The journal, in its drawer, at the screen's [tab]. */
        data object Journal : Open

        /** What the scene's books mark to be read aloud ([fromTheBook]), in its drawer. */
        data object FromTheBook : Open

        /** The camp, the bar's Rest pressed: the rests the scene offers, or why it offers none. */
        data object Camp : Open

        /** The bar's Menu: taking back the last choice, starting again, leaving, and the game's own settings. */
        data object Menu : Open

        /** The phone's More: what the wider bar has that the phone's bars leave out, resting and saving. */
        data object More : Open

        /** The question whether to leave the adventure for the menu. */
        data object Leaving : Open

        /** The question whether to start the adventure again from its beginning. */
        data object Restarting : Open

        /** The question whether to take [choice], which ends the adventure while another choice carries it on. */
        data class EndingEarly(val choice: ChoiceGroup.Choice) : Open

        /**
         * The details of [choice], a pick of making a hero, in their drawer. They open only while nothing else is open
         * over the page, so never over the journal, the party's sheets or a question. While they are open, that pick
         * alone is given, pressed on its own card beside them on a desktop, which answers it and puts them away; the
         * next session shown puts them away too.
         */
        data class Details(val choice: Creation.Choice) : Open
    }

    /** A tab of the journal: the story told since the run began, the rolls made, or the leads found. */
    enum class JournalTab(val label: String) {
        /** Every line told since the run began. */
        Story("Story"),

        /** The rolls of the dice, the newest answer's first. */
        Rolls("Rolls"),

        /** The clues found, those of one secret together. */
        Leads("Leads"),

        /** The adventure's map, its scenes pinned on it; only for an adventure that draws one. */
        Map("Map"),
    }

    /**
     * What came of the player's last save, of an autosave that failed, of a choice taken back, of a press that failed,
     * or of a save taken up under plugins changed since it was kept.
     */
    sealed interface Note {
        /** The run is saved. */
        data object Saved : Note

        /** The run could not be saved, for what [why] tells the player. */
        data class NotSaved(val why: String) : Note

        /** The run could not be kept after the last answer, for what [why] tells the player. */
        data class AutosaveFailed(val why: String) : Note

        /** The last answer was taken back. */
        data object Undone : Note

        /** The last answer traded at a stall, which told what came of it in [said]; told at the stall, not on the page. */
        data class Traded(val said: String) : Note

        /** What the player last asked of the game failed, for what [why] tells whoever can fix it; it may be tried again. */
        data class Failed(val why: String) : Note

        /** The save just taken up was kept under plugins that have changed since, each told in [said]; it plays on. */
        data class Changed(val said: List<String>) : Note
    }
}
