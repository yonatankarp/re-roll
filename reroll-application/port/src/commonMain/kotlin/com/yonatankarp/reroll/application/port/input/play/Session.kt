package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Lead
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/**
 * A run being played, as whoever plays it sees it: where the story stands, what was told on the way there, and the
 * decision it waits on. Answering gives the next session and leaves this one as it is. Two sessions of the same
 * table that stand in the same place, got there the same way, are equal. Its run is played on only through the use
 * cases ([PlaysTheRun]): a driver reads it.
 */
interface Session {
    /** The adventure the run is of. */
    val adventure: PluginId

    /** What the run was started from. */
    val seed: Seed

    /** What the player put in, in order: the start, then each answer. */
    val inputs: List<Input>

    /** The decision the run waits on, the player's to answer; none once the story has ended. */
    val pending: Decision<*, *>?

    /**
     * What the decision waited on asks, in the words the rule system draws it in, else in its own; none once the story
     * has ended.
     */
    val prompt: String? get() = pending?.prompt

    /** How the story ended, or none while it goes on. */
    val ended: EndReason?

    /** What the scene the story stands in reads as now, empty where it has no text, or none before it has come to one. */
    val scene: String?

    /** The scene the story stands in, or none before it has come to one. */
    val standsIn: Scene.Id?

    /** Every scene the run has entered, once each. */
    val visited: Set<Scene.Id>

    /** Every scene of the adventure, in the order the adventure lists them. */
    val scenes: List<Scene.Id>

    /**
     * The text of each scene the last input led into, in order, as each read the moment it was entered; one that read
     * as nothing is left out.
     */
    val told: List<String>

    /**
     * Every line the last input told, in the order it happened: each scene it led into, as [told] has it, and the
     * rule system's words for what happened on the way. None once the run is taken up again from a save.
     */
    val lines: List<Line>

    /**
     * Every line told since the run began, in the order it happened: the start's, then each answer's, as [lines] gave
     * them. A run taken up again from its save, or played again, tells its whole story again, so it outlives a load.
     */
    val story: List<Line>

    /**
     * The clues the party has found since the run began, those of one secret together as one lead: the lead with the
     * newest clue first, and in each the newest clue first. A clue found twice is there twice.
     */
    val leads: List<Lead>

    /**
     * The options of the decision waited on, gathered under the rule system's headings, but for the scene's [rests] and
     * its [actions]; none once the story has ended.
     */
    val choices: List<ChoiceGroup>

    /**
     * The rests the scene waited on offers apart from its choices, each with its small print, in the order offered, for
     * the player to take at a campfire; none for the rule system's decisions, or where the scene leaves no time to rest.
     */
    val rests: List<ChoiceGroup.Choice> get() = emptyList()

    /**
     * Each of the scene's [rests] as the rule system shows it in full at the camp, by its option: its name, how long it
     * takes, its picture and what it would come to for each of the party; none for a rest it shows plainly.
     */
    val camp: Map<Option.Id, Rest> get() = emptyMap()

    /**
     * The options of the scene waited on that the player takes from a row of a sheet rather than among its choices,
     * such as changing gear, drinking a potion or casting a spell between fights, each in the words the rule system
     * draws it in, in the order offered; none for the rule system's decisions.
     */
    val actions: List<ChoiceGroup.Choice> get() = emptyList()

    /**
     * The player's sheet first, then the rest of the party's, as the rule system shows them. A row keeps its answer
     * where the decision waited on offers it to the sheet's actor, marked offered, or where its hint says when it will
     * be, not offered; any other answer is left off.
     */
    val party: List<Sheet>

    /**
     * A moment the rule system shows above the choices, such as treasure just found, or what the last answer brought
     * about, such as a rest taken or a level gained; none while nothing is waited on.
     */
    val card: Card?

    /** The merchant's stall the decision waited on is drawn as, in place of [choices]; none for any other, or once ended. */
    val shop: Shop?

    /**
     * The step of making or levelling up a character the decision waited on is drawn as, in place of [choices]; none
     * for any other, or once ended.
     */
    val creation: Creation?

    /**
     * The rolls of the dice since the run began, a list for each of [inputs] in turn, each in the order rolled: the
     * start's first, then each answer's, one that rolled nothing an empty list. A run taken up again from its save, or
     * played again, lists them all again.
     */
    val rolls: List<List<Roll>>

