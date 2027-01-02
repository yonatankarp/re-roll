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
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard (Armor Class 12) on 5,9 that took a made-up feat making a foe whose attack roll hits it roll again, once a
// Short or Long Rest, with its Reaction: a goblin warrior's scimitar (+4) on 5,8 hits it on a 10 (14); a 4 misses.

private val PLAYER = ActorId.PLAYER

private val SECOND_CHANCES = Pool.of("second-chance")

private val SECOND_CHANCE_ID = Feature.Id(requireNotNull(ContentId.parse("test:feature/second-chance")))

/** The feat, a foe it can see made to roll again where [seen]. */
private fun secondChance(seen: Boolean = true) = Feat(
    Feat.Id(requireNotNull(ContentId.parse("test:feat/second-chance"))),
    Feature(
        SECOND_CHANCE_ID, "Second Chance", listOf(Passive.RollAgain(SECOND_CHANCES, seen)),
        Feature.Uses(SECOND_CHANCES, Formula(1, emptyList(), null), mapOf(Rest.Short to Feature.Uses.Recharge.All, Rest.Long to Feature.Uses.Recharge.All)),
        emptyList(),
    ),
)

/** The wizard pregen at level 1 taking the feat for its Versatile one, knowing [levelled] as its levelled spells. */
private fun aWizardWithASecondChance(levelled: Spell = MAGIC_MISSILE, seen: Boolean = true, spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    thePlayer(SRD_WIZARD).copy(
        build = buildOf(
            wizardScores, SAGE, wizardIncrease,
            listOf(
                level(WIZARD, skills(Skill.Investigation, Skill.Insight), spells(FIRE_BOLT), spells(levelled), skills(Skill.Perception), feats(secondChance(seen))),
            ),
        ).built(),
        spent = spent,
    )

private fun theGoblinBeside(wizard: Actor = aWizardWithASecondChance()): DndState = anArena(wizard to Square(5, 9), aGoblin() to Square(5, 8))

private fun DndState.scimitarRolling(vararg faces: Int, opportunity: Boolean = false): SystemResult<DndEvent, DndFrame, DndResume> =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER, opportunity = opportunity), this, ScriptedDice(faces.toList()))

private val SECOND_CHANCE_OPTION = Option(Option.Id("feature:$SECOND_CHANCE_ID"), "Use $SECOND_CHANCE_ID")

/** The scimitar's hit on the wizard, as dealt unless turned. */
private val THE_HIT = DndFrame.ApplyHit(GOBLIN, SCIMITAR, PLAYER, critical = false, edge = com.yonatankarp.reroll.dnd.dice.Edge.None)

private val ROLLING_AGAIN = Reaction.Feature(SECOND_CHANCE_ID)

private val NO_USE_LEFT = Actor.Spent(mapOf(Actor.Resource.of("second-chance") to 1))

