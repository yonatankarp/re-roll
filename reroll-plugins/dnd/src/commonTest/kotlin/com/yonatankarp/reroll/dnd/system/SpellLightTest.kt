package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The Light cantrip in the shadow wizard's hands: cast with its action at itself, it sheds Bright Light 20 feet round the
// wizard and Dim Light 20 feet past that, on ground in Darkness, going where the wizard goes until the fight ends. The
// wizard stands on 5,5.

private val PLAYER = ActorId.PLAYER
private val WIZARDS_SQUARE = Square(5, 5)

/** The shadow wizard on [at] holding its Light, alone on [terrain] in Darkness, or with [others]. */
private fun theLitWizard(at: Square = WIZARDS_SQUARE, vararg others: Pair<Actor, Square>, terrain: Terrain = UNLIT_GROUND) =
    anArena(theShadowWizard().copy(effects = listOf(litBy(PLAYER))) to at, *others, terrain = terrain)

class SpellLightTest {
    @Test
    fun `casting light spends the action and leaves the light on its caster until the fight ends`() {
        // Given: a goblin far off in the dark, so the fight goes on
        val fight = anArena(theShadowWizard() to WIZARDS_SQUARE, aGoblin() to FAR_OFF, terrain = UNLIT_GROUND)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, litBy(PLAYER))),
        )

        // When
        val actual = fight.played(castingOnItself(LIGHT)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the light is bright 20 feet round its caster and dim 20 feet past that, and no farther`() {
        // Given
        val fight = theLitWizard()
        val expected = listOf(Light.Bright, Light.Bright, Light.Dim, Light.Dark)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE, Square(9, 5), Square(13, 9), Square(14, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the light goes where its caster goes`() {
        // Given
        val fight = theLitWizard(at = Square(20, 20))
        val expected = listOf(Light.Dark, Light.Bright)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE, Square(24, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall keeps the light off the squares behind it`() {
        // Given
        val fight = theLitWizard(terrain = unlitGroundWalledAt(7))
        val expected = listOf(Light.Bright, Light.Dark)

        // When
        val actual = fight.lightOn(Square(6, 5), Square(8, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the light's dim feet leave ground in bright light bright`() {
        // Given
        val fight = theLitWizard(terrain = openGround(30, 30))
        val expected = listOf(Light.Bright)

        // When
        val actual = fight.lightOn(Square(13, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the light of a caster who died goes out`() {
        // Given
        val dead = aGoblin(GOBLIN, hp = 0).copy(effects = listOf(litBy(GOBLIN)))
        val fight = anArena(theShadowWizard() to Square(20, 20), dead to WIZARDS_SQUARE, terrain = UNLIT_GROUND)
        val expected = listOf(Light.Dark)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hampered in bright light is hampered within the light's bright feet, not in the dim past them`() {
        // Given
        val near = GOBLIN
        val far = goblinNumbered(2)
        val fight = theLitWizard(
            WIZARDS_SQUARE,
            aLightShyGoblin("bright-shy", near) to Square(9, 5),
            aLightShyGoblin("bright-shy", far) to Square(12, 5),
        )
        val expected = listOf(true, false)

        // When
        val actual = listOf(near, far).map { fight.hamperedByLight(fight.actors.getValue(it), LightSensitivity.Roll.Attacks, LIGHT_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light that sheds dim light alone leaves its caster's own square dim`() {
        // Given
        val fight = anArena(theShadowWizard().copy(effects = listOf(litBy(PLAYER, Glow.Shining(0, 10)))) to WIZARDS_SQUARE, terrain = UNLIT_GROUND)
        val expected = listOf(Light.Dim, Light.Dim, Light.Dark)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE, Square(7, 5), Square(8, 5))

        // Then
        assertEquals(expected, actual)
    }
}