    /**
     * The fight going on, as the rule system shows it: the turn order and the board it is fought on; none outside a
     * fight, once the story has ended, or for a system that shows none.
     */
    val combat: Combat? get() = null

    /**
     * What the last input brought about in a fight, as the board plays it out, in the order it happened: the rolls, the
     * blows and the conditions gained. None for a run just begun or taken up again, or for a system that shows none.
     */
    val cues: List<Cue> get() = emptyList()

    /** Whether the player's hero is dead, for the title of a defeat. */
    val playerDied: Boolean

    /**
     * The scene's choices that surely end the adventure while another carries it on, for the player to be asked
     * before taking one: each comes to an ending with no die rolled on the way. None while every choice would end it,
     * or none would, and none for the rule system's decisions.
     */
    val endsEarly: Set<Option.Id>

    /** What answering the scene's decision with [option] would come to, or none for any other decision. */
    @PlaysTheRun
    fun tried(option: Option.Id): Trial? = null

    /** The title of the ending the story came to, or none while it goes on or when it ended otherwise. */
    val ending: String?

    /**
     * What the run's moments since the run began add up to, in the rule system's words, for its ending: "2 foes
     * defeated", "1 level gained", in the system's order. A run taken up again from its save counts them all again.
     * None for a system that counts none, or before anything worth counting.
     */
    val tally: List<String> get() = emptyList()

    /**
     * The credit the content the run is played with asks to be given, plugin by plugin in the order they load: each
     * one's attribution, then a line for each picture or sound it credits. None where the content asks none.
     */
    val credits: List<String> get() = emptyList()

    /** The title page of the chapter the scene the story stands in opens, or none where it opens none. */
    val chapter: ChapterArt? get() = null

    /** The painting of the scene the story stands in, or none when it shows none. */
    val picture: PicturePath?

    /**
     * The title of the scene the story stands in, its own or else its name read as words, for a caption or a window's
     * title; none before it has come to one.
     */
    val sceneTitle: String?

    /**
     * The sections of the books the scene the story stands in links, for the DM who runs it, in the order its content
     * names them; none before it has come to one. Their headings and what they say are the DM's: a player is shown only
     * what each marks to be read aloud.
     */
    val sections: List<BookSection> get() = emptyList()

    /**
     * The sound heard behind the scene the story stands in, as it reads now: the one the scene names, or else the one
     * its words suggest, or else that of the scene that led to it; quiet before it has come to one.
     */
    val ambience: Ambience

    /**
     * Where the recorded reading of the scene as it reads now would be, or none before it has come to one or
     * where it reads as nothing; an adventure need not have recorded it, so the file may not be there.
     */
    val reading: SoundPath?

    /**
     * Whether the last answer can be taken back: the run has one, and either its settings forgive a choice, or both
     * what it answered and what waits now are steps that can be gone back over, as making a character is. A session
     * that keeps no answers to go back over takes none back.
     */
    val undoable: Boolean get() = false

    /** Whether the run's settings allow no choice to be taken back, so that nothing offers to but over steps gone back over. */
    val unforgiving: Boolean get() = false

    /**
     * The run as it stood before the last answer, its dice as they were, so the same answer rolls the same again, and
     * telling again what the input before it told; or why the answer cannot be taken back.
     */
    @PlaysTheRun
    fun undone(): Undone = Undone.Refused(Undone.Reason.NothingToUndo)

    /** The decision waiting answered with [option]: the session it carries the run on to, or why it was refused. */
    @PlaysTheRun
    fun answer(option: Option.Id): Answered

    /**
     * The answer the rule system's tactics suggest to the decision waiting, drawing on [dice], which are the asker's;
     * null where they suggest none. The session and its run stay as they were.
     */
    @PlaysTheRun
    fun suggested(dice: Dice): Option.Id?

    /** The session its seed and inputs play to when played again from the start, or the answer refused on the way. */
    @PlaysTheRun
    fun replayed(): Replayed

    /** The run as it stands, written to be taken up again: what happened in it, so it is never rolled again. */
    @PlaysTheRun
    fun saved(): SavedText
}
