package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.library.ReadSection
import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.Stacks
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_TITLE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.Walk
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// What the books a scene links mark to be read aloud, in the drawer the page's From the book opens. Every book, section,
// heading and word here is invented.
@OptIn(ExperimentalTestApi::class)
class FromTheBookTest {
    private val hall = BookSection("tome", "0001-keep#hall", "Hall heading for the DM")
    private val cellar = BookSection("tome", "0001-keep#cellar", "Cellar heading for the DM")
    private val gate = BookSection("tome", "0002-gate", "Gate heading for the DM")
    private val road = BookSection("tome", "0003-road", "Road heading for the DM")
    private val headings = listOf(hall, cellar, gate, road).map { it.heading }
    private val wind = "Wind combs the long grass by the keep."
    private val rust = "A gate of rusted iron hangs open."
    private val crows = "Crows rise from the wall."
    private fun theStacks() = Stacks(
        aloud = mapOf(
            "tome/0001-keep.md#hall" to listOf(wind),
            "tome/0002-gate.md" to listOf(rust, crows),
            // The road scene's own words, in two boxes.
            "tome/0003-road.md" to THE_ROAD_READS.split(" Somewhere").let { (first, rest) -> listOf(first, "Somewhere$rest") },
        ),
        aloudOnly = true,
    )

