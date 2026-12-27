package com.yonatankarp.reroll.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.input.library.LibraryBook
import com.yonatankarp.reroll.application.port.input.library.RulingText
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.application.usecase.ListAdventuresService
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.ui.board.BOARD
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.fixtures.APACHE_LICENCE
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.Bookcase
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.OMENS
import com.yonatankarp.reroll.ui.fixtures.ON_PRONE
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.PACE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PRONE
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.SRD
import com.yonatankarp.reroll.ui.fixtures.SRD_SECTIONS
import com.yonatankarp.reroll.ui.fixtures.SRD_TITLE
import com.yonatankarp.reroll.ui.fixtures.Stop
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.Walk
import com.yonatankarp.reroll.ui.fixtures.aHomebrewBook
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.aWalkWhileShieldIsAsked
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.longer
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.openAbout
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.fixtures.textsThatDoNotFit
import com.yonatankarp.reroll.ui.fixtures.theLibrary
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.theSrd
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.library.Library
import com.yonatankarp.reroll.ui.library.LibraryScreen
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.preferences.Preferences
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.shelf.STORE
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Every screen the game shows, drawn with names, labels and details as long as the mocks' stress list makes them
// (no-slop slice 0), on a desktop and a phone, at the regular and the largest text: no text is cut off, runs out of its
// box or the window, or lies over another ([textsThatDoNotFit]).
@OptIn(ExperimentalTestApi::class)
class FitTest {
    @Test fun `the shelf fits on a desktop`() = fits(At.Desktop, LONG_CARDS.first().title) { game(it) }

    @Test fun `the shelf fits on a desktop at the largest text`() = fits(At.DesktopLargest, LONG_CARDS.first().title) { game(it) }

    @Test fun `the shelf fits on a phone`() = fits(At.Phone, LONG_CARDS.first().title) { game(it) }

    @Test fun `the shelf fits on a phone at the largest text`() = fits(At.PhoneLargest, LONG_CARDS.first().title) { game(it) }

    @Test fun `a new games setup fits on a desktop`() = fits(At.Desktop, BEGIN) { setup(it) }

    @Test fun `a new games setup fits on a desktop at the largest text`() = fits(At.DesktopLargest, BEGIN) { setup(it) }

    @Test fun `a new games setup fits on a phone`() = fits(At.Phone, BEGIN) { setup(it) }

    @Test fun `a new games setup fits on a phone at the largest text`() = fits(At.PhoneLargest, BEGIN) { setup(it) }

    @Test fun `the ways in fit on a desktop`() = fits(At.Desktop, WAYS_IN) { making(it, "creation-ways-in") }

    @Test fun `the ways in fit on a desktop at the largest text`() = fits(At.DesktopLargest, WAYS_IN) { making(it, "creation-ways-in") }

    @Test fun `the ways in fit on a phone`() = fits(At.Phone, WAYS_IN) { making(it, "creation-ways-in") }

    @Test fun `the ways in fit on a phone at the largest text`() = fits(At.PhoneLargest, WAYS_IN) { making(it, "creation-ways-in") }

    @Test fun `the ready heroes cards fit on a desktop`() = fits(At.Desktop, READY_HERO) { readyHeroes(it) }

    @Test fun `the ready heroes cards fit on a desktop at the largest text`() = fits(At.DesktopLargest, READY_HERO) { readyHeroes(it) }

    @Test fun `the ready heroes cards fit on a phone`() = fits(At.Phone, READY_HERO) { readyHeroes(it) }

    @Test fun `the ready heroes cards fit on a phone at the largest text`() = fits(At.PhoneLargest, READY_HERO) { readyHeroes(it) }

    @Test fun `the species pick cards fit on a desktop`() = fits(At.Desktop, SPECIES) { making(it, "creation-species") }

    @Test fun `the species pick cards fit on a desktop at the largest text`() = fits(At.DesktopLargest, SPECIES) { making(it, "creation-species") }

    @Test fun `the species pick cards fit on a phone`() = fits(At.Phone, SPECIES) { making(it, "creation-species") }

