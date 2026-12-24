package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.ALLY
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Danger Sense and Aura of Protection on any saving throw (SaveFeatureFixture). The fighter saves with Dexterity +1 and
// Wisdom +1; an aura's owner has Charisma +0, so its aura adds the least, 1.

private val PLAYER = ActorId.PLAYER

private fun aHero(vararg passives: Passive, id: ActorId = PLAYER, incapacitated: Boolean = false): Actor {
    val build = aFighterWith(*passives)
    val hero = if (id == PLAYER) thePlayerPlaying(build) else aCompanionPlaying(build, id)
    return hero.copy(effects = if (incapacitated) listOf(conditioned(Condition.Incapacitated)) else emptyList())
}

private fun aPlainAlly(): Actor = aCompanionPlaying(aFighterWith(), ALLY)

// The total of [saver]'s Wisdom save against DC 10 on a d20 of 8, in [state].
private fun DndState.wisdomTotalOf(saver: ActorId): Int? =
    actors.getValue(saver).rollSave(Ability.Wisdom, Dc.of(10), this, ARENA_RULEBOOK, ScriptedDice(listOf(8))).rolled?.total

class SaveAdvantageAndAuraTest {
    @Test
    fun `danger sense gives advantage on a dexterity save`() {
        // Given
        val expected = Saved(true, aSave(PLAYER, Ability.Dexterity, 15, 17, 18, setAside = 4), listOf(4, 17))

        // When
        val actual = saving(aHero(DANGER_SENSE), Ability.Dexterity, 15, 4, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `danger sense gives no advantage while its bearer is incapacitated`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Dexterity, 15, 4, 5), listOf(4))

        // When
        val actual = saving(aHero(DANGER_SENSE, incapacitated = true), Ability.Dexterity, 15, 4, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `danger sense gives no advantage on a wisdom save`() {
        // Given
        val expected = Saved(false, aSave(PLAYER, Ability.Wisdom, 15, 4, 5), listOf(4))

        // When
        val actual = saving(aHero(DANGER_SENSE), Ability.Wisdom, 15, 4, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage on saves with no incapacitated limit holds while incapacitated`() {
        // Given: as a gnome's cunning on Wisdom saves
        val cunning = Passive.SaveAdvantage(setOf(Ability.Wisdom), unlessIncapacitated = false)
        val expected = Saved(true, aSave(PLAYER, Ability.Wisdom, 15, 17, 18, setAside = 4), listOf(4, 17))

        // When
        val actual = saving(aHero(cunning, incapacitated = true), Ability.Wisdom, 15, 4, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection adds at least 1 to its owner's saves`() {
        // Given: 8 on the d20, Wisdom +1, the aura +1
        val expected = 10

        // When
        val actual = anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5)).wisdomTotalOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection adds to an ally's save within 10 feet and not beyond`() {
        // Given
        val expected = listOf(10, 9)

        // When
        val actual = listOf(Square(5, 7), Square(5, 8)).map { square ->
            anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aPlainAlly() to square).wisdomTotalOf(ALLY)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated owner's aura adds nothing to an ally's save`() {
        // Given
        val expected = 9

        // When
        val actual = anArena(aHero(AURA_OF_PROTECTION, incapacitated = true) to Square(5, 5), aPlainAlly() to Square(5, 6))
            .wisdomTotalOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection adds nothing to a foe's save`() {
        // Given: the goblin warrior saves with Wisdom -1
        val expected = 7

        // When
        val actual = anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aGoblin() to Square(5, 6)).wisdomTotalOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in two auras of protection takes only the best`() {
        // Given: a flat +3 aura beside the +1
        val strong = Passive.SaveAura(Formula(3, emptyList(), null), 10, null)
        val expected = 12

        // When
        val actual = anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aHero(strong, id = ALLY) to Square(5, 6)).wisdomTotalOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura widens at the level of its class and not before`() {
        // Given: an ally 25 feet away, the fighter at level 1
        val expected = listOf(10, 9)

        // When
        val actual = listOf(1, 2).map { level ->
            val aura = Passive.SaveAura(Formula(0, emptyList(), 1), 10, Passive.SaveAura.Wider("fighter", level, 30))
            anArena(aHero(aura) to Square(5, 5), aPlainAlly() to Square(5, 10)).wisdomTotalOf(ALLY)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside a fight an aura adds to its owner's saves alone`() {
        // Given
        val expected = listOf(10, 9)

        // When
        val state = DndState(listOf(aHero(AURA_OF_PROTECTION), aPlainAlly()))
        val actual = listOf(state.wisdomTotalOf(PLAYER), state.wisdomTotalOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection adds nothing to an ally behind total cover from its owner`() {
        // Given: walls on row 6 from column 3 to 7, between the owner on 5,5 and the ally on 5,7
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(3, 6), Square(4, 6), Square(5, 6), Square(6, 6), Square(7, 6)))
        val expected = listOf(9, 10)

        // When
        val actual = listOf(walls, terrainOf(List(30) { ".".repeat(30) })).map { terrain ->
            anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aPlainAlly() to Square(5, 7), terrain = terrain).wisdomTotalOf(ALLY)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an owner down at 0 hit points gives its aura to no one, itself included`() {
        // Given
        val expected = listOf(9, 9)

        // When
        val state = anArena(aHero(AURA_OF_PROTECTION).copy(hp = 0) to Square(5, 5), aPlainAlly() to Square(5, 6))
        val actual = listOf(state.wisdomTotalOf(ALLY), state.wisdomTotalOf(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection adds to a dying ally's death saving throw`() {
        // Given: 9 on the d20 and the aura's 1
        val expected = listOf(10, 9)

        // When
        val actual = listOf(Square(5, 6), Square(5, 9)).map { square ->
            val state = anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aPlainAlly().copy(hp = 0) to square)
            val rolled = state.actors.getValue(ALLY).deathSaving(state, ScriptedDice(listOf(9)), ARENA_RULEBOOK).first()
            ((rolled as Occurrence.Own).event as DndEvent.DeathSaveRolled).total
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aura of protection still reaches an ally past a goblin standing between, half cover alone`() {
        // Given: the goblin on 5,6 between the owner on 5,5 and the ally on 5,7
        val expected = 10

        // When
        val actual = anArena(aHero(AURA_OF_PROTECTION) to Square(5, 5), aGoblin() to Square(5, 6), aPlainAlly() to Square(5, 7))
            .wisdomTotalOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }
}