class RollAgainTest {
    @Test
    fun `a goblin's hit asks the wizard whether to make it roll again`() {
        // Given
        val fight = theGoblinBeside()
        val expected = Question(
            "dnd5.5e:reaction:player:hit", PLAYER, "An attack roll of 14 hits you (AC 12). Use your Reaction?", listOf(SECOND_CHANCE_OPTION, TAKE_THE_HIT),
        )

        // When
        val actual = fight.scimitarRolling(10).offer()?.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `knowing shield too, the wizard is offered shield first, then the roll again`() {
        // Given
        val fight = theGoblinBeside(aWizardWithASecondChance(levelled = SHIELD))
        val expected = listOf(shieldOption(), SECOND_CHANCE_OPTION, TAKE_THE_HIT)

        // When
        val actual = fight.scimitarRolling(10).offer()?.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `making it roll again spends the reaction and a use, and the goblin rolls at the wizard again`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction)),
            Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("second-chance"), 1)),
        ) to listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER)))

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, ROLLING_AGAIN, Trigger.Hit(THE_HIT, 14, 12)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin rolling a 4 the second time misses, dealing nothing`() {
        // Given
        val fight = theGoblinBeside()
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = fight.played(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER), 10, 4, answering = TAKING_THE_REACTION).events
            .filter { it is Occurrence.Own && it.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit is dealt unasked`() {
        // Given
        val fight = theGoblinBeside()
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(THE_HIT.copy(critical = true)))

        // When
        val actual = fight.scimitarRolling(20).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no use left the hit is dealt unasked`() {
        // Given
        val fight = theGoblinBeside(aWizardWithASecondChance(spent = NO_USE_LEFT))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(THE_HIT))

        // When
        val actual = fight.scimitarRolling(10).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible goblin the wizard can't see is not made to roll again`() {
        // Given
        val fight = anArena(aWizardWithASecondChance() to Square(5, 9), aGoblin(effects = listOf(given(Condition.Invisible, GOBLIN))) to Square(5, 8))
        val expected: Reaction.Feature? = null

        // When
        val actual = fight.actors.getValue(PLAYER).rollAgainFor(fight.actors.getValue(GOBLIN), false, false, fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature that asks for no sight makes an invisible goblin roll again`() {
        // Given
        val fight = anArena(aWizardWithASecondChance(seen = false) to Square(5, 9), aGoblin(effects = listOf(given(Condition.Invisible, GOBLIN))) to Square(5, 8))
        val expected: Reaction.Feature? = ROLLING_AGAIN

        // When
        val actual = fight.actors.getValue(PLAYER).rollAgainFor(fight.actors.getValue(GOBLIN), false, false, fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll that spent something is not made to roll again`() {
        // Given
        val fight = theGoblinBeside()
        val expected: Reaction.Feature? = null

        // When
        val actual = fight.actors.getValue(PLAYER).rollAgainFor(fight.actors.getValue(GOBLIN), false, true, fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack's hit is dealt unasked`() {
        // Given
        val fight = theGoblinBeside()
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(THE_HIT))

        // When
        val actual = fight.scimitarRolling(10, opportunity = true).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally's hit is not made to roll again`() {
        // Given
        val fight = anArena(aWizardWithASecondChance() to Square(5, 9), anAlly() to Square(5, 8))
        val expected: Reaction.Feature? = null

        // When
        val actual = fight.actors.getValue(PLAYER).rollAgainFor(fight.actors.getValue(ALLY), false, false, fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose reaction is spent is not asked`() {
        // Given
        val fight = theGoblinBeside(aWizardWithASecondChance().copy(budget = REACTION_SPENT))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(THE_HIT))

        // When
        val actual = fight.scimitarRolling(10).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard is not asked`() {
        // Given
        val fight = theGoblinBeside(aWizardWithASecondChance().copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(THE_HIT))

        // When
        val actual = fight.scimitarRolling(10).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with the feat makes the goblin roll again at once`() {
        // Given
        val wizard = aWizardWithASecondChance()
        val companion = Actor(
            ALLY, Actor.Side.Party, wizard.hp, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
            pregen = wizard.pregen,
        )
        val fight = anArena(aWizard(1) to Square(5, 2), companion to Square(5, 9), aGoblin() to Square(5, 8))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.AttackRoll(GOBLIN, SCIMITAR, ALLY)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, ALLY), fight, ScriptedDice(listOf(10))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy makes the goblin roll again, and so does a bot that plays sensibly`() {
        // Given
        val fight = theGoblinBeside()
        val asked = checkNotNull(fight.scimitarRolling(10).offer())
        val expected = SECOND_CHANCE_OPTION.id to SECOND_CHANCE_OPTION.id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden goblin's hit, giving its hiding away, is dealt unasked even where sight is not asked`() {
        // Given
        val fight = anArena(aWizardWithASecondChance(seen = false) to Square(5, 9), aGoblin(effects = hiding(GOBLIN)) to Square(5, 8))
        val expected: Question? = null

        // When
        val actual = fight.scimitarRolling(10, 10).offer()?.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion knowing shield too wards itself rather than making the goblin roll again`() {
        // Given
        val wizard = aWizardWithASecondChance(levelled = SHIELD)
        val companion = Actor(
            ALLY, Actor.Side.Party, wizard.hp, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
            pregen = wizard.pregen,
        )
        val fight = anArena(aWizard(1) to Square(5, 2), companion to Square(5, 9), aGoblin() to Square(5, 8))
        val expected = false

        // When
        val actual = Next.Run(DndFrame.AttackRoll(GOBLIN, SCIMITAR, ALLY)) in
            ARENA_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, ALLY), fight, ScriptedDice(listOf(10))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `making it roll again once no use is left lets the hit through, as a damaged save's offer would`() {
        // Given
        val fight = theGoblinBeside(aWizardWithASecondChance(spent = NO_USE_LEFT))
        val expected = emptyList<Occurrence<DndEvent>>() to listOf<Next<DndFrame, DndResume>>(Next.Run(THE_HIT))

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, ROLLING_AGAIN, Trigger.Hit(THE_HIT, 14, 12)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `making a critical hit roll again lets it through`() {
        // Given
        val fight = theGoblinBeside()
        val critical = THE_HIT.copy(critical = true)
        val expected = emptyList<Occurrence<DndEvent>>() to listOf<Next<DndFrame, DndResume>>(Next.Run(critical))

        // When
        val result = ARENA_RULES.runFrame(DndFrame.React(PLAYER, ROLLING_AGAIN, Trigger.Hit(critical, 14, 12)), fight, noDice())
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `making a thrown dagger's hit roll again throws nothing yet, since the roll made again throws it`() {
        // Given
        val foe = asACompanion(aWizardWithASecondChance(), side = Actor.Side.Enemy)
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5)).withOutsider(foe, Square(5, 9))
        val thrown = DndFrame.ApplyHit(PLAYER, THROWN_DAGGER, ALLY, critical = false, edge = Edge.None)
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.AttackRoll(PLAYER, THROWN_DAGGER, ALLY)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.React(ALLY, ROLLING_AGAIN, Trigger.Hit(thrown, 14, 12)), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard in a wolf's form keeping its features may make the goblin roll again, and keeping none may not`() {
        // Given
        val fight = theGoblinBeside()
        val goblin = fight.actors.getValue(GOBLIN)
        val expected = listOf(ROLLING_AGAIN, null)

        // When
        val actual = listOf(setOf(Kept.Features), emptySet()).map { keeps ->
            val form = ActiveEffect(
                ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_WOLF), keeps)),
                ActiveEffect.Lasts.UntilEnded,
            )
            aWizardWithASecondChance().copy(effects = listOf(form)).rollAgainFor(goblin, false, false, fight, ARENA_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }
}
