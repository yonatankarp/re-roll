package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.ui.fixtures.PAST_THE_CHIEF
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEF_MAY_STRIKE
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithReachWarnings
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// On a phone, the walk past the goblin chief tapped once on the board: the sheet's foot tells that he may strike over
// Confirm, so it is read before the walk is taken.
@OptIn(ExperimentalTestApi::class)
class ConfirmWarningTest {
    private val pastTheChief = requireNotNull(theFightWithReachWarnings().board).spots.first { it.square == PAST_THE_CHIEF }

    @Test
    fun `on a phone a square past the chief tapped once warns that he may strike over confirm`() = onAPhone {
        // Given
        setContent {
            BookTheme {
                Battlefield(
                    WidthClass.Phone, mapped = false, picked = null, tapped = pastTheChief, onConfirm = {}, endTurn = null,
                    board = { Box(it) }, actions = {},
                )
            }
        }
        val expected = true

        // When
        val confirm = onNodeWithText("$CONFIRM: ${pastTheChief.said}").fetchSemanticsNode().boundsInRoot
        val warning = onNodeWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNode().boundsInRoot
        val actual = warning.bottom <= confirm.top

        // Then
        assertEquals(expected, actual)
    }
}