    @Test fun `the species pick cards fit on a phone at the largest text`() = fits(At.PhoneLargest, SPECIES) { making(it, "creation-species") }

    @Test fun `the hero card fits on a desktop`() = fits(At.Desktop, REVIEW) { making(it, "creation-review") }

    @Test fun `the hero card fits on a desktop at the largest text`() = fits(At.DesktopLargest, REVIEW) { making(it, "creation-review") }

    @Test fun `the hero card fits on a phone`() = fits(At.Phone, REVIEW) { making(it, "creation-review") }

    @Test fun `the hero card fits on a phone at the largest text`() = fits(At.PhoneLargest, REVIEW) { making(it, "creation-review") }

    @Test fun `a story page with its choices fits on a desktop`() = fits(At.Desktop, LONG_TAIL.drop(2)) { play(it, theStory()) }

    @Test fun `a story page with its choices fits on a desktop at the largest text`() = fits(At.DesktopLargest, LONG_TAIL.drop(2)) { play(it, theStory()) }

    @Test fun `a story page with its choices fits on a phone`() = fits(At.Phone, LONG_TAIL.drop(2)) { play(it, theStory()) }

    @Test fun `a story page with its choices fits on a phone at the largest text`() = fits(At.PhoneLargest, LONG_TAIL.drop(2)) { play(it, theStory()) }

    @Test fun `the fights dm screen and spells fit on a desktop`() = fits(At.Desktop, THROW) { play(it, theFight()) }

    @Test fun `the fights dm screen and spells fit on a desktop at the largest text`() = fits(At.DesktopLargest, THROW) { play(it, theFight()) }

    @Test fun `the fights dm screen and spells fit on a phone`() = fits(At.Phone, THROW) { play(it, theFight()) }

    @Test fun `the fights dm screen and spells fit on a phone at the largest text`() = fits(At.PhoneLargest, THROW) { play(it, theFight()) }

    @Test fun `a slip on the board fits on a desktop`() = fits(At.Desktop, FEET) { slip(it) }

    @Test fun `a slip on the board fits on a desktop at the largest text`() = fits(At.DesktopLargest, FEET) { slip(it) }

    @Test fun `a slip on the board fits on a phone`() = fits(At.Phone, FEET) { slip(it) }

    @Test fun `a slip on the board fits on a phone at the largest text`() = fits(At.PhoneLargest, FEET) { slip(it) }

    @Test fun `the reaction prompt fits on a desktop`() = fits(At.Desktop, CAST_SHIELD) { play(it, theReaction()) }

    @Test fun `the reaction prompt fits on a desktop at the largest text`() = fits(At.DesktopLargest, CAST_SHIELD) { play(it, theReaction()) }

    @Test fun `the reaction prompt fits on a phone`() = fits(At.Phone, CAST_SHIELD) { play(it, theReaction()) }

    @Test fun `the reaction prompt fits on a phone at the largest text`() = fits(At.PhoneLargest, CAST_SHIELD) { play(it, theReaction()) }

    @Test fun `the journals story fits on a desktop`() = fits(At.Desktop, GRUBNAK) { play(it, theJournal(PlayScreen.JournalTab.Story)) }

    @Test fun `the journals story fits on a desktop at the largest text`() = fits(At.DesktopLargest, GRUBNAK) { play(it, theJournal(PlayScreen.JournalTab.Story)) }

    @Test fun `the journals story fits on a phone`() = fits(At.Phone, GRUBNAK) { play(it, theJournal(PlayScreen.JournalTab.Story)) }

    @Test fun `the journals story fits on a phone at the largest text`() = fits(At.PhoneLargest, GRUBNAK) { play(it, theJournal(PlayScreen.JournalTab.Story)) }

    @Test fun `the journals rolls fit on a desktop`() = fits(At.Desktop, VERSUS) { play(it, theJournal(PlayScreen.JournalTab.Rolls)) }

    @Test fun `the journals rolls fit on a desktop at the largest text`() = fits(At.DesktopLargest, VERSUS) { play(it, theJournal(PlayScreen.JournalTab.Rolls)) }

    @Test fun `the journals rolls fit on a phone`() = fits(At.Phone, VERSUS) { play(it, theJournal(PlayScreen.JournalTab.Rolls)) }

