package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Rest
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.Telling
import com.yonatankarp.reroll.run.turn.Pending

/**
 * What one rule system, typed by its classes, shows of its runs, worked out by its own rules so whoever draws it
 * reckons nothing: the words for what happened, the decision's options gathered for the page, the party's sheets,
 * and what a decision is drawn as beside or in place of its options, with the moment the last answer brought about
 * ([moment]) and the fight as its board answers the decision waited on ([combat]). A system that shows none of these,
 * rolls nothing worth listing, draws no fight, tells no clue found or counts no moments for an ending's tally, leaves
 * those members as they are, answering none.
 */
interface SystemView<S : SystemState, F : SystemFrame, R : Resume<F>, V : SystemEvent> {
    /**
     * The words for [occurrence], an event every system shares or one of the system's own, read against its state
     * [before] it happened, so whoever it took away still has a name; none when the player is told nothing of it.
     */
    fun line(occurrence: Occurrence<V>, before: S): String?

    /** The picture the line for [occurrence] wears, read against its state [before] it; none for a system that draws none. */
    fun icon(occurrence: Occurrence<V>, before: S): Icon? = null

    /** The round of the fight going on at [state], counted from 1; none outside a fight or for a system with no rounds. */
    fun round(state: S): Int? = null

    /** The options of [pending], of the story or of the system, gathered under headings in the order they are drawn, at [state]. */
    fun choices(pending: Pending<F, R>, state: S): List<ChoiceGroup>

    /**
     * What [pending] asks, in words, at [state], where the rules ask it in words of their own that are not the player's
     * (a creature by its id); none to keep the decision's own prompt.
     */
    fun prompt(pending: Pending<F, R>, state: S): String? = null

    /**
     * The player's sheet first, then the rest of the party's, at [state]; none until the player has a character. A
     * row's answer is given whether or not the decision waited on offers it: the session keeps it where it is offered
     * to the sheet's actor, or where its hint says when it will be.
     */
    fun party(state: S): List<Sheet>

    /** Whether the player's hero is dead at [state], for the title of a defeat. */
    fun playerDied(state: S): Boolean

    /** A moment to show above the options of [pending] at [state], such as treasure just found; none for most. */
    fun card(pending: Pending<F, R>, state: S): Card? = null

    /**
     * A moment the last answer brought about, from what it [said], shown above the options at [state] where [card]
     * shows none, until the next answer: such as a rest taken or a level gained; none for most.
     */
    fun moment(said: List<Telling.Said<S, V>>, state: S): Card? = null

    /**
     * The moment the last answer brought about, from what it [said], as it stands while [pending] waits at [state], shown
     * where [card] shows none: such as a level gained while a pick it asks is still to make; [moment] by default.
     */
    fun moment(said: List<Telling.Said<S, V>>, pending: Pending<F, R>, state: S): Card? = moment(said, state)

    /** The rest offered as [option] at [state], as the camp shows it in full; none for a system that shows rests plainly. */
    fun rest(option: Option.Id, state: S): Rest? = null

    /** The merchant's stall [pending] is drawn as at [state], in place of its options; none for any other decision. */
    fun shop(pending: Pending<F, R>, state: S): Shop? = null

    /** The step of making or levelling up a character [pending] is drawn as at [state], in place of its options; none for any other. */
    fun creation(pending: Pending<F, R>, state: S): Creation? = null

    /**
     * The fight going on at [state], its turn order and the board it is fought on, as the board shows it while [pending]
     * is asked, so the board can answer it: the options aimed at each fighter, the squares that answer it and the option
     * that ends the turn; none outside a fight.
     */
    fun combat(pending: Pending<F, R>, state: S): Combat? = null

    /**
     * [event], one of the system's own, as a roll of the dice for the journal, read against the state [before] it; none
     * when it rolled nothing. An event every system shares is never a roll: the dice are the system's.
     */
    fun roll(event: V, before: S): Roll? = null

    /**
     * What [occurrence] tells, one of the system's own events or one every system shares, such as a fighter downed, as a
     * moment of a fight the board plays out, read against the state [before] it; none when the board shows nothing of
     * it, such as a foe the party cannot see.
     */
    fun cue(occurrence: Occurrence<V>, before: S): Cue? = null

    /**
     * What the run's moments since it began add up to, in words for its ending, such as "2 foes defeated": counted
     * from everything the system [said], each read against its state just before. None for a system that counts none.
     */
    fun tally(said: List<Telling.Said<S, V>>): List<String> = emptyList()

    /** The line a clue found is told in, read [text]; none for a system that tells none. */
    fun clue(text: String): String? = null
}
