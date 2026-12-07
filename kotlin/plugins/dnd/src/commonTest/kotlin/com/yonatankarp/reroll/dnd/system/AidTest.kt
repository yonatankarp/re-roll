package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.Spell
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

// Aid, a Life cleric's level 2 spell always prepared: offered with the action and a level 2 slot left as a choice of up
// to three of the cleric's side within 30 feet, the dying included; cast, it spends the action, the slot and the turn's
// slot, gives the cleric's hiding away, then for each picked in turn raises its Hit Point maximum by 5 until the fight
// ends (once however often it is cast on it) and heals it 5 and Disciple of Life's 2 and the slot's level, at most the
// room the raised maximum leaves; one that can't regain Hit Points is only raised. The level 3 Life cleric pregen on 5,5
// at 20 of its 24 Hit Points, a fighter ally at 3 on 6,5, a dying one on 7,5, an unhurt one 30 feet off on 11,5, one 35
// feet off on 12,5, and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER
private val DYING = ActorId("ally-2")
private val UNHURT = ActorId("ally-3")
private val FAR = ActorId("far")

private val AID_KEY = "spell:srd52:spell/aid"
private val AID_OFFER = castOption(AID_KEY, "pick", "choose up to 3 targets")

private val UNHEALABLE = ActiveEffect(ActiveEffect.Source.of("test:x"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)

private val PAID = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
    slotSpent(2),
    THE_TURNS_SLOT,
)

private fun theAidedParty(cleric: Actor = theLifeCleric(hp = 20), ally: Actor = anAlly(hp = 3)) = anArena(
    cleric to Square(5, 5),
    ally to Square(6, 5),
    anAlly(DYING, hp = 0) to Square(7, 5),
    anAlly(UNHURT) to Square(11, 5),
    anAlly(FAR) to Square(12, 5),
    aGoblin() to Square(5, 3),
)

/** Aid's raise of [target]'s Hit Point maximum, cast by the player. */
private fun raised(target: ActorId) = Occurrence.Own(DndEvent.EffectAdded(target, aidFrom()))

/** What the player's Aid leaves on a creature. */
private fun aidFrom(caster: ActorId = PLAYER) =
    ActiveEffect(ActiveEffect.Source.of(AID_KEY), caster, ActiveEffect.What.Changes(Modifier.MaxHpBonus(5)), ActiveEffect.Lasts.UntilEnded)

private fun aidOffered(fight: DndState) = requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith(AID_KEY) }

private fun aidingThe(picked: List<ActorId>) = DndFrame.CastAt(PLAYER, AID.id, null, picked)

private fun DndState.aided(picked: List<ActorId>) = ARENA_RULES.runFrame(aidingThe(picked), this, ScriptedDice(emptyList())).events

/** What the rules pick next for the player choosing whom Aid strikes, having [picked] those. */
private fun DndState.picking(picked: List<ActorId> = emptyList()): Option.Id =
    PARTY_RULES.decidePolicy(askedBy(choosingTargets(AID.id, picked)), this, noDice())

class AidTest {
    @Test
    fun `a level 3 life cleric may choose up to three to aid`() {
        // Given
        val fight = theAidedParty()
        val expected = listOf(AID_OFFER)

        // When
        val actual = aidOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its level 2 slots spent it may not`() {
        // Given
        val fight = theAidedParty(cleric = theLifeCleric(hp = 20, spent = slotsSpent(2 to 2)))
        val expected = emptyList<Option>()

        // When
        val actual = aidOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only its level 1 slots spent it still may`() {
        // Given
        val fight = theAidedParty(cleric = theLifeCleric(hp = 20, spent = slotsSpent(1 to 4)))
        val expected = listOf(AID_OFFER)

        // When
        val actual = aidOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent it may not`() {
        // Given
        val fight = theAidedParty(cleric = theLifeCleric(hp = 20, budget = Actor.Budget.Whole.without(Actor.Budget.Part.Action)))
        val expected = emptyList<Option>()

        // When
        val actual = aidOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric of no domain may not`() {
        // Given
        val fight = theAidedParty(cleric = theClericAt(3, hp = 20))
        val expected = emptyList<Option>()

        // When
        val actual = aidOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing whom to aid offers each of its side within 30 feet, the dying included`() {
        // Given
        val fight = theAidedParty()
        val candidates = listOf(PickTargets.Candidate(PLAYER, 20), PickTargets.Candidate(ALLY, 3), PickTargets.Candidate(DYING, 0), PickTargets.Candidate(UNHURT, 12))
        val expected = Played(emptyList(), fight, PickTargets(PLAYER, Picking.OfSpell(AID.id, null), candidates, 3, false, emptyList()))

        // When
        val actual = fight.played(castingSpell(AID.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast on three it raises and heals each in turn by 5, disciple of life's 2 and the slot's 2`() {
        // Given
        val expected = PAID + listOf(raised(PLAYER), regained(PLAYER, 9), raised(ALLY), regained(ALLY, 9), raised(DYING), regained(DYING, 9))

        // When
        val actual = theAidedParty().aided(listOf(PLAYER, ALLY, DYING))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unhurt ally is healed only the 5 the raise gives it room for`() {
        // Given
        val expected = PAID + listOf(raised(UNHURT), regained(UNHURT, 5))

        // When
        val actual = theAidedParty().aided(listOf(UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that can't regain hit points is only raised`() {
        // Given
        val expected = PAID + raised(ALLY)

        // When
        val actual = theAidedParty(ally = anAlly(hp = 3).copy(effects = listOf(UNHEALABLE))).aided(listOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden cleric gives itself away once it has paid`() {
        // Given
        val expected = PAID + HIDING_GIVEN_AWAY + listOf(raised(ALLY), regained(ALLY, 9))

        // When
        val actual = theAidedParty(cleric = theLifeCleric(hp = 20, effects = hiding(PLAYER))).aided(listOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aided ally has a hit point maximum of 17`() {
        // Given
        val aided = theAidedParty().played(aidingThe(listOf(ALLY))).state
        val expected = 17

        // When
        val actual = aided.actors.getValue(ALLY).maxHp(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aided twice its maximum is raised only once, so the second heals only to 17`() {
        // Given
        val aided = theAidedParty().played(aidingThe(listOf(ALLY))).state
        val expected = regained(ALLY, 5) to 17

        // When
        val actual = aided.played(aidingThe(listOf(ALLY))).let { it.events.last() to it.state.actors.getValue(ALLY).maxHp(PARTY_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight's end takes the raise away and leaves the cleric its hit points`() {
        // Given
        val aided = theAidedParty().played(aidingThe(listOf(PLAYER))).state
        val expected = 29 to 24

        // When
        val actual = ARENA_RULES.applyEvent(aided, DndEvent.CombatEnded).actors.getValue(PLAYER).let { it.hp to it.maxHp(PARTY_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aid the one standing with the fewest hit points first`() {
        // Given
        val fight = theAidedParty()
        val expected = Option.Id("+ally")

        // When
        val actual = fight.picking()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then the next fewest, passing over the dying`() {
        // Given
        val fight = theAidedParty()
        val expected = Option.Id("+ally-3")

        // When
        val actual = fight.picking(listOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then the cleric itself, with three picked casting it next`() {
        // Given
        val fight = theAidedParty()
        val expected = Option.Id("+player")

        // When
        val actual = fight.picking(listOf(ALLY, UNHURT))

        // Then
        assertEquals(expected, actual)
    }
}
