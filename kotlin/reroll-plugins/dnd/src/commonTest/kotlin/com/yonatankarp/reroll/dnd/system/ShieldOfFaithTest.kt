package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Shield of Faith, for a cleric that learned it: offered with the Bonus Action and a level 1 slot left, the turn's slot
// not yet spent, at each of the cleric's side within 60 feet; cast, it spends the Bonus Action, the slot and the turn's
// slot, gives the cleric's hiding away, begins Concentration on it (ending any other), and raises the creature's Armor
// Class by 2 while the cleric keeps it, ten minutes at most. The same spell's bonus counts once however many cast it,
// while a bonus from another source adds to it. The level 1 cleric pregen knowing it after its other levelled spells
// on 5,5 at its 10 Hit Points, a fighter ally on 6,5, others where the test says, and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER
private val FAR = ActorId("far")
private val FARTHER = ActorId("farther")
private val SECOND_CLERIC = ActorId("cleric-2")

private const val SOF_KEY = "spell:srd52:spell/shield-of-faith"

private val SOURCE = ActiveEffect.Source.of(SOF_KEY)

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction)),
    slotSpent(1),
    THE_TURNS_SLOT,
)

/** The level 1 cleric pregen knowing Shield of Faith, as the player, with [budget] left and [effects] on it. */
private fun theFaithfulCleric(budget: Actor.Budget = Actor.Budget.Whole, effects: List<ActiveEffect> = emptyList()): Actor {
    val build = clericPregen(1, levelled = listOf(BLESS, CURE_WOUNDS, HEALING_WORD, GUIDING_BOLT, SHIELD_OF_FAITH)).built()
    return thePlayer(SRD_CLERIC, effects = effects).copy(build = build, hp = build.maxHp, budget = budget)
}

private fun theClericBeside(vararg others: Pair<Actor, Square>, cleric: Actor = theFaithfulCleric()) =
    anArena(cleric to Square(5, 5), anAlly() to Square(6, 5), *others, aGoblin() to Square(5, 3))

/** The ward the player's Shield of Faith leaves, running out a hundred rounds into the fight. */
private val WARD = ActiveEffect(
    SOURCE, PLAYER, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(2)), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(PLAYER, 101),
)

/** The same ward from a second cleric. */
private val SECOND_WARD = WARD.copy(caster = SECOND_CLERIC)

/** The ally's own Shield, cast with its Reaction: Armor Class 5 higher until its next turn starts. */
private val ITS_SHIELD = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/shield"), ALLY, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(5)),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

/**
 * A spell's two changes on the ally, as Haste leaves: Advantage on Dexterity saves, then Armor Class 2 higher, held as
 * long as the cleric's ward.
 */
private val HASTENED = listOf(Modifier.AdvantageOnSavesWith(Ability.Dexterity), Modifier.ArmorClassBonus(2)).map {
    ActiveEffect(
        ActiveEffect.Source.of("spell:srd52:spell/haste"), PLAYER, ActiveEffect.What.Changes(it), ActiveEffect.Lasts.WhileConcentrating,
        ActiveEffect.RunsOut(PLAYER, 101),
    )
}

/** The cleric and a second cleric beside it, the ally with [wards] on it, and a goblin beside the ally. */
private fun theWardedAlly(vararg wards: ActiveEffect) = anArena(
    theFaithfulCleric() to Square(5, 5), anAlly().copy(effects = wards.toList()) to Square(6, 5),
    anAlly(SECOND_CLERIC) to Square(7, 5), aGoblin() to Square(6, 4),
)

private fun faithOffered(fight: DndState) =
    requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith(SOF_KEY) }

private fun DndState.shielded(target: ActorId) =
    ARENA_RULES.runFrame(castingAt(SHIELD_OF_FAITH.id, target), this, ScriptedDice(emptyList())).events

