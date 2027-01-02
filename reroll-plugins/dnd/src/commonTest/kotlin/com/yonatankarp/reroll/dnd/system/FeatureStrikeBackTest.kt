package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard on 5,9 that took a made-up feat striking back with its Reaction at a foe whose damage it takes: 1d8 Thunder
// at one within 60 feet, a use once a Long Rest (as Storm's Thunder), or one melee attack at one within 5 feet (as
// Retaliation). A goblin warrior (10 HP) on 5,8 dealt it 6 damage; a 5 on the d8 deals the goblin 5.

private val PLAYER = ActorId.PLAYER

private val RIVAL = ActorId("rival")

private val THUNDERS = Pool.of("thunders")

private val THUNDER_ID = Feature.Id(requireNotNull(ContentId.parse("test:feature/thunder-back")))

private val THUNDER = Passive.StrikeBack(THUNDERS, 60, seen = false, Passive.StrikeBack.Does.Damage(DiceExpression(1, Die.D8), DamageType.Thunder))

private val RETALIATION = Passive.StrikeBack(null, 5, seen = false, Passive.StrikeBack.Does.Attack)

/** The feat whose feature strikes back as [strikes] does. */
private fun aFeatStriking(strikes: Passive.StrikeBack) = Feat(
    Feat.Id(requireNotNull(ContentId.parse("test:feat/thunder-back"))),
    Feature(
        THUNDER_ID, "Thunder Back", listOf(strikes),
        Feature.Uses(THUNDERS, Formula(1, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
        emptyList(),
    ),
)

/** The wizard pregen at level 1 taking the feat for its Versatile one. */
private fun aWizardStriking(strikes: Passive.StrikeBack = THUNDER, spent: Actor.Spent = Actor.Spent.Nothing, levelled: Spell = MAGIC_MISSILE): Actor =
    thePlayer(SRD_WIZARD).copy(
        build = buildOf(
            wizardScores, SAGE, wizardIncrease,
            listOf(
                level(WIZARD, skills(Skill.Investigation, Skill.Insight), spells(FIRE_BOLT), spells(levelled), skills(Skill.Perception), feats(aFeatStriking(strikes))),
            ),
        ).built(),
        spent = spent,
    )

private fun theGoblinAt(square: Square = Square(5, 8), wizard: Actor = aWizardStriking()): DndState =
    anArena(wizard to Square(5, 9), aGoblin() to square)

private val SIX_FROM_THE_GOBLIN = Trigger.Damaged(PLAYER, GOBLIN, 6)

private val STRIKING_BACK = Reaction.Feature(THUNDER_ID)

private val NO_USE_LEFT = Actor.Spent(mapOf(Actor.Resource.of("thunders") to 1))

private fun DndState.offered(trigger: Trigger.Damaged = SIX_FROM_THE_GOBLIN): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.OfferReaction(trigger), this, noDice())

private fun DndState.struckBack(vararg faces: Int, trigger: Trigger.Damaged = SIX_FROM_THE_GOBLIN): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.React(trigger.bearer, STRIKING_BACK, trigger), this, ScriptedDice(faces.toList()))

