package com.yonatankarp.reroll.ui.moment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.PlatformBack
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.focusedLabel
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.CLOSE
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import kotlin.test.Test
import kotlin.test.assertEquals

// Tam's stall as recorded, drawn alone: what a press gives, what cannot be pressed, the tabs, and where the keyboard's
// focus goes after a trade.
@OptIn(ExperimentalTestApi::class)
class StallTest {
    private val tams: Shop = RecordedView.of("shop").shop
    private val afterTheDagger: Shop = RecordedView.of("shop-after-buying").shop

    private fun ComposeUiTest.aStall(
        shop: Shop = tams,
        tab: ShopTab = ShopTab.Buy,
        onTab: (ShopTab) -> Unit = {},
        onAnswer: (Option.Id) -> Unit = {},
        told: String? = null,
        onUndo: (() -> Unit)? = null,
    ) = setContent { BookTheme { Stall(shop, tab, WidthClass.Desktop, onTab, onAnswer, told, onUndo) } }

    @Test
    fun `the stall is the decision waited on, so it has no close`() = inADesktopWindow {
        // Given
        aStall()
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription(CLOSE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware's button gives the option that buys it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(onAnswer = { given += it })
        val expected = listOf(Option.Id("buy:srd52:item/dagger"))

        // When
        onNodeWithContentDescription("Buy Dagger for 2 gp").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion the purse is short for is drawn not pressable with its note`() = inADesktopWindow {
        // Given
        aStall()
        val expected = true to 1

        // When
        val unavailable = SemanticsProperties.Disabled in onNodeWithContentDescription("Buy Potion of Healing for 50 gp").fetchSemanticsNode().config
        val actual = unavailable to onAllNodesWithText("Not enough gold").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion the purse is short for gives nothing when pressed`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(onAnswer = { given += it })
        val expected = emptyList<Option.Id>()

        // When
        onNodeWithContentDescription("Buy Potion of Healing for 50 gp").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sell tab shows what the merchant would buy each for its price`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(tab = ShopTab.Sell, onAnswer = { given += it })
        val expected = listOf(Option.Id("sell:srd52:item/scale-mail"))

        // When
        onNodeWithContentDescription("Sell Scale Mail for 25 gp").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tab shown is read out as the one selected`() = inADesktopWindow {
        // Given
        aStall(tab = ShopTab.Sell)
        val expected = ShopTab.entries.associateWith { it == ShopTab.Sell }

        // When
        val actual = ShopTab.entries.associateWith { ribbon(it.label).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tab pressed is sent up`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<ShopTab>()
        aStall(onTab = { shown += it })
        val expected = listOf(ShopTab.Sell)

        // When
        ribbon("Sell").performClick()
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the arrow key moves from one tab to the other`() = inADesktopWindow {
        // Given
        val shown = mutableListOf<ShopTab>()
        aStall(onTab = { shown += it })
        ribbon("Buy").requestFocus()
        val expected = listOf(ShopTab.Sell)

        // When
        ribbon("Buy").performKeyInput { pressKey(Key.DirectionRight) }
        val actual = shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall's tabs are read out as tabs`() = inADesktopWindow {
        // Given
        aStall()
        val expected = ShopTab.entries.associateWith { Role.Tab }

        // When
        val actual = ShopTab.entries.associateWith { ribbon(it.label).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the arrow key takes the keyboard to the other tab`() = inADesktopWindow {
        // Given
        var tab by mutableStateOf(ShopTab.Buy)
        setContent { BookTheme { Stall(tams, tab, WidthClass.Desktop, { tab = it }, {}) } }
        ribbon("Buy").requestFocus()
        val expected = listOf("Sell")

        // When
        ribbon("Buy").performKeyInput { pressKey(Key.DirectionRight) }
        waitForIdle()
        val actual = focusedLabel()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each tab is at least a fingertip tall and wide`() = inADesktopWindow {
        // Given
        aStall()
        val expected = ShopTab.entries.associateWith { true to true }

        // When
        val actual = ShopTab.entries.associateWith { tab ->
            ribbon(tab.label).getUnclippedBoundsInRoot().let { (it.height >= Sizes.fingertip) to (it.width >= Sizes.fingertip) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tab taking the keyboard is ringed`() = inADesktopWindow {
        // Given
        aStall()
        val unfocused = pixelsOf("Sell")
        val expected = false

        // When
        ribbon("Sell").requestFocus()
        waitForIdle()
        val actual = pixelsOf("Sell").contentEquals(unfocused)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware's price stands beside its button, which reads the trade`() = inADesktopWindow {
        // Given
        aStall()
        val expected = 1 to 6

        // When
        val actual = onAllNodesWithText("2 gp").fetchSemanticsNodes().size to onAllNodesWithText("Buy").fetchSemanticsNodes().size - 1

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `done trading gives the stall's way out`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(onAnswer = { given += it })
        val expected = listOf(tams.leave)

        // When
        onNodeWithContentDescription("Done trading with Tam the Peddler").performClick()
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the platform's back gives the stall's way out`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        val back = PlatformBack()
        setContent { back.watched { BookTheme { Stall(tams, ShopTab.Buy, WidthClass.Desktop, {}, { given += it }) } } }
        val expected = listOf(tams.leave)

        // When
        with(back) { pressBack() }
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ware's number key trades it`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(onAnswer = { given += it })
        waitForIdle()
        val expected = listOf(Option.Id("buy:srd52:item/shortsword"))

        // When
        onNode(isFocused()).performKeyInput { pressKey(Key.Three) }
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number key of a ware the purse is short for trades nothing`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(onAnswer = { given += it })
        waitForIdle()
        val expected = emptyList<Option.Id>()

        // When
        onNode(isFocused()).performKeyInput { pressKey(Key.One) }
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the number keys trade the wares of the tab shown`() = inADesktopWindow {
        // Given
        val given = mutableListOf<Option.Id>()
        aStall(tab = ShopTab.Sell, onAnswer = { given += it })
        waitForIdle()
        val expected = listOf(Option.Id("sell:srd52:item/scale-mail"))

        // When
        onNode(isFocused()).performKeyInput { pressKey(Key.Three) }
        val actual = given

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ware carries its number key's seal`() = inADesktopWindow {
        // Given
        aStall()
        val expected = (1..6).map { 1 }

        // When
        val actual = (1..6).map { onAllNodesWithText("$it").fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the open ribbon takes the keyboard as the stall opens`() = inADesktopWindow {
        // Given
        aStall(tab = ShopTab.Sell)
        val expected = listOf("Sell")

        // When
        waitForIdle()
        val actual = focusedDescription()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stall shows the merchant and the purse`() = inADesktopWindow {
        // Given
        aStall()
        val said = listOf("Tam the Peddler", "Your purse: 42 gp")
        val expected = said.associateWith { 1 }

        // When
        val actual = said.associateWith { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tab with nothing to trade says so`() = inADesktopWindow {
        // Given
        aStall(shop = Shop(tams.merchant, tams.purse, tams.buy, emptyList(), tams.leave), tab = ShopTab.Sell)
        val expected = 1

        // When
        val actual = onAllNodesWithText("Nothing they'll buy.").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the last dagger is sold the keyboard goes to the first ware still to be sold`() = inADesktopWindow {
        // Given
        var shop by mutableStateOf(afterTheDagger)
        setContent { BookTheme { Stall(shop, ShopTab.Sell, WidthClass.Desktop, {}, { shop = tams }) } }
        val expected = listOf("Sell Shortbow for 12 gp, 5 sp")

        // When
        onNodeWithContentDescription("Sell Dagger for 1 gp").performClick()
        waitForIdle()
        val actual = focusedDescription()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a trade that leaves nothing to trade the keyboard goes to done trading`() = inADesktopWindow {
        // Given
        val nothingLeft = Shop(tams.merchant, tams.purse, tams.buy.map { it.copy(option = null) }, emptyList(), tams.leave)
        var shop by mutableStateOf(tams)
        setContent { BookTheme { Stall(shop, ShopTab.Buy, WidthClass.Desktop, {}, { shop = nothingLeft }) } }
        val expected = listOf("Done trading with Tam the Peddler")

        // When
        onNodeWithContentDescription("Buy Dagger for 2 gp").performClick()
        waitForIdle()
        val actual = focusedDescription()

        // Then
        assertEquals(expected, actual)
    }

    /** What the control with the keyboard's focus is read out as. */
    private fun ComposeUiTest.focusedDescription(): List<String> = onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

    /** The ribbon reading [label]. */
    private fun ComposeUiTest.ribbon(label: String) = onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    /** The pixels of the control reading [label], as drawn this moment. */
    private fun ComposeUiTest.pixelsOf(label: String): IntArray {
        val drawn = ribbon(label).captureToImage()
        return IntArray(drawn.width * drawn.height).also { drawn.readPixels(it) }
    }

    @Test
    fun `what the last trade came to is told at the stall, and its undo takes it back`() = inADesktopWindow {
        // Given
        var undone = 0
        aStall(afterTheDagger, told = BOUGHT_A_DAGGER, onUndo = { undone++ })
        val expected = 1 to 1

        // When
        val told = onAllNodesWithText(BOUGHT_A_DAGGER).fetchSemanticsNodes().size
        onNodeWithContentDescription("$UNDO_TRADE: $BOUGHT_A_DAGGER").performClick()
        val actual = told to undone

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trade that cannot be taken back is told with no undo`() = inADesktopWindow {
        // Given
        aStall(afterTheDagger, told = BOUGHT_A_DAGGER)
        val expected = 0

        // When
        val actual = onAllNodesWithContentDescription("$UNDO_TRADE: $BOUGHT_A_DAGGER").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone no ware carries a seal`() = onAPhone {
        // Given
        aStall()
        val expected = (1..6).map { 0 }

        // When
        val actual = (1..6).map { onAllNodesWithText("$it").fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a ware's name starts where the stall's heading does, with no room kept for a seal`() = onAPhone {
        // Given
        aStall()
        val expected = onNodeWithText("Tam the Peddler").getUnclippedBoundsInRoot().left

        // When
        val actual = onNodeWithText("Dagger").getUnclippedBoundsInRoot().left

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val BOUGHT_A_DAGGER = "Corin Vale buys Dagger for 2 gp."
    }
}