class ShieldOfFaithTest {
    @Test
    fun `it is offered at each of the cleric's side within 60 feet, in the initiative order`() {
        // Given
        val fight = theClericBeside(anAlly(FAR) to Square(17, 5), anAlly(FARTHER) to Square(18, 5))
        val expected = listOf(castAt(SOF_KEY, PLAYER, "10 HP"), castAt(SOF_KEY, ALLY, "12 HP"), castAt(SOF_KEY, FAR, "12 HP"))

        // When
        val actual = faithOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent it is not offered`() {
        // Given
        val fight = theClericBeside(cleric = theFaithfulCleric(budget = Actor.Budget.Whole.without(Actor.Budget.Part.BonusAction)))
        val expected = emptyList<Option>()

        // When
        val actual = faithOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the turn's slot spent it is not offered`() {
        // Given
        val fight = theClericBeside().after(listOf(THE_TURNS_SLOT))
        val expected = emptyList<Option>()

        // When
        val actual = faithOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast at the ally it begins concentration and wards the ally`() {
        // Given
        val expected = PAID + listOf(Occurrence.Own(DndEvent.ConcentrationStarted(PLAYER, SOURCE)), Occurrence.Own(DndEvent.EffectAdded(ALLY, WARD)))

        // When
        val actual = theClericBeside().shielded(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast while blessing it ends the blessing's concentration first`() {
        // Given
        val blessing = theClericBeside().played(DndFrame.CastAt(PLAYER, BLESS.id, null, listOf(ALLY))).state
        val expected = listOf(DndEvent.ConcentrationEnded(PLAYER), DndEvent.ConcentrationStarted(PLAYER, SOURCE))

        // When
        val actual = blessing.shielded(PLAYER).filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filter { it is DndEvent.ConcentrationEnded || it is DndEvent.ConcentrationStarted }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the blessing ends on the ally once the cleric shields itself`() {
        // Given
        val blessing = theClericBeside().played(DndFrame.CastAt(PLAYER, BLESS.id, null, listOf(ALLY))).state
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = blessing.played(castingAt(SHIELD_OF_FAITH.id, PLAYER)).state.actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warded ally's armor class is 13, so a goblin's 11 misses`() {
        // Given
        val fight = anArena(theFaithfulCleric() to Square(5, 5), anAlly().copy(effects = listOf(WARD)) to Square(6, 5), aGoblin() to Square(6, 4))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 7, 11, ALLY, 13, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 7).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ward ends once the cleric's concentration does`() {
        // Given
        val fight = theClericBeside().played(castingAt(SHIELD_OF_FAITH.id, ALLY)).state
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = ARENA_RULES.applyEvent(fight, DndEvent.ConcentrationEnded(PLAYER)).actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `warded by two clerics the ally's armor class is still 13, so a goblin's 13 hits`() {
        // Given
        val fight = theWardedAlly(WARD, SECOND_WARD)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 9, 13, ALLY, 13, A_HIT))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 9).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `warded by its own shield of faith and shield the ally's armor class is 18, so a goblin's 17 misses`() {
        // Given
        val fight = theWardedAlly(WARD.copy(caster = ALLY), ITS_SHIELD)
        val expected = listOf(reported(GOBLIN, SCIMITAR, 13, 17, ALLY, 18, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 13).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell raising the ally's armor class beside another change still raises it to 13, so a goblin's 12 misses`() {
        // Given
        val fight = theWardedAlly(*HASTENED.toTypedArray())
        val expected = listOf(reported(GOBLIN, SCIMITAR, 8, 12, ALLY, 13, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 8).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `warded by the cleric and a spell raising its armor class as much, the ally's armor class is 15, so a goblin's 14 misses`() {
        // Given
        val fight = theWardedAlly(WARD, *HASTENED.toTypedArray())
        val expected = listOf(reported(GOBLIN, SCIMITAR, 10, 14, ALLY, 15, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 10).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `warded by two clerics, the second's ward keeps the ally's armor class at 13 once the first's concentration ends`() {
        // Given
        val fight = ARENA_RULES.applyEvent(theWardedAlly(WARD, SECOND_WARD), DndEvent.ConcentrationEnded(PLAYER))
        val expected = listOf(reported(GOBLIN, SCIMITAR, 8, 12, ALLY, 13, A_MISS))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, ALLY, 8).events

        // Then
        assertEquals(expected, actual)
    }
}
