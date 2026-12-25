package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A lamp or lantern burns Oil: lit, it is filled from a flask the bearer carries, six hours to a flask; it burns on past
// the fight, the hours that pass spend its Oil, and it goes out once the Oil runs out. A torch or a candle burns itself
// for its hour alike, and is used up as it burns out or is put out. What lights a light, and what a
// light burns, are read from the item data, so a book's copies light alike. Lighting one takes a Bonus Action.

private val PLAYER = ActorId.PLAYER

/** A fight in the dark, [rogue] on 5,5 and a goblin far off, the rogue's turn. */
private fun theDarkWith(rogue: Actor) = anArena(rogue to Square(5, 5), aGoblin() to FAR_OFF, terrain = UNLIT_GROUND)

/** The hours of fuel left in each light [this] party's player holds burning. */
private fun DndState.fuelLeft(): List<Int?> =
    actors.getValue(PLAYER).effects.map { ((it.what as? ActiveEffect.What.Changes)?.modifier as? Modifier.Lit)?.fuelLeft }

/** The rogue with only [carried] and the light [lit] burning, outside a fight. */
private fun aPartyWith(lit: ActiveEffect, vararg carried: ContentId) =
    DndState(listOf(theRogueCarrying(*carried, effects = listOf(lit))))

class LightFuelTest {
    @Test
    fun `lighting a lamp as the fight starts pours a flask of oil into it, which fills it for six hours`() {
        // Given
        val expected = listOf(DndEvent.ItemUsed(PLAYER, OIL), DndEvent.EffectAdded(PLAYER, aLampBurning(OIL_HOURS)))

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(LAMP, OIL), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting a lamp leaves one flask fewer in the pack, the next kept to refill it`() {
        // Given
        val rogue = theRogueCarrying(LAMP, OIL, OIL)
        val expected = 1

        // When
        val started = TORCH_RULES.startEncounter(aPassage('x'), NO_WAY_OUT, DndState(listOf(rogue)), seeded("passage")).events
            .mapNotNull { (it as? Occurrence.Own)?.event }
            .fold(DndState(listOf(rogue)), DndState::apply)
        val actual = started.actors.getValue(PLAYER).inventory.items.count { it == OIL }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's copies of the tinderbox, the lamp and oil light as the srd's do`() {
        // Given
        val rogue = theRogueCarrying(BOOK_LAMP, BOOK_OIL, BOOK_TINDERBOX, withATinderbox = false)
        val expected = listOf(DndEvent.ItemUsed(PLAYER, BOOK_OIL), DndEvent.EffectAdded(PLAYER, aLampBurning(OIL_HOURS)))

        // When
        val actual = lightingAsTheFightStarts(rogue, aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tinderbox whose data says nothing of kindling lights nothing, whatever its id`() {
        // Given
        val rules = DndSystem(torchRulebook(mapOf(TINDERBOX to Item("Tinderbox", Coins.of(50), null))))
        val expected = emptyList<DndEvent>()

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(TORCH), aPassage('x'), rules)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flask of something other than oil does not fill a lamp`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(LAMP, LAMP_SPIRIT), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero whose lamp still burns from before lights nothing more as the next fight starts, and pours no flask`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(LAMP, OIL, effects = listOf(aLampBurning(3))), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero whose shuttered lamp burns in dim light lights nothing more, as the fight starts or with a bonus action`() {
        // Given: its own light leaves its square in Dim Light, where a hero holding none would light one
        val rogue = theRogueCarrying(SHUTTERED_LAMP, OIL, effects = listOf(burning(glow = SHUTTERED_GLOW, fuelLeft = 3)))
        val expected = listOf(emptyList<Any>(), emptyList())

        // When
        val actual = listOf(
            lightingAsTheFightStarts(rogue, aPassage('x')),
            requireNotNull(TORCH_RULES.nextDecision(theDarkWith(rogue))).options.map { it.id.value }.filter { it == "tactic:light" },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight underwater puts out the lamp burning from before, which keeps its oil`() {
        // Given
        val expected = listOf(DndEvent.EffectEnded(PLAYER, aLampBurning().source, PLAYER), DndEvent.FuelKept(PLAYER, LAMP, 3))

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(LAMP, OIL, effects = listOf(aLampBurning(3))), aPassage('x', underwater = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp burns on past the fight with its oil, and a torch with its hour`() {
        // Given
        val lights = listOf(aLampBurning(4), burning())
        val expected = listOf(listOf<Int?>(4), listOf<Int?>(TORCH_HOURS))

        // When
        val actual = lights.map { light ->
            theDarkWith(theRogueCarrying(LAMP, TORCH, effects = listOf(light))).apply(DndEvent.CombatEnded).fuelLeft()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hours that pass spend a lamp's oil, and it goes out as the last hour burns`() {
        // Given: the oil left before, what passes, and the oil left after, none once the lamp has gone out
        val rows = listOf(
            Triple(6, DndEvent.TimePassed(1), listOf<Int?>(5)),
            Triple(6, DndEvent.TimePassed(4), listOf<Int?>(2)),
            Triple(2, DndEvent.RestFinished(Rest.Short, Rest.Short.hours), listOf<Int?>(1)),
            Triple(3, DndEvent.TimePassed(3), emptyList()),
            Triple(OIL_HOURS, DndEvent.RestFinished(Rest.Long, Rest.Long.hours), emptyList()),
        )
        val expected = rows.map { it.third }

        // When
        val actual = rows.map { (left, passing, _) -> aPartyWith(aLampBurning(left), LAMP).apply(passing).fuelLeft() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going on to another scene passes an hour while a lamp burns, and burns out the torch, used up as it goes out`() {
        // Given
        val expected = listOf(listOf(DndEvent.TimePassed(1)), listOf(DndEvent.TimePassed(1), DndEvent.ItemUsed(PLAYER, TORCH)))

        // When
        val actual = listOf(aLampBurning(), burning()).map { TORCH_RULES.sceneEntered(aPartyWith(it, LAMP, TORCH)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a torch or a candle burnt out leaves no light and one fewer in the pack, the lamp beside it kept`() {
        // Given: the light burning, and what is carried after the scene changes
        val rows = listOf(burning() to listOf(LAMP, TORCH), burning(glow = CANDLELIGHT) to listOf(LAMP, CANDLE))
        val expected = rows.map { listOf(LAMP) to emptyList<Int?>() }

        // When
        val actual = rows.map { (light, carried) ->
            val run = aPartyWith(light, *carried.toTypedArray())
            val after = TORCH_RULES.sceneEntered(run).fold(run, DndState::apply)
            after.actors.getValue(PLAYER).inventory.items.filter { it in setOf(LAMP, TORCH, CANDLE) } to after.fuelLeft()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest burns out the torch held burning, using it up, where a lamp with oil enough burns on`() {
        // Given
        val rows = listOf(burning() to TORCH, aLampBurning() to LAMP)
        val expected = listOf(emptyList<ContentId>() to emptyList(), listOf(LAMP) to listOf<Int?>(OIL_HOURS - Rest.Short.hours))

        // When
        val actual = rows.map { (light, item) ->
            val run = aPartyWith(light, item)
            val after = restFinished(Rest.Short, run.restStart(), run, TORCH_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }
                .fold(run, DndState::apply)
            after.actors.getValue(PLAYER).inventory.items.filter { it == item } to after.fuelLeft()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two torches, the second is lit with a bonus action once the first burns out`() {
        // Given
        val run = aPartyWith(burning(), TORCH, TORCH)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, burning())),
        )

        // When
        val burntOut = TORCH_RULES.sceneEntered(run).fold(run, DndState::apply)
        val fight = theDarkWith(burntOut.actors.getValue(PLAYER))
        val actual = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.LightUp(TORCH, "Torch", TORCHLIGHT)), rules = TORCH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only torch burnt out no light is offered to be lit`() {
        // Given
        val run = aPartyWith(burning(), TORCH)
        val expected = emptyList<String>()

        // When
        val burntOut = TORCH_RULES.sceneEntered(run).fold(run, DndState::apply)
        val fight = theDarkWith(burntOut.actors.getValue(PLAYER))
        val actual = requireNotNull(TORCH_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it == "tactic:light" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight underwater puts out the candle held burning and uses it up`() {
        // Given
        val expected = listOf(DndEvent.EffectEnded(PLAYER, burning().source, PLAYER), DndEvent.ItemUsed(PLAYER, CANDLE))

        // When
        val actual = lightingAsTheFightStarts(theRogueCarrying(CANDLE, effects = listOf(burning(glow = CANDLELIGHT))), aPassage('x', underwater = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting a lamp with a bonus action spends that and pours a flask into it`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(LAMP, OIL))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.ItemUsed(PLAYER, OIL)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, aLampBurning(OIL_HOURS))),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.LightUp(LAMP, "Lamp", LAMPLIGHT)), rules = TORCH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting a lamp with no flask left to fill it lights nothing`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(LAMP))
        val expected = listOf(Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)))

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.LightUp(LAMP, "Lamp", LAMPLIGHT)), rules = TORCH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent it is offered no light to light, and with only its action spent it still is`() {
        // Given
        val rows = listOf(
            Actor.Budget.Whole.copy(bonusAction = false),
            Actor.Budget.Whole.copy(action = false),
        )
        val expected = listOf(emptyList(), listOf("tactic:light"))

        // When
        val actual = rows.map { budget ->
            val fight = theDarkWith(theRogueCarrying(TORCH).copy(budget = budget))
            requireNotNull(TORCH_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it == "tactic:light" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `selling the lamp that burns puts its light out, where selling one of two lamps, or the oil, leaves it burning`() {
        // Given: what the rogue carries besides the lamp burning, and what it sells
        val rows = listOf(listOf(LAMP) to LAMP, listOf(LAMP, LAMP) to LAMP, listOf(LAMP, OIL) to OIL)
        val expected = listOf(emptyList(), listOf<Int?>(5), listOf<Int?>(5))

        // When
        val actual = rows.map { (carried, sold) ->
            val run = aPartyWith(aLampBurning(5), *carried.toTypedArray())
            val events = TORCH_RULES.runFrame(DndFrame.Sell(sold, DndFrame.ShopStep(0, TAMS_SHOP)), run, noDice()).events
            events.mapNotNull { (it as? Occurrence.Own)?.event }.fold(run, DndState::apply).fuelLeft()
        }

        // Then
        assertEquals(expected, actual)
    }
}

