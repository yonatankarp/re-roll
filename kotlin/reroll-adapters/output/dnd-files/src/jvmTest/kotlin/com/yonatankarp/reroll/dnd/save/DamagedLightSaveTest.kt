package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding a light or a breath no run could have left: a turn offering to light an item that sheds no light, a
// light or darkness reaching farther than across the largest battlemap (60 squares, 300 feet), a light from neither a
// spell nor a light held in hand, a light burning less than an hour of fuel or a spell's light burning any, and a
// breath held that never runs out. Each is refused as malformed, never read into a fight the rules cannot reckon. So
// is a light held burning that no item its bearer carries sheds, and a torch or candle burning no hour, or more than
// its own.

/** The torch the turn offers to light, as a save of it writes the choice. */
private const val THE_TORCH = """"item":"srd52:item/torch""""

/** The Light spell's glow on the player, as a save of every kind of state writes it. */
private const val THE_SPELLS_GLOW = """"glow":{"is":"shining","bright":20,"dim":10}"""

/** The source of the light the player holds in hand, as a save of every kind of state writes it. */
private const val THE_HELD_LIGHTS_SOURCE = """"source":"light","caster":"player","what":{"is":"changes","modifier":{"is":"lit""""

/** The lamp an ally holds burning, with its fuel left, as a save of every kind of state writes it. */
private const val THE_LAMPS_FUEL = """"glow":{"is":"shining","bright":15,"dim":30},"fuelLeft":6"""

/** The oil the player's lamp, put out, keeps, as a save of every kind of state writes it. */
private const val THE_LAMPS_OIL_KEPT = """"fuelKept":{"srd52:item/lamp":4}"""

/** The light of the candle the player carries and holds burning, as a save of every kind of state writes it. */
private const val THE_HELD_CANDLELIGHT = THE_HELD_LIGHTS_SOURCE + ""","glow":{"is":"shining","bright":5,"dim":5}"""

/** The hour of burning left to the candle the player holds burning, as a save of every kind of state writes it. */
private const val THE_CANDLES_HOUR = THE_HELD_CANDLELIGHT + ""","fuelLeft":1"""

/** The same light shedding a hooded lantern's light, which the player carries no lantern to shed. */
private const val THE_HELD_LANTERNLIGHT = THE_HELD_LIGHTS_SOURCE + ""","glow":{"is":"shining","bright":30,"dim":30}"""

/** Where the player is in a save of every kind of state, as a damaged save's flaw names it. */
private const val THE_PLAYER_IN_THE_STATE = "save.log.0.events.0.state.system.actors.0"

/** The source of the Light spell's light on the player, as a save of every kind of state writes it. */
private const val THE_SPELLS_SOURCE = """"source":"spell:srd52:spell/light""""

/** When the player's held breath runs out, as a save of every kind of state writes it. */
private const val THE_BREATH_RUNNING_OUT = """"what":{"is":"holdingBreath"},"lasts":"UntilEnded","runsOut":{"actor":"player","round":31},"""

/** A save of every kind of state with [old], which it writes once, written as [new]. */
private fun everyStateWith(old: String, new: String): SavedText {
    val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
    require(text.split(old).size == 2) { "The save writes $old once" }
    return SavedText(text.replace(old, new))
}

/** A save waiting on the player's turn offering to light the torch, with [THE_TORCH] written as [item]. */
private fun aTurnOfferingToLight(item: String): SavedText {
    val turn = TurnOf(ActorId.PLAYER, listOf(TurnChoice.LightUp(A_TORCH, "Torch", TORCHLIGHT), TurnChoice.Pass))
    val text = dndJsonSaves.write(aSaveHolding(resumes = listOf(turn))).text
    require(text.split(THE_TORCH).size == 2) { "The save writes the torch once" }
    return SavedText(text.replace(THE_TORCH, item))
}

/** The light of the Light spell [caster] cast, from [source], as a creature holds it. */
private fun aSpellsLight(caster: ActorId, source: ActiveEffect.Source = ActiveEffect.Source.ofSpell(LIGHT.id)) = ActiveEffect(
    source, caster, ActiveEffect.What.Changes(Modifier.Lit(Glow.Shining(20, 20), null, Spell.Level.of(0))), ActiveEffect.Lasts.UntilEnded,
)

