package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.PAST_THE_CHIEF
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEF_MAY_STRIKE
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theFightWithReachWarnings
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// On a phone, the walk past the goblin chief tapped once on the board: Confirm already says it gives an Opportunity
// Attack, so the sheet's foot leaves the warning naming him to the board's slip.
@OptIn(ExperimentalTestApi::class)
class ConfirmWarningTest {
    private val pastTheChief = requireNotNull(theFightWithReachWarnings().board).spots.first { it.square == PAST_THE_CHIEF }

    @Test
    fun `on a phone a square past the chief tapped once leaves the warning off the sheet's foot`() = onAPhone {
        // Given
        setContent {
            BookTheme {
                Battlefield(
                    WidthClass.Phone, mapped = false, picked = null, tapped = pastTheChief, onConfirm = {}, endTurn = null,
                    board = { Box(it) }, actions = {},
                )
            }
        }
        val expected = 0

        // When
        val actual = onAllNodesWithText(THE_CHIEF_MAY_STRIKE).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
