package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Oil burns in a Lamp or Lantern for six hours that need not be consecutive (SRD 5.2.1, Oil): put out, a lamp keeps
// the oil it had left, and lit again it burns that first, pouring no flask. A torch or candle put out is still used up.
// Outside a fight the player puts out its light from its sheet, between a scene's choices. A fight's minutes are kept
// in no hour, so a lamp put out after it burned in a fight since the last scene gone on to keeps an hour less (weaker).

private val PLAYER = ActorId.PLAYER

private fun theDarkWith(rogue: Actor) = anArena(rogue to Square(5, 5), aGoblin() to FAR_OFF, terrain = UNLIT_GROUND)

/** The events [this] result's own occurrences hold. */
private fun List<Occurrence<DndEvent>>.own(): List<DndEvent> = mapNotNull { (it as? Occurrence.Own)?.event }

/** The rogue carrying [carried], the lamp keeping [kept] hours of oil apart. */
private fun aRogueKeeping(kept: Int, vararg carried: ContentId) = theRogueCarrying(*carried).copy(fuelKept = mapOf(LAMP to kept))

/** [run] as a fight in the dark starts, its lights lit. */
private fun begunIn(run: DndState): DndState =
    TORCH_RULES.startEncounter(aPassage('x'), NO_WAY_OUT, run, seeded("passage")).events.own().fold(run, DndState::apply)

/** [run] after a fight in the dark that starts and ends, its lights lit as it starts. */
private fun foughtThrough(run: DndState): DndState = begunIn(run).apply(DndEvent.CombatEnded)

/** [run] with the player's light put out between a scene's choices. */
private fun dousedIn(run: DndState): DndState =
    TORCH_RULES.applyEffect(DndEffect.Douse(PLAYER), run, noDice()).events.own().fold(run, DndState::apply)

/** The player's scene actions in [run]: each answer's id and label, and its effect. */
private fun sceneActionsOf(run: DndState) = TORCH_RULES.sceneActions(run).map { Triple(it.option.id.value, it.option.label, it.effect) }

