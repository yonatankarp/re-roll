package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Shield cast on being targeted by Magic Missile: the spell mender's Bolt (SureFixture, its Magic Missile: three darts of
// 1d4 + 1 Force) from 5,1 on its turn at the wizard (Shield and Magic Missile, 8 Hit Points at level 1) 20 feet south on
// 5,5, and the wizard's own darts at a rival wizard of the other side; and the veiler's Spark (VeilFixture, a spell
// that is not Magic Missile: 1d4 + 1 Force), which Shield does not answer.

private val PLAYER = ActorId.PLAYER
private val MENDER = ActorId("mender")
private val RIVAL = ActorId("rival")
private val BOLT_AT_THE_WIZARD = Option.Id("monster:1|player")
private val BOLT_AT_THE_ALLY = Option.Id("monster:1|ally")
private val SPARK_AT_THE_WIZARD = Option.Id("monster:3|player")
private val VEILER = ActorId("veiler")

private fun theSpellMender() = fighter(MENDER, Actor.Side.Enemy, hp = 30, statBlock = A_SPELL_MENDER)

private fun theVeilerFacing(wizard: Actor): DndState =
    anArena(fighter(VEILER, Actor.Side.Enemy, hp = 30, statBlock = A_VEILER) to Square(5, 1), wizard to Square(5, 5))

private fun theMenderFacing(wizard: Actor = aWizard(1), vararg others: Pair<Actor, Square>): DndState =
    anArena(theSpellMender() to Square(5, 1), wizard to Square(5, 5), *others)

/** The mender's Bolt at whoever [bolt] aims it at, played on [faces] with [answering] taking the Reactions asked. */
private fun DndState.bolted(
    bolt: Option.Id,
    vararg faces: Int,
    answering: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { _, _ -> null },
): Played = played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(bolt), *faces, answering = answering)

/** Letting the spell land, as offered. */
private val LET_IT_PASS = Option(Option.Id("decline"), "Let it pass")

/** Letting a Reaction offered pass, and nothing else answered. */
private val LETTING_IT_PASS: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, _ ->
    if (asked.resume is ReactionOffer) LET_IT_PASS.id else null
}

private fun Played.damageTo(actor: ActorId): Int =
    events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>().filter { it.actor == actor }.sumOf { it.amount }

/** What was told stopped by a ward, in order. */
private fun Played.warded(): List<DndEvent.Warded> =
    events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Warded>()

/** A wizard of the other side, as the player's own build at level 3, on 5,5. */
private fun aRivalWizard(budget: Actor.Budget = Actor.Budget.Whole) = asACompanion(aWizard(3), RIVAL, Actor.Side.Enemy).copy(budget = budget)

private fun theRivalAndAGoblin(rival: Actor = aRivalWizard()): DndState = anArena(aWizard(1) to Square(5, 9), rival to Square(5, 5), aGoblin() to Square(7, 5))

/** A made-up Reaction spell that answers Magic Missile as Shield does but sets a base Armor Class, raising none. */
private val A_REBUFF = Spell(
    spellId("rebuff"), Spell.Level.of(1), 5, MAGE_ARMOR.resolves, Spell.CastingTime.Reaction,
    trigger = Spell.Trigger(Spell.Trigger.On.Hit, targetedBy = MAGIC_MISSILE.id),
)

/** Shield cast at the mender's Magic Missile aimed at the wizard, as [reactor] takes it. */
private fun shieldTakenBy(reactor: ActorId) =
    DndFrame.React(reactor, Reaction.Cast(SHIELD.id, Spell.Level.of(1)), Trigger.Targeted(PLAYER, MENDER, MAGIC_MISSILE.id))

/** A wizard shielded on its last Reaction, as after a first bolt. */
private fun aShieldedWizard(): Actor = aWizard(1).copy(effects = listOf(shieldFrom()), budget = REACTION_SPENT)

/** The rival shielded on its last Reaction, at [hp] Hit Points. */
private fun aShieldedRival(hp: Int = aRivalWizard().hp): Actor = aRivalWizard(REACTION_SPENT).copy(effects = listOf(shieldFrom(RIVAL)), hp = hp)

/** The wizard's three darts of Magic Missile, two at the rival and one at the goblin. */
private val DARTS_AT_THE_RIVAL_AND_THE_GOBLIN = DndFrame.CastAt(PLAYER, MAGIC_MISSILE.id, null, listOf(RIVAL, GOBLIN, RIVAL))