    @Test fun `the journals rolls fit on a phone at the largest text`() = fits(At.PhoneLargest, VERSUS) { play(it, theJournal(PlayScreen.JournalTab.Rolls)) }

    @Test fun `the journals leads fit on a desktop`() = fits(At.Desktop, FLETCHED) { play(it, theJournal(PlayScreen.JournalTab.Leads)) }

    @Test fun `the journals leads fit on a desktop at the largest text`() = fits(At.DesktopLargest, FLETCHED) { play(it, theJournal(PlayScreen.JournalTab.Leads)) }

    @Test fun `the journals leads fit on a phone`() = fits(At.Phone, FLETCHED) { play(it, theJournal(PlayScreen.JournalTab.Leads)) }

    @Test fun `the journals leads fit on a phone at the largest text`() = fits(At.PhoneLargest, FLETCHED) { play(it, theJournal(PlayScreen.JournalTab.Leads)) }

    @Test fun `a heros sheet fits on a desktop`() = fits(At.Desktop, HIT_POINTS) { play(it, theSheet()) }

    @Test fun `a heros sheet fits on a desktop at the largest text`() = fits(At.DesktopLargest, HIT_POINTS) { play(it, theSheet()) }

    @Test fun `a heros sheet fits on a phone`() = fits(At.Phone, HIT_POINTS) { play(it, theSheet()) }

    @Test fun `a heros sheet fits on a phone at the largest text`() = fits(At.PhoneLargest, HIT_POINTS) { play(it, theSheet()) }

    @Test fun `the saves fit on a desktop`() = fits(At.Desktop, SAVED_HERO) { saves(it) }

    @Test fun `the saves fit on a desktop at the largest text`() = fits(At.DesktopLargest, SAVED_HERO) { saves(it) }

    @Test fun `the saves fit on a phone`() = fits(At.Phone, SAVED_HERO) { saves(it) }

    @Test fun `the saves fit on a phone at the largest text`() = fits(At.PhoneLargest, SAVED_HERO) { saves(it) }

    @Test fun `the store fits on a desktop`() = fits(At.Desktop, LONG_PACKAGE) { store(it) }

    @Test fun `the store fits on a desktop at the largest text`() = fits(At.DesktopLargest, LONG_PACKAGE) { store(it) }

    @Test fun `the store fits on a phone`() = fits(At.Phone, LONG_PACKAGE) { store(it) }

    @Test fun `the store fits on a phone at the largest text`() = fits(At.PhoneLargest, LONG_PACKAGE) { store(it) }

    @Test fun `a stall fits on a desktop`() = fits(At.Desktop, POTION) { play(it, theStall()) }

    @Test fun `a stall fits on a desktop at the largest text`() = fits(At.DesktopLargest, POTION) { play(it, theStall()) }

    @Test fun `a stall fits on a phone`() = fits(At.Phone, POTION) { play(it, theStall()) }

    @Test fun `a stall fits on a phone at the largest text`() = fits(At.PhoneLargest, POTION) { play(it, theStall()) }

    @Test fun `the library fits on a desktop`() = fits(At.Desktop, PRONE_SAID) { library(it) }

    @Test fun `the library fits on a desktop at the largest text`() = fits(At.DesktopLargest, PRONE_SAID) { library(it) }

    @Test fun `the library fits on a phone`() = fits(At.Phone, PRONE_SAID) { library(it) }

    @Test fun `the library fits on a phone at the largest text`() = fits(At.PhoneLargest, PRONE_SAID) { library(it) }

    @Test fun `the menus drawer fits on a desktop`() = fits(At.Desktop, LOAD_A_GAME) { play(it, theStory().copy(open = PlayScreen.Open.Menu)) }

    @Test fun `the menus drawer fits on a desktop at the largest text`() = fits(At.DesktopLargest, LOAD_A_GAME) { play(it, theStory().copy(open = PlayScreen.Open.Menu)) }

    @Test fun `the menus drawer fits on a phone`() = fits(At.Phone, LOAD_A_GAME) { play(it, theStory().copy(open = PlayScreen.Open.Menu)) }

