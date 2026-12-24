package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.spellcasting.DARKNESS
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Darkness in the shadow wizard's hands: cast with its action and a level 2 slot, held with Concentration for 10 minutes
// at most, it spreads magical Darkness 15 feet round the square the wizard stands on, 5,5, and stays there. Darkvision
// doesn't see into it nor out of it, Blindsight and Truesight do, and no light lights it. A light of a spell of level 2 or lower whose
// light falls on a square of it ends as it is cast. The ground is in Bright Light.

private val PLAYER = ActorId.PLAYER
private val WIZARDS_SQUARE = Square(5, 5)

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
    slotSpent(2),
    THE_TURNS_SLOT,
)

/** The shadow wizard on 5,5, its turn first, among [others], on ground in Bright Light. */
private fun theShadowWizardAmong(vararg others: Pair<Actor, Square>) = anArena(theShadowWizard() to WIZARDS_SQUARE, *others)

/** The shadow wizard holding its Darkness cast on 5,5, standing on [at], among [others], on ground in Bright Light. */
private fun theDarkenedField(at: Square = WIZARDS_SQUARE, vararg others: Pair<Actor, Square>) = anArena(
    theShadowWizard().copy(effects = listOf(darkenedFrom(WIZARDS_SQUARE)), concentratingOn = DARKENING) to at, *others,
)

/** An ally [id] holding a light of a spell of [level] from [source]. */
private fun anAllyLitBy(id: ActorId, level: Int, source: ActiveEffect.Source = ActiveEffect.Source.of("test:light-$level")) =
    anAlly(id).copy(effects = listOf(litBy(id, level = level, source = source)))

class SpellDarknessTest {
    @Test
    fun `casting darkness spends the action and the slot, begins concentration and darkens the ground round its caster`() {
        // Given: a goblin far off, so the fight goes on
        val fight = theShadowWizardAmong(aGoblin() to FAR_OFF)
        val expected = PAID + listOf(
            Occurrence.Own(DndEvent.ConcentrationStarted(PLAYER, DARKENING)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, darkenedFrom(WIZARDS_SQUARE))),
        )