    // A run on the old road whose scenes link the sections [links] gives by their titles, read through [stacks] on [worker].
    private fun aRun(stacks: ReadSection?, links: Map<String, List<BookSection>>, worker: CoroutineContext = EmptyCoroutineContext): PlayHolder {
        val linked = { session: Session ->
            object : Session by session {
                override val sections = links[session.sceneTitle].orEmpty()
            }
        }
        val starts = object : StartRun {
            override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started =
                // Forgiving, so its last answer can be taken back.
                Started.Playing(linked(((WatchedStarts()(adventure, settings) as Started.Playing).session as Walk).copy(forgiving = true)))
        }
        val answers = object : AnswerDecision {
            private val real = WatchedAnswers()

            override fun invoke(session: Session, option: Option.Id): Answered = when (val answered = real(session, option)) {
                is Answered.Next -> Answered.Next(linked(answered.session), answered.autosaved)
                is Answered.Refused -> answered
            }
        }
        val cases = theRuns(starts = starts, answers = answers).let {
            RunCases(it.startRun, it.loadRun, it.answerDecision, it.saveRun, it.restartRun, it.readPicture, it.readSound, it.undoAnswer, readSection = stacks)
        }
        return playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), cases, CoroutineScope(Dispatchers.Unconfined), worker)
    }

    private val back = PlatformBack()

    private fun ComposeUiTest.played(holder: PlayHolder, width: WidthClass = WidthClass.Desktop) {
        setContent {
            val screen by holder.screen.collectAsState()
            back.watched { BookTheme { Play(screen, width, holder, {}, {}) } }
        }
        waitForIdle()
    }

    private fun PlayHolder.takeTheHillPath() {
        val page = (screen.value.run as PlayScreen.Run.Playing).page
        choose(requireNotNull(page.choiceOf(UP_THE_HILL)))
    }

    private fun ComposeUiTest.opened() {
        onNodeWithText(FROM_THE_BOOK).performClick()
        waitForIdle()
    }

    private val inTheDrawer = hasAnyAncestor(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, FROM_THE_BOOK))

    // Every word the screen gives, a screen reader's included, in every window it draws, a phone's sheet among them.
    private fun ComposeUiTest.everythingSaid(): List<String> =
        onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = true).fetchSemanticsNodes().flatMap { node ->
            val config = node.config
            config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                listOfNotNull(config.getOrNull(SemanticsProperties.StateDescription), config.getOrNull(SemanticsProperties.PaneTitle))
        }

    @Test
    fun `the button shows where a section the scene links has something to read aloud`() = inADesktopWindow {
        // Given
        played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(cellar, hall))))
        val expected = 1

        // When
        val actual = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `there is no button where no section the scene links has anything to read aloud, nor where it links none`() = inADesktopWindow {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(cellar)))
        played(holder)
        val expected = listOf(0, 0)

        // When
        val before = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size
        holder.takeTheHillPath()
        waitForIdle()
        val actual = listOf(before, onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `there is no button where the boxes only repeat the scene's own words`() = inADesktopWindow {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(road)))
        played(holder)
        val expected = 0 to emptyList<String>()

        // When
        val actual = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size to holder.screen.value.fromTheBook

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a box the scene's words lack keeps the button, with every box, the scene's own among them`() = inADesktopWindow {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(road, hall)))
        played(holder)
        val expected = 1 to (THE_ROAD_READS.split(" Somewhere").let { (first, rest) -> listOf(first, "Somewhere$rest") } + wind)

        // When
        val actual = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size to holder.screen.value.fromTheBook

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section whose boxes repeat one scene's words still gives the button in a scene whose words lack them`() = inADesktopWindow {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(road), THE_AMBUSH_TITLE to listOf(road)))
        played(holder)
        val expected = listOf(0, 1)

        // When
        val before = onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size
        holder.takeTheHillPath()
        waitForIdle()
        val actual = listOf(before, onAllNodesWithText(FROM_THE_BOOK).fetchSemanticsNodes().size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section with nothing to read aloud adds nothing, and the rest come in the order the scene links them`() {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(gate, cellar, hall)))
        val expected = listOf(rust, crows, wind)

        // When
        val actual = holder.screen.value.fromTheBook

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the button opens the drawer, and Esc puts it away`() = inADesktopWindow {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall)))
        played(holder)
        val expected = listOf<PlayScreen.Open?>(PlayScreen.Open.FromTheBook, null)

        // When
        opened()
        val open = holder.screen.value.open
        with(back) { pressEscInTheWindow() }
        val actual = listOf(open, holder.screen.value.open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one box is headed by the scene's name`() = inADesktopWindow {
        // Given
        played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall))))
        val expected = listOf(THE_ROAD_TITLE)

        // When
        opened()
        val actual = onAllNodes(isHeading() and inTheDrawer, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } } - FROM_THE_BOOK

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `several boxes are headed by their numbers, each over its words`() = inADesktopWindow {
        // Given
        played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall, gate))))
        val expected = listOf("1", "2", "3") to listOf(wind, rust, crows)

        // When
        opened()
        val numbers = onAllNodes(isHeading() and inTheDrawer, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } } - FROM_THE_BOOK
        val words = listOf(wind, rust, crows).sortedBy { onNodeWithText(it).getUnclippedBoundsInRoot().top }
        val actual = numbers to words

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no section's heading reaches the player, on the page or in the drawer, on a desktop or a phone`() {
        val said = mutableListOf<String>()
        listOf(WidthClass.Desktop, WidthClass.Phone).forEach { width ->
            val test: ComposeUiTest.() -> Unit = {
                played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall, cellar, gate))), width)
                said += everythingSaid()
                opened()
                said += everythingSaid()
            }
            if (width == WidthClass.Phone) onAPhone { test() } else inADesktopWindow { test() }
        }
        // Given the drawer was shown at all
        assertTrue(wind in said && FROM_THE_BOOK in said)

        // Then
        assertEquals(emptyList(), said.filter { words -> headings.any { it in words } })
    }

    @Test
    fun `a section is only ever read for its read-aloud part, never whole`() = inADesktopWindow {
        // Given
        val stacks = theStacks()
        played(aRun(stacks, mapOf(THE_ROAD_TITLE to listOf(hall, gate), THE_AMBUSH_TITLE to listOf(cellar))))
        val expected = emptyList<String>()

        // When
        opened()
        onNodeWithText(rust).assertExists()
        val actual = stacks.read

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each scene's sections are read once, not again for an answer that stays there`() {
        // Given
        val stacks = theStacks()
        val holder = aRun(stacks, mapOf(THE_ROAD_TITLE to listOf(hall), THE_AMBUSH_TITLE to listOf(gate)))
        val expected = listOf("tome/0001-keep.md#hall", "tome/0002-gate.md")

        // When
        val page = (holder.screen.value.run as PlayScreen.Run.Playing).page
        holder.camp()
        holder.takeRest(page.rests.first())
        holder.takeTheHillPath()
        val actual = stacks.readAloud

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer is put away as the last answer is taken back to a scene with nothing to read aloud`() {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_AMBUSH_TITLE to listOf(hall)))
        holder.takeTheHillPath()
        holder.toggleFromTheBook()
        val expected = listOf<PlayScreen.Open?>(PlayScreen.Open.FromTheBook, null)

        // When
        val open = holder.screen.value.open
        holder.undo()
        val actual = listOf(open, holder.screen.value.open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drawer does not open where the scene has nothing to read aloud`() {
        // Given
        val holder = aRun(theStacks(), emptyMap())

        // When
        holder.toggleFromTheBook()

        // Then
        assertEquals(null, holder.screen.value.open)
    }

    @Test
    fun `a desktop names Esc in the drawer's head`() = inADesktopWindow {
        // Given
        played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall))))

        // When
        opened()

        // Then
        assertEquals(1, onAllNodes(hasText("Esc") and inTheDrawer, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun `a phone names no key in the drawer, and its button is a fingertip tall`() = onAPhone {
        // Given
        played(aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall))), WidthClass.Phone)
        val tall = onNodeWithText(FROM_THE_BOOK).getUnclippedBoundsInRoot().let { it.bottom - it.top }

        // When
        opened()
        val named = onAllNodesWithText("Esc", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(0 to true, named to (tall >= 48.dp))
    }

    @Test
    fun `a game with no books reads nothing aloud though its scene links a section`() {
        // Given
        val holder = aRun(stacks = null, mapOf(THE_ROAD_TITLE to listOf(hall)))

        // When
        val actual = holder.screen.value.fromTheBook

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `Back on a phone puts the drawer away`() = onAPhone {
        // Given
        val holder = aRun(theStacks(), mapOf(THE_ROAD_TITLE to listOf(hall)))
        played(holder, WidthClass.Phone)
        opened()
        val expected = listOf<PlayScreen.Open?>(PlayScreen.Open.FromTheBook, null)

        // When
        val open = holder.screen.value.open
        with(back) { pressBack() }
        val actual = listOf(open, holder.screen.value.open)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene's sections are read aloud on the worker, not on the screen's thread`() {
        // Given
        val on = mutableListOf<String?>()
        val reader = object : ReadSection {
            override suspend fun read(book: String, file: String, anchor: String?): SectionText = error("Only the DM reads a section whole")

            override suspend fun readAloud(book: String, file: String, anchor: String?): List<String> {
                on += currentCoroutineContext()[CoroutineName]?.name
                return emptyList()
            }
        }

        // When
        aRun(reader, mapOf(THE_ROAD_TITLE to listOf(hall)), CoroutineName("worker"))

        // Then
        assertEquals(listOf<String?>("worker"), on)
    }
}