class FeatureStrikeBackTest {
    @Test
    fun `a goblin's hit on the wizard is followed by the offer to strike back`() {
        // Given
        val fight = theGoblinAt()
        val expected: Next<DndFrame, DndResume> = Next.Run(DndFrame.OfferReaction(SIX_FROM_THE_GOBLIN))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = Edge.None), fight, ScriptedDice(listOf(4)))
            .next.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard is asked whether to use the feature on the goblin`() {
        // Given
        val fight = theGoblinAt()
        val expected = Question(
            "dnd5.5e:reaction:player:damaged", PLAYER, "You take 6 damage. Use your Reaction?",
            listOf(Option(Option.Id("feature:$THUNDER_ID"), "Use $THUNDER_ID"), Option(Option.Id("decline"), "Let it pass")),
        )

        // When
        val actual = fight.offered().offer()?.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `thunder back spends a use and the reaction and deals its d8 of thunder to the goblin`() {
        // Given
        val fight = theGoblinAt()
        val expected = listOf(
            DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("thunders"), 1),
            DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction),
            DndEvent.Damaged(GOBLIN, 5, critical = false, massive = false, type = DamageType.Thunder),
        ) to listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.CheckCombatEnd))

        // When
        val result = fight.struckBack(5)
        val actual = result.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event } to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's own thunder ends a charm only its side's damage ends`() {
        // Given
        val charm = ActiveEffect(
            ActiveEffect.Source.of("spell:test:spell/a-charm"), PLAYER, ActiveEffect.What.Has(Condition.Charmed), ActiveEffect.Lasts.UntilEnded,
            endsOnCasterSideDamage = true,
        )
        val fight = anArena(aWizardStriking() to Square(5, 9), aGoblin(effects = listOf(charm)) to Square(5, 8))
        val expected = DndEvent.EffectRanOut(GOBLIN, charm)

        // When
        val actual = fight.struckBack(5).events.owned().last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beyond the feature's 60 feet is not struck back at`() {
        // Given
        val fight = anArena(aWizardStriking() to Square(5, 13), aGoblin() to Square(5, 0))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a goblin just within the feature's 60 feet is struck back at`() {
        // Given
        val fight = anArena(aWizardStriking() to Square(5, 12), aGoblin() to Square(5, 0))

        // When
        val actual = fight.offered().offer() != null

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `with no use of the feature left, nothing is offered`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking(spent = NO_USE_LEFT))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an incapacitated wizard is offered nothing`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking().copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an ally's damage is not struck back at`() {
        // Given
        val fight = anArena(aWizardStriking() to Square(5, 9), anAlly() to Square(5, 8))

        // When
        val actual = fight.offered(Trigger.Damaged(PLAYER, ALLY, 6)).next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a companion with the feature strikes back at once`() {
        // Given
        val companion = asACompanion(aWizardStriking())
        val fight = anArena(companion to Square(5, 9), aGoblin() to Square(5, 8))
        val trigger = Trigger.Damaged(ALLY, GOBLIN, 6)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.React(ALLY, STRIKING_BACK, trigger)))

        // When
        val actual = fight.offered(trigger).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `striking back once the reaction is gone lets the damage pass`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking().copy(budget = Actor.Budget.Whole.copy(reaction = false)))

        // When
        val actual = fight.struckBack(5).events

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `striking back while kept from taking reactions lets the damage pass`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking().takingNoReactions())

        // When
        val actual = fight.struckBack(5).events

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `retaliation makes one melee attack at the goblin, as a reaction`() {
        // Given
        val wizard = aWizardStriking(RETALIATION)
        val fight = theGoblinAt(wizard = wizard)
        val melee = wizard.opportunityActions(ARENA_RULEBOOK).first().id
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.AttackRoll(PLAYER, melee, GOBLIN, opportunity = true)))

        // When
        val actual = fight.struckBack().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a melee strike back reaching 60 feet is not offered when no melee attack of the wizard reaches the goblin`() {
        // Given
        val fight = theGoblinAt(Square(5, 7), aWizardStriking(RETALIATION.copy(feet = 60)))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a strike back that asks for sight is not offered against an invisible goblin`() {
        // Given
        val fight = anArena(aWizardStriking(THUNDER.copy(seen = true)) to Square(5, 9), aGoblin(effects = listOf(given(Condition.Invisible, GOBLIN))) to Square(5, 8))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a strike back that asks for no sight, as Storm's Thunder, is offered against an invisible goblin`() {
        // Given
        val fight = anArena(aWizardStriking() to Square(5, 9), aGoblin(effects = listOf(given(Condition.Invisible, GOBLIN))) to Square(5, 8))

        // When
        val actual = fight.offered().offer() != null

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `a wizard knowing hellish rebuke too is offered the spell first, then the feature, as one reaction`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking(levelled = HELLISH_REBUKE))
        val expected = listOf("cast:${HELLISH_REBUKE.id}", "feature:$THUNDER_ID", "decline")

        // When
        val actual = fight.offered().offer()?.question()?.options?.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion knowing hellish rebuke too casts it at once rather than use the feature`() {
        // Given
        val fight = anArena(asACompanion(aWizardStriking(levelled = HELLISH_REBUKE)) to Square(5, 9), aGoblin() to Square(5, 8))
        val trigger = Trigger.Damaged(ALLY, GOBLIN, 6)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.React(ALLY, Reaction.Cast(HELLISH_REBUKE.id, Spell.Level.of(1)), trigger)))

        // When
        val actual = fight.offered(trigger).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the thunder lets a rival that knows hellish rebuke strike back in turn, and tests its concentration`() {
        // Given
        val rival = asACompanion(aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20), RIVAL, Actor.Side.Enemy).copy(concentratingOn = BLESSING)
        val fight = anArena(aWizardStriking() to Square(5, 9), rival to Square(5, 8))
        val trigger = Trigger.Damaged(PLAYER, RIVAL, 6)
        val expected = listOf(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 5)), DndFrame.ConcentrationSave(RIVAL, Dc.of(10)), DndFrame.CheckCombatEnd)

        // When
        val actual = fight.struckBack(5, trigger = trigger).next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a downed wizard is offered nothing`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking().copy(hp = 0))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a melee strike back that spends a pool spends a use of it`() {
        // Given
        val fight = theGoblinAt(wizard = aWizardStriking(RETALIATION.copy(spends = THUNDERS)))
        val expected = listOf<DndEvent>(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("thunders"), 1))

        // When
        val actual = fight.struckBack().events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `retaliation is not offered against a goblin 10 feet away`() {
        // Given
        val fight = theGoblinAt(Square(5, 7), aWizardStriking(RETALIATION))

        // When
        val actual = fight.offered().next

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `thunder back holding a concentrating zombie at the 1 hit point it had tests its concentration`() {
        // Given: a 5 on the d8, DC 10, which 8 + 3 reaches; none of it leaves the zombie's 1 Hit Point, yet it took it
        val zombie = aZombie(hp = 1).copy(concentratingOn = ActiveEffect.Source.of("test:kept-up"))
        val fight = anArena(aWizardStriking() to Square(5, 9), zombie to Square(5, 8))
        val trigger = Trigger.Damaged(PLAYER, ZOMBIE, 6)
        val dice = ScriptedDice(listOf(5, 8))
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(ZOMBIE, Dc.of(10))), Next.Run(DndFrame.CheckCombatEnd)) to emptyList<Int>()

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.React(PLAYER, STRIKING_BACK, trigger), fight, dice).next to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