        // When
        val actual = fight.played(castingOnItself(DARKNESS)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness reaches 15 feet round the square it was cast on, and no farther`() {
        // Given
        val fight = theDarkenedField()
        val expected = listOf(Light.Dark, Light.Dark, Light.Bright)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE, Square(8, 8), Square(9, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness stays where it was cast when its caster walks out of it`() {
        // Given
        val fight = theDarkenedField(at = Square(20, 20))
        val expected = listOf(Light.Dark, Light.Bright)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE, Square(20, 20))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no light lights the darkness, however near its source`() {
        // Given
        val fight = theDarkenedField(Square(5, 5), anAllyLitBy(ALLY, level = 3) to Square(6, 5))
        val expected = listOf(Light.Dark, Light.Bright)

        // When
        val actual = fight.lightOn(Square(6, 5), Square(10, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision goblin doesn't see into the darkness, though blindsight and truesight do`() {
        // Given
        val darkvision = goblinNumbered(1)
        val blindsight = goblinNumbered(2)
        val truesight = goblinNumbered(3)
        val fight = theDarkenedField(
            WIZARDS_SQUARE,
            aDarkvisionGoblin(darkvision) to Square(5, 10),
            aBlindsightGoblin(blindsight) to Square(5, 7),
            aTruesightGoblin(truesight) to Square(5, 9),
        )
        val expected = listOf(false, true, true)

        // When
        val actual = listOf(darkvision, blindsight, truesight).map { fight.sees(fight.actors.getValue(it), WIZARDS_SQUARE, SIGHT_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `from inside the darkness its caster and a darkvision goblin see nothing out of it, though blindsight and truesight do`() {
        // Given: each 10 feet from 9,5, in Bright Light beyond the darkness; the last goblin stands outside it
        val darkvision = goblinNumbered(1)
        val blindsight = goblinNumbered(2)
        val truesight = goblinNumbered(3)
        val outside = goblinNumbered(4)
        val fight = theDarkenedField(
            WIZARDS_SQUARE,
            aDarkvisionGoblin(darkvision) to Square(7, 5),
            aBlindsightGoblin(blindsight) to Square(7, 4),
            aTruesightGoblin(truesight) to Square(7, 6),
            aDarkvisionGoblin(outside) to Square(11, 5),
        )
        val expected = listOf(false, false, true, true, true)

        // When
        val actual = listOf(PLAYER, darkvision, blindsight, truesight, outside)
            .map { fight.sees(fight.actors.getValue(it), Square(9, 5), SIGHT_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision goblin sees the plain darkness beyond the spell's`() {
        // Given
        val goblin = goblinNumbered(1)
        val fight = anArena(
            theShadowWizard().copy(effects = listOf(darkenedFrom(WIZARDS_SQUARE))) to Square(20, 20),
            aDarkvisionGoblin(goblin) to Square(5, 15),
            terrain = UNLIT_GROUND,
        )
        val expected = listOf(false, true)

        // When
        val actual = listOf(Square(5, 8), Square(5, 9)).map { fight.sees(fight.actors.getValue(goblin), it, SIGHT_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness dispels a light and a continual flame it overlaps, but not a third level light nor one beyond it`() {
        // Given
        val light = ActorId("light")
        val flame = ActorId("flame")
        val third = ActorId("third")
        val beyond = ActorId("beyond")
        val fight = theShadowWizardAmong(
            anAllyLitBy(light, level = 0) to Square(10, 5),
            anAllyLitBy(third, level = 3) to Square(9, 9),
            anAllyLitBy(flame, level = 2) to Square(16, 5),
            anAllyLitBy(beyond, level = 0) to Square(17, 5),
        )
        val expected = listOf(
            DndEvent.EffectEnded(light, ActiveEffect.Source.of("test:light-0"), light),
            DndEvent.EffectEnded(flame, ActiveEffect.Source.of("test:light-2"), flame),
        )

        // When
        val actual = fight.played(castingOnItself(DARKNESS)).events.mapNotNull { (it as? Occurrence.Own)?.event }.filterIsInstance<DndEvent.EffectEnded>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness leaves a torch an ally holds burning, no magic making its light`() {
        // Given: the ally stands where the darkness falls
        val torchbearer = ActorId("torchbearer")
        val fight = theShadowWizardAmong(anAlly(torchbearer).copy(effects = listOf(burning(torchbearer))) to Square(10, 5))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.played(castingOnItself(DARKNESS)).events.mapNotNull { (it as? Occurrence.Own)?.event }
            .filterIsInstance<DndEvent.EffectEnded>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness leaves another darkness it overlaps as it was`() {
        // Given: an ally's darkness of level 2 spread 15 feet round 7,5, two squares from the wizard
        val other = anAlly(ALLY).copy(
            effects = listOf(litBy(ALLY, Glow.Darkness(15), at = Square(7, 5), level = 2, source = ActiveEffect.Source.of("test:darkness"))),
        )
        val fight = theShadowWizardAmong(other to Square(7, 5))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.played(castingOnItself(DARKNESS)).events.mapNotNull { (it as? Occurrence.Own)?.event }
            .filter { it is DndEvent.EffectEnded || it is DndEvent.ConcentrationEnded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light held with concentration that the darkness dispels ends its caster's concentration`() {
        // Given
        val blade = ActiveEffect.Source.of("test:blade")
        val ally = anAlly(ALLY).copy(
            effects = listOf(litBy(ALLY, Glow.Shining(10, 10), level = 2, source = blade, lasts = ActiveEffect.Lasts.WhileConcentrating)),
            concentratingOn = blade,
        )
        val fight = theShadowWizardAmong(ally to Square(7, 5))
        val expected = listOf(DndEvent.ConcentrationEnded(ALLY))

        // When
        val actual = fight.played(castingOnItself(DARKNESS)).events.mapNotNull { (it as? Occurrence.Own)?.event }.filter { it is DndEvent.ConcentrationEnded }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darkness lifts as its caster's concentration ends`() {
        // Given
        val fight = theDarkenedField().after(listOf(Occurrence.Own(DndEvent.ConcentrationEnded(PLAYER))))
        val expected = listOf(Light.Bright)

        // When
        val actual = fight.lightOn(WIZARDS_SQUARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `under the sky in daylight the darkness takes the sunlight off a sun-shy goblin within it`() {
        // Given
        val inside = goblinNumbered(1)
        val outside = goblinNumbered(2)
        val fight = anArena(
            theShadowWizard().copy(effects = listOf(darkenedFrom(WIZARDS_SQUARE))) to Square(20, 20),
            aLightShyGoblin("sun-shy", inside) to Square(6, 5),
            aLightShyGoblin("sun-shy", outside) to Square(10, 5),
            terrain = openGround(30, 30).withSunlight(true),
        )
        val expected = listOf(false, true)

        // When
        val actual = listOf(inside, outside).map { fight.hamperedByLight(fight.actors.getValue(it), LightSensitivity.Roll.Attacks, LIGHT_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }
}