class ShieldAgainstMagicMissileTest {
    @Test
    fun `a bolt that is magic missile asks the wizard before any dart lands`() {
        // Given
        val fight = theMenderFacing()
        val expected = listOf(DndEvent.BudgetSpent(MENDER, Actor.Budget.Part.Action)) to Question(
            "dnd5.5e:reaction:player:targeted", PLAYER, "Bolt targets you. Use your Reaction?", listOf(shieldOption(), LET_IT_PASS),
        )

        // When
        var asked: Decision<DndFrame, DndResume>? = null
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD) { decision, _ -> null.also { asked = decision } }
        val actual = bolt.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event } to checkNotNull(asked).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield cast at the bolt spends the reaction and a slot and raises the armor class until the wizard's next turn`() {
        // Given
        val fight = theMenderFacing()
        val expected = listOf(
            DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction, SHIELD.id),
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.SpellSlot(1), 1),
            DndEvent.EffectAdded(
                PLAYER,
                ActiveEffect(
                    ActiveEffect.Source.ofSpell(SHIELD.id), PLAYER, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(5)),
                    ActiveEffect.Lasts.UntilCastersNextTurn,
                ),
            ),
        )

        // When
        val events = fight.bolted(BOLT_AT_THE_WIZARD, 1, 1, 1, answering = TAKING_THE_REACTION).events
        val actual = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filter { it is DndEvent.ToActor && it.actor == PLAYER }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard who casts shield takes none of the bolt's darts`() {
        // Given
        val fight = theMenderFacing()
        val expected = 0

        // When
        val actual = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3, answering = TAKING_THE_REACTION).damageTo(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard who lets the bolt pass takes all three darts`() {
        // Given
        val fight = theMenderFacing()
        val expected = 2 + 3 + 4

        // When
        val actual = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3, answering = LETTING_IT_PASS).damageTo(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second bolt before the shielded wizard's next turn deals nothing and asks nothing`() {
        // Given
        val fight = theMenderFacing(aShieldedWizard())
        val expected = 0 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shielded wizard with its reaction back is not offered shield again at a bolt`() {
        // Given
        val fight = theMenderFacing(aWizard(1).copy(effects = listOf(shieldFrom())))
        val expected = 0 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with no level 1 slot left is offered nothing and takes the bolt`() {
        // Given
        val fight = theMenderFacing(aWizard(1, Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 2))))
        val expected = 2 + 3 + 4 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose reaction is spent is offered nothing and takes the bolt`() {
        // Given
        val fight = theMenderFacing(aWizard(1).copy(budget = REACTION_SPENT))
        val expected = 2 + 3 + 4 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard kept from taking reactions is offered nothing and takes the bolt`() {
        // Given
        val fight = theMenderFacing(aWizard(1).takingNoReactions())
        val expected = 2 + 3 + 4 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard is offered nothing and takes the bolt`() {
        // Given
        val fight = theMenderFacing(aWizard(1).copy(effects = listOf(given(Condition.Incapacitated, MENDER))))
        val expected = 2 + 3 + 4 to null

        // When
        val bolt = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3)
        val actual = bolt.damageTo(PLAYER) to bolt.asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spark, a spell that is not magic missile, at a wizard who knows shield asks nothing`() {
        // Given
        val fight = theVeilerFacing(aWizard(1))
        val expected = null

        // When
        val actual = fight.bolted(SPARK_AT_THE_WIZARD, 2).asked as? ReactionOffer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spark at the shielded wizard deals its damage, the ward answering magic missile alone`() {
        // Given
        val fight = theVeilerFacing(aShieldedWizard())
        val expected = 2 + 1

        // When
        val actual = fight.bolted(SPARK_AT_THE_WIZARD, 2).damageTo(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who knows shield casts it at the bolt unasked`() {
        // Given
        val fight = theMenderFacing(thePlayer(SRD_FIGHTER), asACompanion(aWizard(1)) to Square(7, 5))
        val expected = DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.Reaction, SHIELD.id)

        // When
        val bolt = fight.bolted(BOLT_AT_THE_ALLY, 1, 2, 3)
        val actual = bolt.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.BudgetSpent>()
            .first { it.actor == ALLY }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion who casts shield at the bolt takes none of it`() {
        // Given
        val fight = theMenderFacing(thePlayer(SRD_FIGHTER), asACompanion(aWizard(1)) to Square(7, 5))
        val expected = 0

        // When
        val actual = fight.bolted(BOLT_AT_THE_ALLY, 1, 2, 3).damageTo(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy casts shield at a bolt that targets the one it decides for`() {
        // Given
        val fight = theMenderFacing()
        val expected = shieldOption().id

        // When
        var asked: Pair<Decision<DndFrame, DndResume>, DndState>? = null
        fight.bolted(BOLT_AT_THE_WIZARD) { decision, state -> null.also { asked = decision to state } }
        val (decision, state) = checkNotNull(asked)
        val actual = ARENA_RULES.policy(decision, state, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's darts at a rival who knows shield deal it nothing, and the one at a goblin still lands`() {
        // Given
        val fight = theRivalAndAGoblin()
        val expected = 0 to 4

        // When
        val cast = fight.played(DARTS_AT_THE_RIVAL_AND_THE_GOBLIN, 3)
        val actual = cast.damageTo(RIVAL) to cast.damageTo(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rival whose reaction is spent takes the wizard's darts`() {
        // Given
        val fight = theRivalAndAGoblin(aRivalWizard(REACTION_SPENT))
        val expected = 2 + 3

        // When
        val actual = fight.played(DARTS_AT_THE_RIVAL_AND_THE_GOBLIN, 1, 3, 2).damageTo(RIVAL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sure action held for the ward deals nothing once its target has left the fight`() {
        // Given
        val gone = theMenderFacing(thePlayer(SRD_FIGHTER))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.SureDone(MENDER, KnownAction.Id.Printed(1), ALLY), gone, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield cast at the bolt is told stopping magic missile, once`() {
        // Given
        val fight = theMenderFacing()
        val expected = listOf(DndEvent.Warded(PLAYER, MAGIC_MISSILE.id))

        // When
        val actual = fight.bolted(BOLT_AT_THE_WIZARD, 1, 1, 1, answering = TAKING_THE_REACTION).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bolt let pass is told stopped by no ward`() {
        // Given
        val fight = theMenderFacing()
        val expected = emptyList<DndEvent.Warded>()

        // When
        val actual = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3, answering = LETTING_IT_PASS).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second bolt at the shielded wizard is told stopped by its ward, once`() {
        // Given
        val fight = theMenderFacing(aShieldedWizard())
        val expected = listOf(DndEvent.Warded(PLAYER, MAGIC_MISSILE.id))

        // When
        val actual = fight.bolted(BOLT_AT_THE_WIZARD, 1, 2, 3).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's two darts at a rival who casts shield are told stopped once, and the goblin's not at all`() {
        // Given
        val fight = theRivalAndAGoblin()
        val expected = listOf(DndEvent.Warded(RIVAL, MAGIC_MISSILE.id))

        // When
        val actual = fight.played(DARTS_AT_THE_RIVAL_AND_THE_GOBLIN, 3).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's darts at a rival already shielded are told stopped once as they are cast`() {
        // Given
        val fight = theRivalAndAGoblin(aShieldedRival())
        val expected = listOf(DndEvent.Warded(RIVAL, MAGIC_MISSILE.id))

        // When
        val actual = fight.played(DARTS_AT_THE_RIVAL_AND_THE_GOBLIN, 3).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts at a rival down under its shield are told stopped by no ward`() {
        // Given
        val fight = theRivalAndAGoblin(aShieldedRival(hp = 0))
        val expected = emptyList<DndEvent.Warded>()

        // When
        val actual = fight.played(DARTS_AT_THE_RIVAL_AND_THE_GOBLIN, 3).warded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose only ward against magic missile raises no armor class is offered nothing`() {
        // Given
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_REBUFF)).built())
        val expected = null

        // When
        val actual = wizard.wardAgainst(MAGIC_MISSILE.id, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield taken at a bolt once the wizard's reaction is spent casts nothing`() {
        // Given
        val fight = theMenderFacing(aWizard(1).copy(budget = REACTION_SPENT))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = ARENA_RULES.runFrame(shieldTakenBy(PLAYER), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield taken at a bolt by a companion it does not target casts nothing`() {
        // Given
        val fight = theMenderFacing(aWizard(1), asACompanion(aWizard(1)) to Square(7, 5))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = ARENA_RULES.runFrame(shieldTakenBy(ALLY), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