/** The ally, playing [build] and holding [light], alone in a state saved and read again. */
private fun theAllyHolding(light: ActiveEffect, build: CharacterBuild): SaveFormat.Read<*, *, *, *, *> {
    val ally = Actor(
        THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, listOf(light), Actor.Exhaustion.of(0), Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build, false, null,
    )
    return dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(ally)))))
}

/** A hero of the light bearer's first level, knowing Light. */
private val A_HERO_KNOWING_LIGHT = buildOf(levels = listOf(level(A_LIGHT_BEARER, spells(LIGHT)))).built()

/** Whether [read] was refused as malformed. */
private fun malformed(read: SaveFormat.Read<*, *, *, *, *>): Boolean = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

class DamagedLightSaveTest {
    @Test
    fun `a turn offering to light the torch or the lamp is read with the name and light the content gives each`() {
        // Given: the turn as saved names each otherwise and sheds otherwise
        val saved = TurnOf(
            ActorId.PLAYER,
            listOf(TurnChoice.LightUp(A_TORCH, "Brand", Glow.Shining(1, 1)), TurnChoice.LightUp(A_LAMP, "Glim", Glow.Shining(1, 1)), TurnChoice.Pass),
        )
        val read = TurnOf(
            ActorId.PLAYER,
            listOf(TurnChoice.LightUp(A_TORCH, "Torch", TORCHLIGHT), TurnChoice.LightUp(A_LAMP, "Lamp", LAMPLIGHT), TurnChoice.Pass),
        )
        val expected = SaveFormat.Read.Saved(aSaveHolding(resumes = listOf(read)))

        // When
        val actual = dndJsonSaves.read(SavedText(dndJsonSaves.write(aSaveHolding(resumes = listOf(saved))).text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn offering to light rope, which sheds no light, or an item the content doesn't hold is malformed`() {
        // Given
        val items = listOf(""""item":"srd52:item/rope"""", """"item":"srd52:item/no-such-thing"""")
        val expected = items.map { true }

        // When
        val actual = items.map { malformed(dndJsonSaves.read(aTurnOfferingToLight(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light reaching 300 feet, across the largest map, reads and one reaching 301 is malformed`() {
        // Given
        val glows = listOf(150 to 150, 150 to 151)
        val expected = listOf(false, true)

        // When
        val actual = glows.map { (bright, dim) ->
            malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_GLOW, """"glow":{"is":"shining","bright":$bright,"dim":$dim}""")))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkness reaching 301 feet is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(""""glow":{"is":"darkness","radius":15}""", """"glow":{"is":"darkness","radius":301}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light of no spell level from anything but a light held in hand is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_HELD_LIGHTS_SOURCE, THE_HELD_LIGHTS_SOURCE.replace("\"light\"", "\"lamp\""))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light of a spell level whose source names no content is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_SOURCE, """"source":"light"""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a breath held that never runs out is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(
            dndJsonSaves.read(everyStateWith(THE_BREATH_RUNNING_OUT, """"what":{"is":"holdingBreath"},"lasts":"UntilEnded",""")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player holding burning the candle it carries is read as it was saved`() {
        // Given
        val saved = aSaveHolding(state = EVERY_STATE)
        val expected = SaveFormat.Read.Saved(saved)

        // When
        val actual = dndJsonSaves.read(SavedText(dndJsonSaves.write(saved).text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player holding a lantern burning while it carries a candle and a lamp and no lantern is refused at the player`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_PLAYER_IN_THE_STATE))

        // When
        val actual = dndJsonSaves.read(everyStateWith(THE_HELD_CANDLELIGHT, THE_HELD_LANTERNLIGHT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player holding a light as bright as its candle's but reaching farther is refused at the player`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_PLAYER_IN_THE_STATE))

        // When
        val actual = dndJsonSaves.read(everyStateWith(THE_HELD_CANDLELIGHT, THE_HELD_CANDLELIGHT.replace("\"dim\":5", "\"dim\":10")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally holding a candle burning that it carries is read, and one carrying none is refused at the ally`() {
        // Given: the thief holding a candle's light, carrying a candle or nothing that sheds it
        val candlelight = ActiveEffect(
            CARRIED_LIGHT, THE_ROGUE, ActiveEffect.What.Changes(Modifier.Lit(CANDLELIGHT, null, null, fuelLeft = 1)), ActiveEffect.Lasts.UntilEnded,
        )
        val carried = listOf(listOf(A_CANDLE), emptyList())
        val expected = listOf(false, true)

        // When
        val actual = carried.map { items ->
            val thief = Actor(
                THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, listOf(candlelight), Actor.Exhaustion.of(0), Actor.Budget.Whole,
                emptyList(), Actor.Spent.Nothing, Actor.Inventory(items, emptyList()), A_WOOD_ELF_THIEF, false, null,
            )
            malformed(dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(thief))))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp burning an hour of fuel, or a flask's six, reads, and one burning none or more than a flask holds is malformed`() {
        // Given
        val fuel = listOf(1, 6, 0, 7)
        val expected = listOf(false, false, true, true)

        // When
        val actual = fuel.map { left ->
            malformed(dndJsonSaves.read(everyStateWith(THE_LAMPS_FUEL, THE_LAMPS_FUEL.replace("\"fuelLeft\":6", "\"fuelLeft\":$left"))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's light burning fuel is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_GLOW, "$THE_SPELLS_GLOW,\"fuelLeft\":6")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a candle burning its hour reads, and one burning none, more than its hour, or with no burn time written is malformed`() {
        // Given
        val rows = listOf(""","fuelLeft":1""", ""","fuelLeft":0""", ""","fuelLeft":2""", "")
        val expected = listOf(false, true, true, true)

        // When
        val actual = rows.map { left -> malformed(dndJsonSaves.read(everyStateWith(THE_CANDLES_HOUR, THE_HELD_CANDLELIGHT + left))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally holding the light of a light spell it knows and cast, freely or not, is read`() {
        // Given
        val sources = listOf(ActiveEffect.Source.ofSpell(LIGHT.id), ActiveEffect.Source.ofSpell(LIGHT.id, free = true))
        val expected = sources.map { false }

        // When
        val actual = sources.map { malformed(theAllyHolding(aSpellsLight(THE_ROGUE, it), A_HERO_KNOWING_LIGHT)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save after the thief's torch burns out going on to the next scene reads, with neither the torch nor its light`() {
        // Given: the thief holding its only torch burning, with its last hour left
        val torchlight = ActiveEffect(
            CARRIED_LIGHT, THE_ROGUE, ActiveEffect.What.Changes(Modifier.Lit(TORCHLIGHT, null, null, fuelLeft = 1)), ActiveEffect.Lasts.UntilEnded,
        )
        val thief = Actor(
            THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, listOf(torchlight), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(listOf(A_TORCH), emptyList()), A_WOOD_ELF_THIEF, false, null,
        )
        val before = DndState(listOf(thief))
        val after = DndSystem(THE_CONTENT).sceneEntered(before).fold(before, DndState::apply)
        val expected = Triple(SaveFormat.Read.Saved(aSaveHolding(state = after)), true, true)

        // When
        val read = dndJsonSaves.read(SavedText(dndJsonSaves.write(aSaveHolding(state = after)).text))
        val burntOut = after.actors.getValue(THE_ROGUE)
        val actual = Triple(read, burntOut.effects.isEmpty(), burntOut.inventory.items.isEmpty())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally holding the light of a light spell it doesn't know is refused`() {
        // Given
        val expected = true

        // When
        val actual = malformed(theAllyHolding(aSpellsLight(THE_ROGUE), A_WOOD_ELF_THIEF))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally holding the light of a light spell another cast is refused, though it knows the spell`() {
        // Given
        val expected = true

        // When
        val actual = malformed(theAllyHolding(aSpellsLight(ActorId.PLAYER), A_HERO_KNOWING_LIGHT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `oil kept in a lamp put out reads up to a flask's six hours, and is malformed at none, past a flask, or in what keeps no oil`() {
        // Given: the lamp's six and seven hours and none, the candle it carries, which burns no oil, a hooded lantern, which
        // burns oil, that it doesn't carry, and rope
        val kept = listOf(
            """"srd52:item/lamp":6""", """"srd52:item/lamp":7""", """"srd52:item/lamp":0""", """"srd52:item/candle":1""",
            """"srd52:item/lantern-hooded":1""", """"srd52:item/rope":1""",
        )
        val expected = listOf(false, true, true, true, true, true)

        // When
        val actual = kept.map { malformed(dndJsonSaves.read(everyStateWith(THE_LAMPS_OIL_KEPT, """"fuelKept":{$it}"""))) }

        // Then
        assertEquals(expected, actual)
    }
}
