package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.formula.FakeNumbers
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero who sees nothing in the dark lights what it carries as a fight starts there, lights it with a Bonus Action and
// puts it out with the Utilize action; it burns in hand, shedding its light round its bearer, which a spell's Darkness
// outshines.

private val PLAYER = ActorId.PLAYER

private val THE_ROGUES_SQUARE = Square(5, 5)

/** A fight on [UNLIT_GROUND], [rogue] on 5,5 and a goblin far off, the rogue's turn. */
private fun theDarkWith(rogue: Actor) = anArena(rogue to THE_ROGUES_SQUARE, aGoblin() to FAR_OFF, terrain = UNLIT_GROUND)

/** Each action it knows, with the sides of the dice each of its damages rolls. */
private fun Actor.swings() = knownActions(TORCH_RULEBOOK).map { action ->
    action.id to action.attack.damage.map { damage ->
        SeededDice(RngState.fromSeed("swing")).also { damage.amount.roll(FakeNumbers(), it, 1) }.rolls.map { it.below }
    }
}

/** The ids of the options the turn going on offers that light a light or put it out. */
private fun List<Option>.lighting() =
    map { it.id.value }.filter { it == "tactic:light" || it == "tactic:douse" }

/** The ids of the options [this] creature has of lighting a light or putting it out in [fight]. */
private fun Actor.lightingIn(fight: DndState) = listOfNotNull(lightingOffered(fight, TORCH_RULEBOOK), dousingOffered).map { it.option }.lighting()

