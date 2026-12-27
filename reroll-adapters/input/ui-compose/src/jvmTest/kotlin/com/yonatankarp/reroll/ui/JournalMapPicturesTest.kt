package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_PINNED
import com.yonatankarp.reroll.ui.fixtures.THE_VILLAGE_PINNED
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadCharted
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import kotlin.test.Test

/**
 * The journal's map as pictures, at a desktop's 1280 by 800 and a phone's 400 by 860: the old road charted, the road
 * visited and chosen on a desktop, and the village not yet visited and chosen on a phone. Each is compared with its
 * committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class JournalMapPicturesTest {
    @Test
    fun `the journal's map on a desktop, a place visited chosen`() = inADesktopWindow {
        // Given
        val expected = "journal-map-desktop"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theOldRoadCharted(THE_ROAD_PINNED.scene)) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the journal's map on a phone, a place not yet visited chosen`() = onAPhone {
        // Given
        val expected = "journal-map-phone"

        // When
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theOldRoadCharted(THE_VILLAGE_PINNED.scene), width = WidthClass.Phone) } }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
