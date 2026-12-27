package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

// The ring round a token, drained clockwise from the top: the goblin chief with two thirds of his hit points left after
// the wizard's companion mocked him, drawn at once or draining as the blow lands; and the badges over the goblin warrior
// fallen asleep, and the one down before it, drawn faint.
@OptIn(ExperimentalTestApi::class)
class TokenRingTest {
    private val theFight = RecordedView.of("combat-gained").combat
    private val theChiefWounded = theFight.fighters.single { it.name == CHIEF }
    private val theWarriorAsleep = theFight.fighters.single { it.name == WARRIOR }
    private val theChiefUnhurt = theChiefWounded.copyAtFullHealth()
    private val bram = theFight.fighters.single { it.name == BRAM }

    private fun Combat.Fighter.copyAtFullHealth(): Combat.Fighter = Combat.Fighter(
        id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot, chosen, health = 1f, conditions, kind,
    )

    private fun ComposeUiTest.ringOf(still: Boolean = true, fighter: () -> Combat.Fighter) {
        setContent { BookTheme(still = still) { Token(fighter(), null, TOKEN, Modifier.testTag(TAG)) } }
    }

    /** Whether the ring shows health at [turns] of a turn clockwise from the top, looked for along the token's outer band. */
    private fun PixelMap.healthAt(turns: Double, colour: Color = Battle.health): Boolean {
        val middle = width / 2.0
        return (0 until BAND).any { inward ->
            val radius = middle - 1 - inward
            this[(middle + radius * sin(2 * PI * turns)).toInt(), (middle - radius * cos(2 * PI * turns)).toInt()].near(colour)
        }
    }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE

    private fun ComposeUiTest.ringDrawn(): PixelMap = onNodeWithTag(TAG).captureToImage().toPixelMap()

    @Test
    fun `the chiefs ring shows what he has left from the top clockwise and the track after it`() = inADesktopWindow {
        // Given
        ringOf { theChiefWounded }
        val expected = listOf(true, true, false)

        // When
        val drawn = ringDrawn()
        val actual = listOf(drawn.healthAt(QUARTER), drawn.healthAt(HALF), drawn.healthAt(THREE_QUARTERS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend's ring shows what they have left in gold and nowhere in the foes' red`() = inADesktopWindow {
        // Given
        ringOf { bram }
        val expected = true to false

        // When
        val drawn = ringDrawn()
        val actual = drawn.healthAt(QUARTER, Scheme.Light.gold) to listOf(QUARTER, HALF, THREE_QUARTERS).any { drawn.healthAt(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where the system asks for less motion the ring drains at once as the blow lands`() = inADesktopWindow {
        // Given
        var fighter by mutableStateOf(theChiefUnhurt)
        mainClock.autoAdvance = false
        ringOf(still = true) { fighter }
        mainClock.advanceTimeByFrame()
        val expected = false

        // When
        fighter = theChiefWounded
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val actual = ringDrawn().healthAt(THREE_QUARTERS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ring drains over a moment as the blow lands`() = inADesktopWindow {
        // Given
        var fighter by mutableStateOf(theChiefUnhurt)
        mainClock.autoAdvance = false
        ringOf(still = false) { fighter }
        mainClock.advanceTimeByFrame()
        val expected = true to false

        // When
        fighter = theChiefWounded
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val draining = ringDrawn().healthAt(THREE_QUARTERS)
        mainClock.advanceTimeBy(DRAINED)
        val actual = draining to ringDrawn().healthAt(THREE_QUARTERS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin fallen asleep wears a badge over its head for its conditions`() = inADesktopWindow {
        // Given
        ringOf { theWarriorAsleep }
        val expected = true

        // When
        val drawn = ringDrawn()
        val actual = (0 until drawn.width).any { across -> (0 until BAND).any { down -> drawn[across, down].near(Battle.badgeFill) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no hit points left is drawn faint with no ring of its side at full strength`() = inADesktopWindow {
        // Given
        val theWarriorDown = RecordedView.of("combat-first-turn").combat.fighters.single { it.name == WARRIOR }
        ringOf { theWarriorDown }
        val expected = false

        // When
        val drawn = ringDrawn()
        val actual = (0 until drawn.width).any { across -> (0 until drawn.height).any { down -> drawn[across, down].let { it.near(Scheme.Light.danger) && it.alpha > OPAQUE } } }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val CHIEF = "Goblin Chief"
        const val WARRIOR = "Goblin Warrior"
        const val BRAM = "Bram"
        const val TAG = "token"
        val TOKEN = 96.dp

        /** How far in from the token's edge the ring is looked for, in pixels. */
        const val BAND = 14

        /** How near a pixel's channels are to the ring's colour to be it, antialiasing aside. */
        const val CLOSE = 0.06f

        /** How opaque a pixel is to be drawn at full strength. */
        const val OPAQUE = 0.95f

        const val QUARTER = 0.25
        const val HALF = 0.5
        const val THREE_QUARTERS = 0.75

        /** Frames enough for a change to be drawn. */
        const val FRAMES = 3

        /** Longer than the ring takes to drain, in milliseconds. */
        const val DRAINED = 600L
    }
}