class CarriedLightTest {
    @Test
    fun `a hero who sees nothing in the dark enters a dark fight with the torch it carries lit`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, burning()))

        // When
        val actual = lightsLitAsTheFightStarts(theRogueCarrying(TORCH), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first light it carries is the one it lights`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, aLampBurning()))

        // When
        val actual = lightsLitAsTheFightStarts(theRogueCarrying(LAMP, TORCH, OIL), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp carried with no oil is passed over for the torch carried after it`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, burning()))

        // When
        val actual = lightsLitAsTheFightStarts(theRogueCarrying(LAMP, TORCH), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp or a hooded lantern carried with no oil lights nothing`() {
        // Given
        val oilBurners = listOf(LAMP, HOODED_LANTERN)
        val expected = oilBurners.map { emptyList<DndEvent.EffectAdded>() }

        // When
        val actual = oilBurners.map { lightsLitAsTheFightStarts(theRogueCarrying(it), aPassage('x')) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hooded lantern carried with oil is lit`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, burning(glow = LANTERNLIGHT, fuelLeft = OIL_HOURS)))

        // When
        val actual = lightsLitAsTheFightStarts(theRogueCarrying(HOODED_LANTERN, OIL), aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no tinderbox neither the fight's start nor a bonus action lights the torch`() {
        // Given
        val rogue = theRogueCarrying(TORCH, withATinderbox = false)
        val expected = listOf(emptyList<Any>(), emptyList())

        // When
        val actual = listOf(
            lightsLitAsTheFightStarts(rogue, aPassage('x')),
            rogue.lightingIn(theDarkWith(rogue)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in dim light starts with the torch lit too`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, burning()))

        // When
        val actual = lightsLitAsTheFightStarts(theRogueCarrying(TORCH), aPassage('d'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no light is lit in bright light, by a hero who sees in the dark, holding a shield, dying, underwater or with none carried`() {
        // Given
        val rows = mapOf(
            "in bright light" to (theRogueCarrying(TORCH) to aPassage('.')),
            "by a hero who sees in the dark" to (theDragonbornWithATorch() to aPassage('x')),
            "by a hero holding a shield" to (theRogueCarrying(TORCH, SHIELD_ITEM) to aPassage('x')),
            "underwater" to (theRogueCarrying(TORCH) to aPassage('x', underwater = true)),
            "by a hero dying at 0 hit points" to (theRogueCarrying(TORCH).copy(hp = 0) to aPassage('x')),
            "with no light carried" to (theRogueCarrying() to aPassage('x')),
        )
        val expected = rows.mapValues { emptyList<DndEvent.EffectAdded>() }

        // When
        val actual = rows.mapValues { (_, row) -> lightsLitAsTheFightStarts(row.first, row.second) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the torch it holds lights the ground round it, bright 20 feet and dim 20 feet past that`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(TORCH, effects = listOf(burning())))
        val expected = listOf(Light.Bright, Light.Dim, Light.Dark)

        // When
        val actual = listOf(Square(9, 5), Square(13, 5), Square(14, 5)).map(fight::lightAt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in the dark it may light the torch it carries with a bonus action, and holding it lit may put it out`() {
        // Given
        val expected = listOf(listOf("tactic:light"), listOf("tactic:douse"))

        // When
        val actual = listOf(
            theDarkWith(theRogueCarrying(TORCH)),
            theDarkWith(theRogueCarrying(TORCH, effects = listOf(burning()))),
        ).map { requireNotNull(TORCH_RULES.nextDecision(it)).options.lighting() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered no light to light in bright light, holding a shield, or carrying none`() {
        // Given
        val rows = listOf(
            anArena(theRogueCarrying(TORCH) to THE_ROGUES_SQUARE, aGoblin() to FAR_OFF),
            theDarkWith(theRogueCarrying(TORCH, SHIELD_ITEM)),
            theDarkWith(theRogueCarrying()),
        )
        val expected = rows.map { emptyList<String>() }

        // When
        val actual = rows.map { requireNotNull(TORCH_RULES.nextDecision(it)).options.lighting() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting the torch spends the bonus action and leaves it burning in hand`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(TORCH))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.EffectAdded(PLAYER, burning())),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.LightUp(TORCH, "Torch", TORCHLIGHT)), rules = TORCH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting the torch out spends the action, ends its light and uses the torch up`() {
        // Given
        val fight = theDarkWith(theRogueCarrying(TORCH, effects = listOf(burning())))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.EffectEnded(PLAYER, burning().source, PLAYER)),
            Occurrence.Own(DndEvent.ItemUsed(PLAYER, TORCH)),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, TurnChoice.Douse), rules = TORCH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's darkness outshines the torch where it falls and leaves it burning`() {
        // Given: an ally's darkness 15 feet round 5,9, four squares south of the rogue
        val caster = anAlly(ALLY).copy(effects = listOf(darkenedFrom(Square(5, 9)).copy(caster = ALLY)))
        val fight = anArena(theRogueCarrying(TORCH, effects = listOf(burning())) to THE_ROGUES_SQUARE, caster to Square(20, 20), terrain = UNLIT_GROUND)
        val expected = listOf(Light.Dark, Light.Bright, listOf(burning()))

        // When
        val actual = listOf(fight.lightAt(Square(5, 7)), fight.lightAt(Square(5, 4)), fight.actors.getValue(PLAYER).effects)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the torch burns its longsword is swung in one hand, as beside a shield`() {
        // Given
        val longsword = srdItem("longsword")
        val expected = thePlayer(SRD_ROGUE).copy(inventory = Actor.Inventory(listOf(longsword, SHIELD_ITEM), emptyList()))
            .swings()

        // When
        val actual = thePlayer(SRD_ROGUE, listOf(burning())).copy(inventory = Actor.Inventory(listOf(longsword, TORCH), emptyList()))
            .swings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the torch burns its shortbow, which takes two hands, is not shot`() {
        // Given
        val expected = theRogueCarrying().copy(inventory = Actor.Inventory(listOf(srdItem("shortsword")), emptyList()))
            .swings()

        // When
        val actual = theRogueCarrying(effects = listOf(burning()))
            .copy(inventory = Actor.Inventory(listOf(srdItem("shortsword"), srdItem("shortbow"), TORCH), emptyList()))
            .swings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the torch burns no second shortsword is swung off-hand`() {
        // Given
        val rows = listOf(thePlayer(SRD_ROGUE), thePlayer(SRD_ROGUE, listOf(burning())))
        val expected = listOf(listOf("tactic:offhand|goblin|weapon:srd52:item/shortsword"), emptyList())

        // When
        val actual = rows.map { rogue ->
            aPlayerAfterItsAttack(rogue, listOf("shortsword", "shortsword"), SHORTSWORD_SWUNG).offeredTurn()
                .map { it.id.value }.filter { it.startsWith("tactic:offhand") }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield stowed in the pack leaves a hand for the torch`() {
        // Given
        val rogue = theRogueCarrying(SHIELD_ITEM, TORCH).let { it.copy(inventory = Actor.Inventory(it.inventory.items, listOf(SHIELD_ITEM))) }
        val expected = listOf(DndEvent.EffectAdded(PLAYER, burning()))

        // When
        val actual = lightsLitAsTheFightStarts(rogue, aPassage('x'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater no light is offered to be lit, where in the dark above the one lit as the fight started may be put out`() {
        // Given
        val expected = listOf(listOf("tactic:douse"), emptyList())

        // When
        val actual = listOf(aPassage('x'), aPassage('x', underwater = true)).map { passage ->
            val fight = DndState(listOf(theRogueCarrying(TORCH))).fighting(passage, "passage", TORCH_RULES)
            fight.actors.getValue(PLAYER).lightingIn(fight)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe hampered in bright light rolls its initiative hampered by the torch lit as the fight starts`() {
        // Given: the goblin 15 feet off, in the torch's Bright Light; the rogue rolls 15, the goblin 12 and 9
        val expected = listOf(listOf(d20(15), d20(12), d20(9)), listOf(d20(15), d20(12)))

        // When
        val actual = listOf(theRogueCarrying(TORCH), theRogueCarrying()).map { rogue ->
            initiativeRolledAsTheFightStarts(rogue, aPassage('x', monster = LIGHT_SHY, monsterAt = Square(3, 1)), 15, 12, 9)
        }

        // Then
        assertEquals(expected, actual)
    }
}
