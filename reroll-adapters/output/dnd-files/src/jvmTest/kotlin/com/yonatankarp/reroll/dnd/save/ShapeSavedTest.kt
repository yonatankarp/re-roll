package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block in another of its own shapes, as a save holds it (approved shape, #309 D38 SH1): the shape's name, from
// the printed action that shifted it, taken by the creature itself, until it is ended. Each read back as written is
// EveryKindSavedTest's; here, what is refused, each where it stands, and a shape the stat block doesn't print, which is
// the rules' to refuse as they look it up, read back.

private const val THE_EVENT = "save.log.0.events.1"

private const val THE_EFFECT = "$THE_EVENT.effect"

/** A shape on [actor] written with [modifier] after its kind, lasting [lasts], from [source], taken by [caster]. */
private fun aShapeOf(
    modifier: String = ""","name":"wolf"""",
    lasts: String = "UntilEnded",
    source: String = "printed@3",
    caster: String = "player",
    actor: String = "player",
) = """{"kind":"dnd5.5e:effectAdded","actor":"$actor","effect":{"source":"$source","caster":"$caster",""" +
    """"what":{"is":"changes","modifier":{"is":"shape"$modifier}},"lasts":"$lasts","endsOnDamage":false,"shaken":false}}"""

private fun malformed(read: SaveFormat.Read<*, *, *, *, *>): Boolean = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

/** The goblin warrior under [effects]. */
private fun theGoblinUnder(effects: List<ActiveEffect>) = DndState(
    listOf(
        Actor(
            THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, effects, Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, Monster.Id(GOBLIN_WARRIOR),
        ),
    ),
)

/** The shape named [name] from the Shape-Shift printed at [place], taken by [caster]. */
private fun aShape(name: String, place: Int = 3, caster: ActorId = THE_GOBLIN) =
    ActiveEffect(ActiveEffect.Source.ofPrinted(place), caster, ActiveEffect.What.Changes(Modifier.Shape(name)), ActiveEffect.Lasts.UntilEnded)

class ShapeSavedTest {
    @Test
    fun `a shape its stat block does not print reads back, for the rules to refuse as they look it up`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(state = theGoblinUnder(listOf(aShape("wolf")))))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(expected.save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape with an empty name or none is malformed at its name`() {
        // Given
        val expected = List(2) { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EFFECT.what.modifier.name")) }

        // When
        val actual = listOf(aShapeOf(""","name":"""""), aShapeOf("")).map { dndJsonSaves.read(aSaveTextWith(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape lasting while its caster concentrates is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EFFECT))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aShapeOf(lasts = "WhileConcentrating")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape from a spell or from a grapple a printed action made is malformed`() {
        // Given
        val expected = List(2) { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EFFECT)) }

        // When
        val actual = listOf("spell:srd52:spell/polymorph", "tactic:grapple@3").map { dndJsonSaves.read(aSaveTextWith(aShapeOf(source = it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape another creature gave is malformed where it is added`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aShapeOf(caster = "ally")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature holding a shape another creature gave is malformed`() {
        // Given
        val given = theGoblinUnder(listOf(aShape("wolf", caster = ActorId.PLAYER)))
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = given))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin taking a shape the player gave is malformed where it is added`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aShapeOf(caster = "player", actor = THE_GOBLIN.value)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character in a shape, which no stat block prints, is malformed`() {
        // Given
        val shaped = Actor(
            THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, listOf(aShape("wolf", caster = THE_ROGUE)), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_WOOD_ELF_THIEF, false, null,
        )
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(shaped))))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in two shapes at once is malformed`() {
        // Given
        val twice = theGoblinUnder(listOf(aShape("wolf"), aShape("hybrid", place = 4)))
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = twice))))

        // Then
        assertEquals(expected, actual)
    }
}