    @Test fun `the menus drawer fits on a phone at the largest text`() = fits(At.PhoneLargest, LOAD_A_GAME) { play(it, theStory().copy(open = PlayScreen.Open.Menu)) }

    @Test fun `about in its drawer fits on a desktop`() = fits(At.Desktop, APACHE_LICENCE) { about(it) }

    @Test fun `about in its drawer fits on a desktop at the largest text`() = fits(At.DesktopLargest, APACHE_LICENCE) { about(it) }

    @Test fun `about in its drawer fits on a phone`() = fits(At.Phone, APACHE_LICENCE) { about(it) }

    @Test fun `about in its drawer fits on a phone at the largest text`() = fits(At.PhoneLargest, APACHE_LICENCE) { about(it) }

    @Test fun `the camps rests fit on a desktop`() = fits(At.Desktop, SHORT_REST) { play(it, theCamp()) }

    @Test fun `the camps rests fit on a desktop at the largest text`() = fits(At.DesktopLargest, SHORT_REST) { play(it, theCamp()) }

    @Test fun `the camps rests fit on a phone`() = fits(At.Phone, SHORT_REST) { play(it, theCamp()) }

    @Test fun `the camps rests fit on a phone at the largest text`() = fits(At.PhoneLargest, SHORT_REST) { play(it, theCamp()) }

    @Test fun `a level up fits on a desktop`() = fits(At.Desktop, LEVEL_UP) { making(it, "level-up-spell") }

    @Test fun `a level up fits on a desktop at the largest text`() = fits(At.DesktopLargest, LEVEL_UP) { making(it, "level-up-spell") }

    @Test fun `a level up fits on a phone`() = fits(At.Phone, LEVEL_UP) { making(it, "level-up-spell") }

    @Test fun `a level up fits on a phone at the largest text`() = fits(At.PhoneLargest, LEVEL_UP) { making(it, "level-up-spell") }

    // The level's picks scroll under the story, which the fit check cannot see into: their heading must start their first view whole.
    @Test fun `a level's heading is whole in its picks' first view on a desktop`() = headingWhole(At.Desktop)

    @Test fun `a level's heading is whole in its picks' first view on a desktop at the largest text`() = headingWhole(At.DesktopLargest)

    @Test fun `a level's heading is whole in its picks' first view on a phone at the largest text`() = headingWhole(At.PhoneLargest)

    @Test fun `a level's heading is whole in its picks' first view on a phone`() = headingWhole(At.Phone)

    // A small scroll at the start hides only what is above the heading, such as the prompt at 175%: the picks' first view
    // must start at their top, nothing scrolled past.
    @Test fun `a level's picks open at their top on a desktop`() = picksOpenAtTheirTop(At.Desktop)

    @Test fun `a level's picks open at their top on a desktop at the largest text`() = picksOpenAtTheirTop(At.DesktopLargest)

    @Test fun `a level's picks open at their top on a phone`() = picksOpenAtTheirTop(At.Phone)

    @Test fun `a level's picks open at their top on a phone at the largest text`() = picksOpenAtTheirTop(At.PhoneLargest)

    /** A window of a desktop or a phone, its text at one of the game's sizes. */
    enum class At(val width: WidthClass, val size: TextSize) {
        Desktop(WidthClass.Desktop, TextSize.Regular),
        DesktopLargest(WidthClass.Desktop, TextSize.Largest),
        Phone(WidthClass.Phone, TextSize.Regular),
        PhoneLargest(WidthClass.Phone, TextSize.Largest),
    }

    /** The screen [shown] draws in the window [at] gives, settled, which [shows] the words given: no text of it fails to fit. */
    private fun fits(at: At, shows: String, shown: ComposeUiTest.(At) -> Unit) {
        val test: ComposeUiTest.() -> Unit = {
            // Given
            shown(at)
            settled()
            assertTrue(onAllNodesWithText(shows, substring = true).fetchSemanticsNodes().isNotEmpty(), "the screen shows $shows")
            val expected = emptyList<String>()

            // When
            val actual = textsThatDoNotFit()

            // Then
            assertEquals(expected, actual, "at $at")
        }
        if (at.width == WidthClass.Phone) onAPhone(test) else inADesktopWindow(test)
    }

