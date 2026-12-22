package com.yonatankarp.reroll.ui.table

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.board.A_FOE_APPEARS
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PlayChapterThenFoeTest {
    private val warrior = Combat.Fighter.Kind("Goblin Warrior", requireNotNull(PicturePath.parse("plugins/a/assets/goblin.png")))
    private val opening = ChapterOpening("tale:road", requireNotNull(PicturePath.parse("plugins/a/assets/road.png")), "The Tale", "The Road")

    @Test
    fun `the title page comes first and the foe plate once it closes`() = inADesktopWindow {
        var screen by mutableStateOf(theOldRoadOn(Page.of(aWalkInTheFight())).copy(sighted = listOf(warrior), chapter = opening))
        setContent { aPlay(screen) }
        onNodeWithText("The Tale").assertExists()
        onNodeWithContentDescription("$A_FOE_APPEARS: Goblin Warrior").assertDoesNotExist()
        screen = screen.copy(chapter = null)
        waitForIdle()
        onNodeWithText("The Tale").assertDoesNotExist()
        onNodeWithContentDescription("$A_FOE_APPEARS: Goblin Warrior").assertExists()
    }
}
