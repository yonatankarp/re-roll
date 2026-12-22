package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.ChapterArt
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.output.SeenChapters
import com.yonatankarp.reroll.application.usecase.ChapterOpeningService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.makingAHero
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// The title page on the page itself, the holder behind it.
@OptIn(ExperimentalTestApi::class)
class PlayChapterPlateTest {
    private val art = ChapterArt("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")))
    private val unkept = object : SeenChapters {
        override fun seen(run: String) = emptySet<String>()

        override fun markSeen(run: String, chapter: String) = Unit
    }

    // A run whose first scene, and no later one, opens a chapter with [opens].
    private fun aRun(real: StartRun = WatchedStarts(), opens: ChapterArt? = art): PlayHolder {
        val starts = object : StartRun {
            override fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started {
                val started = real(adventure, settings) as Started.Playing
                return Started.Playing(object : Session by started.session {
                    override val chapter = opens
                })
            }
        }
        val cases = theRuns(starts = starts).let {
            RunCases(
                it.startRun, it.loadRun, it.answerDecision, it.saveRun, it.restartRun, it.readPicture, it.readSound, it.undoAnswer,
                ChapterOpeningService(unkept),
            )
        }
        val scope = CoroutineScope(Dispatchers.Unconfined)
        return playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), cases, scope, EmptyCoroutineContext)
    }

    private fun ComposeUiTest.played(holder: PlayHolder) {
        setContent {
            val screen by holder.screen.collectAsState()
            BookTheme { Play(screen, WidthClass.Desktop, holder, {}, {}) }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        onNode(isFocused()).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun `esc closes it`() = inADesktopWindow {
        val holder = aRun()
        played(holder)
        assertNotNull(holder.screen.value.chapter)
        press(Key.Escape)
        assertNull(holder.screen.value.chapter)
    }

    @Test
    fun `a press closes it`() = inADesktopWindow {
        val holder = aRun()
        played(holder)
        onNodeWithContentDescription("${cardOf(THE_OLD_ROAD).title}: ", substring = true).performClick()
        assertNull(holder.screen.value.chapter)
    }

    @Test
    fun `a number key still answers while it shows, which closes it`() = inADesktopWindow {
        val holder = aRun()
        played(holder)
        val before = holder.screen.value.run
        press(Key.One)
        assertNull(holder.screen.value.chapter)
        kotlin.test.assertNotEquals(before, holder.screen.value.run)
    }

    @Test
    fun `a scene with no chapter picture puts none up`() = inADesktopWindow {
        val holder = aRun(opens = null)
        played(holder)
        assertNull(holder.screen.value.chapter)
    }

    @Test
    fun `none goes up while a hero is made`() = inADesktopWindow {
        val holder = aRun(real = makingAHero("creation-ways-in"))
        played(holder)
        assertNotNull((holder.screen.value.run as PlayScreen.Run.Playing).page.making)
        assertNull(holder.screen.value.chapter)
    }
}