    /** The level up drawn [at] and settled, nothing scrolled: the level's heading lies whole inside what scrolls it. */
    private fun headingWhole(at: At) {
        val test: ComposeUiTest.() -> Unit = {
            // Given
            making(at, "level-up-spell")
            settled()
            val heading = onNode(isHeading() and hasText(LEVEL_UP, substring = true)).fetchSemanticsNode()
            val scroll = generateSequence(heading.parent) { it.parent }.first { SemanticsProperties.VerticalScrollAxisRange in it.config }
            val expected = true

            // When
            val actual = heading.boundsInRoot.top >= scroll.boundsInRoot.top && heading.boundsInRoot.bottom <= scroll.boundsInRoot.bottom

            // Then
            assertEquals(expected, actual, "at $at, the heading at ${heading.boundsInRoot} in the scroll at ${scroll.boundsInRoot}")
        }
        if (at.width == WidthClass.Phone) onAPhone(test) else inADesktopWindow(test)
    }

    /**
     * The level up drawn [at] and settled: what scrolls the level's heading is scrolled not at all, and the first thing in
     * it starts at its top.
     */
    private fun picksOpenAtTheirTop(at: At) {
        val test: ComposeUiTest.() -> Unit = {
            // Given
            making(at, "level-up-spell")
            settled()
            val heading = onNode(isHeading() and hasText(LEVEL_UP, substring = true)).fetchSemanticsNode()
            val scroll = generateSequence(heading.parent) { it.parent }.first { SemanticsProperties.VerticalScrollAxisRange in it.config }
            val expected = listOf(0f, scroll.boundsInRoot.top)

            // When
            val actual = listOf(scroll.config[SemanticsProperties.VerticalScrollAxisRange].value(), scroll.children.first().boundsInRoot.top)

            // Then
            assertEquals(expected, actual, "at $at, the scroll at ${scroll.boundsInRoot}, its first child at ${scroll.children.first().boundsInRoot}")
        }
        if (at.width == WidthClass.Phone) onAPhone(test) else inADesktopWindow(test)
    }

    /** The whole game from its shelf of long titles, its text at [at]'s size as the game's own setting sets it. */
    private fun ComposeUiTest.game(at: At, chest: Chest = Chest()) = setContent {
        TheGame(
            ListAdventuresService(Bookcase(LONG_CARDS)), theSettings(PACE, OMENS), chest = remember { chest },
            preferences = Preferences(textSize = at.size),
        )
    }

    private fun ComposeUiTest.setup(at: At) {
        game(at)
        press(LONG_CARDS.first().title, BEGIN)
    }