class LampFuelKeptTest {
    @Test
    fun `putting out a lamp in a fight keeps the oil it had left, an hour less for the fight`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(LAMP, effects = listOf(aLampBurning(4))))
        val expected = Pair(mapOf(LAMP to 3), emptyList<Any>())

        // When
        val after = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.Douse), rules = TORCH_RULES).events.own().fold(fight, DndState::apply)
        val actual = after.actors.getValue(PLAYER).let { it.fuelKept to it.effects.filter { e -> e.source == aLampBurning().source } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp lit again burns the oil it kept first, pouring no flask though one is carried`() {
        // Given
        val expected = listOf(DndEvent.FuelKept(PLAYER, LAMP, null), DndEvent.EffectAdded(PLAYER, aLampBurning(4)))

        // When
        val actual = lightingAsTheFightStarts(aRogueKeeping(4, LAMP, OIL), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp that kept oil is lit with a bonus action with no flask left, and keeps none apart once lit`() {
        // Given
        val fight = theDarkWith(aRogueKeeping(2, LAMP))
        val expected = Triple(listOf("tactic:light"), emptyMap<ContentId, Int>(), listOf(aLampBurning(2)))

        // When
        val offered = requireNotNull(TORCH_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it == "tactic:light" }
        val after = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.LightUp(LAMP, "Lamp", LAMPLIGHT)), rules = TORCH_RULES).events.own()
            .fold(fight, DndState::apply).actors.getValue(PLAYER)
        val actual = Triple(offered, after.fuelKept, after.effects.filter { it.source == aLampBurning().source })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight underwater puts the lamp out and it keeps its oil, where a torch kept none and is used up`() {
        // Given
        val rows = listOf(theRogueCarrying(LAMP, effects = listOf(aLampBurning(3))), theRogueCarrying(TORCH, effects = listOf(burning())))
        val expected = listOf(
            listOf(DndEvent.EffectEnded(PLAYER, aLampBurning().source, PLAYER), DndEvent.FuelKept(PLAYER, LAMP, 3)),
            listOf(DndEvent.EffectEnded(PLAYER, burning().source, PLAYER), DndEvent.ItemUsed(PLAYER, TORCH)),
        )

        // When
        val actual = rows.map { lightingAsTheFightStarts(it, aPassage('x', underwater = true)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside a fight the player holding a light is offered to put it out, by the item's name`() {
        // Given
        val rows = listOf(theRogueCarrying(LAMP, effects = listOf(aLampBurning(4))), theRogueCarrying(TORCH, effects = listOf(burning())))
        val expected = listOf("Lamp", "Torch").map { Triple("douse:player", "Put out your $it", DndEffect.Douse(PLAYER)) }

        // When
        val actual = rows.map { rogue -> sceneActionsOf(DndState(listOf(rogue))).single { it.third is DndEffect.Douse } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no light is offered to be put out in a fight, where it takes the utilize action, nor with none burning`() {
        // Given
        val rows = listOf(theDarkWith(theRogueCarrying(LAMP, effects = listOf(aLampBurning(4)))), DndState(listOf(theRogueCarrying(LAMP, OIL))))
        val expected = listOf(emptyList<Any>(), emptyList())

        // When
        val actual = rows.map { run -> sceneActionsOf(run).filter { it.third is DndEffect.Douse } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting the lamp out between choices keeps its oil, and the next scene spends none of it`() {
        // Given
        val run = DndState(listOf(theRogueCarrying(LAMP, effects = listOf(aLampBurning(4)))))
        val expected = Triple(mapOf(LAMP to 4), emptyList<Any>(), emptyList<DndEvent>())

        // When
        val after = TORCH_RULES.applyEffect(DndEffect.Douse(PLAYER), run, noDice()).events.own().fold(run, DndState::apply)
        val player = after.actors.getValue(PLAYER)
        val actual = Triple(player.fuelKept, player.effects, TORCH_RULES.sceneEntered(after))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp lit only for fights and put out after each keeps an hour less each time, and runs out`() {
        // Given: one flask of oil, six hours, and a fight after each time it is put out
        var run = DndState(listOf(theRogueCarrying(LAMP, OIL)))
        val expected = listOf(mapOf(LAMP to 5), mapOf(LAMP to 4), mapOf(LAMP to 3), mapOf(LAMP to 2), mapOf(LAMP to 1), emptyMap(), emptyMap())

        // When
        val actual = List(7) {
            run = dousedIn(foughtThrough(run))
            run.actors.getValue(PLAYER).fuelKept
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp put out after a fight once a scene was gone on to keeps all the hours it had left`() {
        // Given
        val fought = foughtThrough(DndState(listOf(theRogueCarrying(LAMP, OIL))))
        val expected = mapOf(LAMP to OIL_HOURS - 1)

        // When
        val onward = TORCH_RULES.sceneEntered(fought).fold(fought, DndState::apply)
        val actual = dousedIn(onward).actors.getValue(PLAYER).fuelKept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp on its last hour put out after a fight keeps nothing, where with no fight it keeps the hour`() {
        // Given
        val rows = listOf(true, false).map { fought ->
            DndState(listOf(theRogueCarrying(LAMP, effects = listOf(aLampBurning(1)))), foughtSinceSceneStep = fought)
        }
        val expected = listOf(
            listOf<DndEvent>(DndEvent.EffectEnded(PLAYER, aLampBurning().source, PLAYER)),
            listOf(DndEvent.EffectEnded(PLAYER, aLampBurning().source, PLAYER), DndEvent.FuelKept(PLAYER, LAMP, 1)),
        )

        // When
        val actual = rows.map { TORCH_RULES.applyEffect(DndEffect.Douse(PLAYER), it, noDice()).events.own() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a torch put out after a fight is used up, as with no fight`() {
        // Given
        val rows = listOf(true, false).map { fought ->
            DndState(listOf(theRogueCarrying(TORCH, effects = listOf(burning()))), foughtSinceSceneStep = fought)
        }
        val expected = List(2) { listOf(DndEvent.EffectEnded(PLAYER, burning().source, PLAYER), DndEvent.ItemUsed(PLAYER, TORCH)) }

        // When
        val actual = rows.map { TORCH_RULES.applyEffect(DndEffect.Douse(PLAYER), it, noDice()).events.own() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight underwater after another since the last scene puts the lamp out an hour less`() {
        // Given
        val run = DndState(listOf(theRogueCarrying(LAMP, effects = listOf(aLampBurning(3)))), foughtSinceSceneStep = true)
        val expected = listOf(DndEvent.EffectEnded(PLAYER, aLampBurning().source, PLAYER), DndEvent.FuelKept(PLAYER, LAMP, 2))

        // When
        val actual = TORCH_RULES.startEncounter(aPassage('x', underwater = true), NO_WAY_OUT, run, seeded("passage")).events.own()
            .filter { it is DndEvent.FuelKept || (it as? DndEvent.EffectEnded)?.source == aLampBurning().source }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight ended marks the run fought until the next scene's hour passes, and no later hour marks it again, where one going on does not`() {
        // Given
        val fought = foughtThrough(DndState(listOf(theRogueCarrying(LAMP, OIL))))
        val expected = listOf(false, false, true, false, false)

        // When
        val onward = fought.apply(DndEvent.TimePassed(1))
        val actual = listOf(DndState(listOf(theRogueCarrying(LAMP, OIL))), begunIn(DndState(listOf(theRogueCarrying(LAMP, OIL)))), fought, onward, onward.apply(DndEvent.TimePassed(1)))
            .map { it.foughtSinceSceneStep }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run fought since the last scene is not the run alike that was not, as the log played again tells them apart`() {
        // Given
        val run = DndState(listOf(theRogueCarrying(LAMP, OIL)))
        val expected = false

        // When
        val actual = run == DndState(listOf(theRogueCarrying(LAMP, OIL)), foughtSinceSceneStep = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting a light out between choices once it is out already does nothing`() {
        // Given
        val run = DndState(listOf(aRogueKeeping(4, LAMP)))
        val expected = emptyList<DndEvent>()

        // When
        val actual = TORCH_RULES.applyEffect(DndEffect.Douse(PLAYER), run, noDice()).events.own()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `selling or using up the last lamp drops the oil kept in it, where one of two lamps sold keeps it`() {
        // Given: what the rogue carries, and how one lamp leaves it
        val rows = listOf(
            listOf(LAMP) to DndEvent.Traded(PLAYER, TAMS_SHOP.merchant, LAMP, Coins.of(1), bought = false, stowed = false),
            listOf(LAMP, LAMP) to DndEvent.Traded(PLAYER, TAMS_SHOP.merchant, LAMP, Coins.of(1), bought = false, stowed = false),
            listOf(LAMP) to DndEvent.ItemUsed(PLAYER, LAMP),
        )
        val expected = listOf(emptyMap(), mapOf(LAMP to 4), emptyMap<ContentId, Int>())

        // When
        val actual = rows.map { (carried, leaving) ->
            DndState(listOf(aRogueKeeping(4, *carried.toTypedArray()))).apply(leaving).actors.getValue(PLAYER).fuelKept
        }

        // Then
        assertEquals(expected, actual)
    }
}
