package com.yonatankarp.reroll.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.ui.fixtures.CAMP_PAINTING
import com.yonatankarp.reroll.ui.fixtures.FIGHT_PAINTING
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTamsStall
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheCamp
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheFind
import com.yonatankarp.reroll.ui.fixtures.aWalkAtTheLevel
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheShortRest
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.paper
import com.yonatankarp.reroll.ui.moment.ShopTab
import com.yonatankarp.reroll.ui.table.Page
import com.yonatankarp.reroll.ui.table.PlayScreen
import kotlin.test.Test

/**
 * The goblin ambush's moments as the old game recorded them, as pictures at a desktop's 1280 by 800 and a phone's 400
 * by 860: the treasure cards of the first find and of the spoils, Tam's stall before the dagger is bought and its Sell
 * tab after, a skill and a spell gained at level 2 and the spell's details, the short rest and the camp. Each is
 * compared with its committed picture when CI verifies.
 */
@OptIn(ExperimentalTestApi::class)
class MomentPicturesTest {
    @Test
    fun `the first find on a desktop`() = inADesktopWindow { pictured("moment-treasure-desktop", aWalkAtTheFind(), FIGHT_PAINTING) }

    @Test
    fun `the first find on a phone`() = onAPhone { pictured("moment-treasure-phone", aWalkAtTheFind(), FIGHT_PAINTING, WidthClass.Phone) }

    @Test
    fun `the spoils on a desktop`() = inADesktopWindow { pictured("moment-spoils-desktop", aWalkAtTheFind("card-spoils"), FIGHT_PAINTING) }

    @Test
    fun `the spoils on a phone`() = onAPhone { pictured("moment-spoils-phone", aWalkAtTheFind("card-spoils"), FIGHT_PAINTING, WidthClass.Phone) }

    @Test
    fun `tam's stall on a desktop`() = inADesktopWindow { pictured("shop-desktop", aWalkAtTamsStall(), CAMP_PAINTING) }

    @Test
    fun `tam's stall on a phone`() = onAPhone { pictured("shop-phone", aWalkAtTamsStall(), CAMP_PAINTING, WidthClass.Phone) }

    @Test
    fun `what tam would buy once the dagger is bought on a desktop`() = inADesktopWindow {
        pictured("shop-sell-desktop", aWalkAtTamsStall("shop-after-buying"), CAMP_PAINTING, wares = ShopTab.Sell)
    }

    @Test
    fun `what tam would buy once the dagger is bought on a phone`() = onAPhone {
        pictured("shop-sell-phone", aWalkAtTamsStall("shop-after-buying"), CAMP_PAINTING, WidthClass.Phone, wares = ShopTab.Sell)
    }

    @Test
    fun `a skill gained at level 2 on a desktop`() = inADesktopWindow { pictured("level-up-skill-desktop", aWalkAtTheLevel(), FIGHT_PAINTING) }

    @Test
    fun `a skill gained at level 2 on a phone`() = onAPhone { pictured("level-up-skill-phone", aWalkAtTheLevel(), FIGHT_PAINTING, WidthClass.Phone) }

    @Test
    fun `a spell gained at level 2 on a desktop`() = inADesktopWindow {
        pictured("level-up-spell-desktop", aWalkAtTheLevel("level-up-spell"), FIGHT_PAINTING)
    }

    @Test
    fun `a spell gained at level 2 on a phone`() = onAPhone {
        pictured("level-up-spell-phone", aWalkAtTheLevel("level-up-spell"), FIGHT_PAINTING, WidthClass.Phone)
    }

    @Test
    fun `a spell's details on a desktop`() = inADesktopWindow {
        pictured("level-up-details-desktop", aWalkAtTheLevel("level-up-spell"), FIGHT_PAINTING, open = burningHands())
    }

    @Test
    fun `a spell's details on a phone`() = onAPhone {
        pictured("level-up-details-phone", aWalkAtTheLevel("level-up-spell"), FIGHT_PAINTING, WidthClass.Phone, open = burningHands())
    }

    @Test
    fun `the short rest on a desktop`() = inADesktopWindow { pictured("short-rest-desktop", aWalkInTheShortRest(), CAMP_PAINTING) }

    @Test
    fun `the short rest on a phone`() = onAPhone { pictured("short-rest-phone", aWalkInTheShortRest(), CAMP_PAINTING, WidthClass.Phone) }

    @Test
    fun `the camp on a desktop`() = inADesktopWindow { pictured("camp-desktop", aWalkAtTheCamp(), CAMP_PAINTING) }

    @Test
    fun `the camp on a phone`() = onAPhone { pictured("camp-phone", aWalkAtTheCamp(), CAMP_PAINTING, WidthClass.Phone) }

    private fun burningHands() = PlayScreen.Open.Details(requireNotNull(aWalkAtTheLevel("level-up-spell").creation).choices.first())

    private fun DesktopComposeUiTest.pictured(
        expected: String,
        walk: Session,
        painting: ImageBitmap,
        width: WidthClass = WidthClass.Desktop,
        wares: ShopTab = ShopTab.Buy,
        open: PlayScreen.Open? = null,
    ) {
        // Given
        setContent { Box(Modifier.fillMaxSize().paper()) { aPlay(theOldRoadOn(Page.of(walk), painting, open).copy(wares = wares), width) } }

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
