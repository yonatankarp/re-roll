package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.ui.creation.CreationIntents
import com.yonatankarp.reroll.ui.frame.BarIntents
import com.yonatankarp.reroll.ui.moment.ShopTab

/** What the player does on the game screen and its bar, sent up from what it draws to whatever holds its state. */
interface PlayIntents : CreationIntents, BarIntents {
    /** Takes [choice], by a press, a tap or its number key. */
    fun choose(choice: ChoiceGroup.Choice)

    /** Takes [spot], a square of the fight's board, by a click, a second tap or the hero's token dropped on it: each of its answers in turn. */
    fun walk(spot: Combat.Board.Spot)

    /**
     * Picks [fighter] on the fight's board, narrowing the choices to those aimed at it, or puts the pick away where it is
     * none. A fighter with nothing aimed at it and nothing to say why is not picked.
     */
    fun pickFighter(fighter: ActorId?)

    /** Puts away the dice thrown for the last answer, as they come to rest or are skipped. */
    fun putAwayTheDice()

    /** Puts away the cues of the last answer, as they finish playing or are skipped. */
    fun putAwayTheCues()

    /** The board begins the cue at [place] among the screen's cues, so it is heard as it is seen, once however often it begins. */
    fun beginCue(place: Int)

    /** Puts away the plate of the foes first seen. */
    fun putAwayTheSight()

    /** Closes a chapter's title page. */
    fun putAwayTheChapter() = Unit

    /** Opens what the scene's books mark to be read aloud, in its drawer, or puts it away when it is open. */
    fun toggleFromTheBook() = Unit

    /** Takes the choice asked about, ending the adventure there. */
    fun endHere()

    /**
     * Starts the adventure again with the same settings, a new run from a new seed, once it has ended; or tries again
     * to begin a run that could not be begun.
     */
    fun playAgain()

    /** Shows the journal's [tab]. */
    fun showTab(tab: PlayScreen.JournalTab)

    /** Chooses the pin of [scene] on the journal's map, or puts it away when it is the one chosen. */
    fun pickPin(scene: Scene.Id)

    /** Starts the adventure again, as asked, with the same settings from a new seed. */
    fun startAgain()

    /** Shows the sheet of [actor] in the party's drawer. */
    fun showSheet(actor: ActorId)

    /** Shows the merchant's wares on [tab], to buy or to sell. */
    fun showWares(tab: ShopTab)

    /** Gives [answer], a row's of a sheet, such as stowing the item it is, to the decision waited on. */
    fun giveAnswer(answer: Sheet.Answer)

    /** Takes [rest], one the camp offers, by a press or its number key. */
    fun takeRest(rest: ChoiceGroup.Choice)
}