    private fun ComposeUiTest.saves(at: At) {
        game(
            at,
            Chest().apply {
                keep(aWalkOnTheOldRoad(at = "fight"), "at the ambush in the pines of the Northern Wood", hero = longer("Corin Vale, Human Wizard · 9 of 12 Hit points"))
                keep(aWalkOnTheOldRoad(), "autosave", SaveCard.Kind.Autosave, hero = longer("Bram, Dwarf Cleric of the Northern Wood · 12 of 12 Hit points"))
            },
        )
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText("autosave", substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.store(at: At) {
        setContent {
            TheGame(
                ListAdventuresService(Bookcase(LONG_CARDS)), content = ContentCases(Opener(), Cupboard(ZipInstalled.NonePicked)),
                store = remember { Storeroom(LONG_STORE) }.cases, preferences = Preferences(textSize = at.size),
            )
        }
        press(STORE, TALES.value)
        // A phone lists the stores alone, a desktop opens the first beside them.
        if (at.width == WidthClass.Phone) press(TALES.value, LONG_PACKAGE)
    }

    // The shelf under the drawer has the shipped adventures' titles, as the shelf's own test stresses it.
    private fun ComposeUiTest.about(at: At) {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), preferences = Preferences(textSize = at.size)) }
        settled()
        openAbout()
    }

    private fun ComposeUiTest.library(at: At) = setContent {
        AtTextSize(at.size) {
            BookTheme {
                val reading = LibraryScreen.Reading(SRD, SRD_TITLE, PRONE, listOf(ON_PRONE), SectionText.Readable(SRD_SECTIONS.getValue("$SRD/${PRONE.file}")))
                val books = listOf(theSrd(), aHomebrewBook().let { LibraryBook(it.id, LONG_BOOK, it.licence, it.sections) })
                Library(LibraryScreen.Listed(books, emptyList(), query = "prone", reading = reading), at.width, {}, {}, {}, {}, { RulingText.Unreadable }, {})
            }
        }
    }

    /** The game screen drawing [screen] at [at]'s width and text size. */
    private fun ComposeUiTest.play(at: At, screen: PlayScreen) = setContent { AtTextSize(at.size) { aPlay(screen, at.width) } }

    /** Making a hero, or a level gained, at the moment recorded as [recorded], its names long, as [making] opens it. */
    private fun ComposeUiTest.making(at: At, recorded: String, making: Making = Making.AllWaysIn) {
        val creation = RecordedView.of(recorded, stressed = true).creation
        play(at, theOldRoadOn(Page.of(aWalkOnTheOldRoad().copy(creation = creation))).copy(making = making))
    }

    private fun ComposeUiTest.readyHeroes(at: At) {
        val door = RecordedView.of("creation-ways-in", stressed = true).creation.doors.first { it.choices.isNotEmpty() }
        making(at, "creation-ways-in", Making.Through(door))
    }

    /** The mouse resting on, or a tap on, the square the wizard may walk to, whose slip tells the way's cost. */
    private fun ComposeUiTest.slip(at: At) {
        play(at, theFight())
        settled()
        if (at.width == WidthClass.Phone) {
            onNodeWithTag(BOARD).performTouchInput { click(center + Offset(2 * Battle.leastSquare.toPx(), -2 * Battle.leastSquare.toPx())) }
        } else {
            val size = onNodeWithTag(BOARD).fetchSemanticsNode().size
            val side = minOf(size.width.toFloat() / ROAD_COLUMNS, size.height.toFloat() / ROAD_ROWS)
            val corner = Offset((size.width - side * ROAD_COLUMNS) / 2, (size.height - side * ROAD_ROWS) / 2)
            onNodeWithTag(BOARD).performMouseInput { moveTo(corner + Offset((PINES.x + 0.5f) * side, (PINES.y + 0.5f) * side)) }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.press(label: String, then: String) {
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        // At the largest text a button may lie below the fold of what scrolls it.
        onNodeWithText(label).apply { if (fetchSemanticsNode().hasScrollingAncestor) performScrollTo() }.performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(then, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private val SemanticsNode.hasScrollingAncestor: Boolean
        get() = generateSequence(parent) { it.parent }.any { SemanticsProperties.VerticalScrollAxisRange in it.config }

    private companion object {
        /** The road's story with each choice's words run long. */
        fun theStory(): PlayScreen {
            val road = aWalkOnTheOldRoad()
            val stops = road.stops.mapValues { (_, stop) ->
                stop.copy(choices = stop.choices.map { group -> ChoiceGroup(group.title, group.choices.map { it.copy(label = "${it.label}$LONG_TAIL") }) })
            }
            return theOldRoadOn(Page.of(road.copy(stops = stops)))
        }

        /** The wizard's first turn in the fight with every name long, the party's sheets as long. */
        fun theFight(recorded: String = "combat-first-turn"): PlayScreen = theOldRoadOn(Page.of(aFight(recorded)))

        fun aFight(recorded: String = "combat-first-turn"): Walk =
            aWalkInTheFight(view = RecordedView.of(recorded, stressed = true)).copy(sheets = RecordedView.of("sheet-in-a-fight", stressed = true).party)

        fun theReaction(): PlayScreen = theOldRoadOn(
            Page.of(aWalkWhileShieldIsAsked(prompt = longer("The Goblin Chief's scimitar would hit Corin. Cast Shield?"), heading = longer("Corin's reaction"))),
        )

        fun theJournal(tab: PlayScreen.JournalTab): PlayScreen {
            val walk = aWalkIntoTheFight().let {
                it.copy(
                    past = List(LINES) { Line(Line.Kind.Scene, longer("Corin and Bram follow Tobin past the Goblin Chief's camp.")) },
                    rolls = RecordedView.of("rolls", stressed = true).rolls,
                )
            }
            return theOldRoadOn(Page.of(walk), open = PlayScreen.Open.Journal).copy(tab = tab)
        }

        fun theSheet(): PlayScreen {
            val party = RecordedView.of("sheet-in-a-fight", stressed = true).party
            return theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = party)), open = PlayScreen.Open.Party).copy(sheet = party.first().actor)
        }

        fun theStall(): PlayScreen = theOldRoadOn(Page.of(aWalkOnTheOldRoad().copy(shop = RecordedView.of("shop", stressed = true).shop)))

        fun theCamp(): PlayScreen {
            val camp = RecordedView.of("camp", stressed = true)
            val here = Stop(CAMP_READS, listOf(Line(Line.Kind.Scene, CAMP_READS)), camp.choices, rests = camp.rests)
            return theOldRoadOn(Page.of(Walk(mapOf(CAMP to here), Seed("1"), CAMP, camp.party)), open = PlayScreen.Open.Camp)
        }

        const val LINES = 12
        const val WAYS_IN = "Pick a ready hero"
        const val READY_HERO = "Dara Wynn"
        const val SPECIES = "Dwarf"
        const val REVIEW = "Review"
        const val LEVEL_UP = "Level 2"
        const val THROW = "Throw the Dagger of Returning"
        const val FEET = "ft"
        const val CAST_SHIELD = "Cast Shield"
        const val GRUBNAK = "Goblin Chief Grubnak the Unkind's camp"
        const val VERSUS = "vs AC"
        const val FLETCHED = "fletched"
        const val HIT_POINTS = "Hit Points"
        const val SAVED_HERO = "Bramwell Underbough, Dwarf Cleric"
        const val POTION = "Potion of Healing"
        const val PRONE_SAID = "Prone"
        const val SHORT_REST = "Short rest"
        const val ROAD_COLUMNS = 16
        const val ROAD_ROWS = 11

        /** The square in the pines the wizard may walk to, as the route picture points at. */
        val PINES = Combat.Square(4, 0)

        const val CAMP = "camp"
        const val CAMP_READS = "The fire burns low under the pines."
        const val LONG_TAIL = ", past the cart of Bramwell Underbough on the Northern Wood road"
        const val LONG_BOOK = "Bramwell Underbough's Almanac of the Northern Wood"
        const val LONG_PACKAGE = "The Lantern Road through the Northern Wood of Orenthal Greymantle"

        /** Made-up adventures whose titles and blurbs run long. */
        val LONG_CARDS = listOf(
            AdventureCard(PluginId.of("long-road"), "Ambush on the Old Road through the Northern Wood", "Something is wrong on the old road through the pines, where Corisande Ashvale and Bramwell Underbough were last seen.", "1-3", null),
            AdventureCard(PluginId.of("long-house"), "The House of Orenthal Greymantle on Mere Lane", "A caretaker, a cellar door and footsteps where there should be none.", null, null),
            AdventureCard(PluginId.of("long-light"), "The Lighthouse of Tobias Brightwater at Gull Point", null, "2-4", null),
        )

        val LONG_STORE = ListedStore(
            TALES, TokenKept.InKeychain,
            StoreOffer.Read(
                listOf(
                    OfferedPackage(PackageId.of("lantern-road"), LONG_PACKAGE, listOf(PackageKind.Adventure, PackageKind.Art), 14L * 1024 * 1024, PackageStatus.Install),
                    OfferedPackage(PackageId.of("hollowmere-maps"), "Hollowmere Maps of Bramwell Underbough", listOf(PackageKind.Art), 32L * 1024 * 1024, PackageStatus.Installed),
                    OfferedPackage(PackageId.of("old-road-rules"), "Old Road Rules for Corisande Ashvale", listOf(PackageKind.Rules), 1258291, PackageStatus.Update),
                ),
            ),
        )
    }
}
