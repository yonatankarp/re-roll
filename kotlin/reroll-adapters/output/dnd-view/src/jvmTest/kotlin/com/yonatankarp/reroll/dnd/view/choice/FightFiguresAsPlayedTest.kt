package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.TAKING_AGONIZING_BLAST
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_SPEAR
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spellAbility
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight row's numbers are the ones play rolls, worked out by the rules' own functions: the spell save DC of the
// ability a lineage's spell is cast with and what effects raise it by, Exhaustion's penalty to hit, Rage's damage, and
// how far a rider such as Eldritch Spear carries a spell attack.

/** A legacy that keeps Sacred Flame prepared, cast with the ability chosen for it, as a tiefling's legacy keeps its spells. */
private val A_FLAME_LEGACY = Feature(featureId("tiefling-flame-legacy"), "Flame", listOf(Passive.PreparedSpells(listOf(SACRED_FLAME))), null, emptyList())

private val A_FLAME_TIEFLING = Species(
    srdSpecies("tiefling"), 30, emptyList(),
    listOf(
        OriginChoice.Lineage("fiendish-legacy", listOf(A_FLAME_LEGACY)),
        OriginChoice.SpellAbility("spellcasting", listOf(Ability.Intelligence, Ability.Wisdom, Ability.Charisma)),
    ),
    size = Size.Medium,
)

/** Corin Vale as a tiefling of that legacy (a human no more), Intelligence 17 and Charisma 10, its legacy's spell cast with Charisma. */
private fun corinOfTheFlameLegacy(): DndState = corinAtTheRoadside().withBuild(
    buildOf(
        wizardScores, SAGE, wizardIncrease,
        listOf(
            level(
                WIZARD, lineage(A_FLAME_LEGACY), spellAbility(Ability.Charisma), skills(Skill.Investigation, Skill.Insight),
                spells(FIRE_BOLT, RAY_OF_FROST), spells(MAGIC_MISSILE, SHIELD, SLEEP, MAGE_ARMOR),
            ),
        ),
        A_FLAME_TIEFLING,
    ).built(),
)

/** A warlock of level 2, Charisma 17, knowing Eldritch Blast, with Agonizing Blast and Eldritch Spear. */
private val A_SPEAR_WARLOCK: CharacterBuild = buildOf(
    abilityScores(8, 13, 15, 10, 12, 15), ACOLYTE, mapOf(Ability.Charisma to 2, Ability.Wisdom to 1),
    listOf(
        level(WARLOCK, spells(ELDRITCH_BLAST)),
        level(WARLOCK, CharacterBuild.Answer.Invocation(TAKING_AGONIZING_BLAST), CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_SPEAR)),
    ),
).built()

private val NAMING_ELDRITCH_BLAST = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES + ("srd52:spell/eldritch-blast" to "Eldritch Blast")))

/** [this] run with [effect] on the player. */
private fun DndState.with(effect: ActiveEffect): DndState = after(listOf(Occurrence.Own(DndEvent.EffectAdded(ActorId.PLAYER, effect))))

/** The row of [spell] in the player's cantrips on the sheet in [state]: what it does in a line, and its details. */
private fun cantripRowOf(state: DndState, spell: String): Pair<String, String?> = THE_VIEW.party(state).first { it.actor == ActorId.PLAYER }
    .sections.first { it.title == "Cantrips" }.rows.first { it.label == spell }.let { it.value to it.detail }

private fun dice(expression: String, type: DamageType) = Damage(Amount(Amount.Rolled(DiceExpression.of(expression), null), null), type)

private fun lasting(modifier: Modifier) =
    ActiveEffect(ActiveEffect.Source.of("raised"), ActorId.PLAYER, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilEnded)

class FightFiguresAsPlayedTest {
    @Test
    fun `a lineages save spell gives the dc of the ability chosen for it not the class's`() {
        // Given: 8, +2 proficiency and Charisma's +0, where Intelligence's would make 13
        val choice = TurnChoice.Cast(spellId("sacred-flame"), TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_2, UNHURT_GOBLIN))
        val expected = Figures("Sacred Flame", "60 ft", Odds.Save(10, "Dex"), "1d8 radiant")

        // When
        val actual = figuresOf(choice, corinOfTheFlameLegacy())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect that raises the dc of the class's spells raises the dc shown`() {
        // Given
        val choice = TurnChoice.Cast(spellId("sleep"), TurnChoice.Cast.Aim.Area)
        val state = corinAtTheRoadside().with(lasting(Modifier.SpellSaveDcBonusFor(WIZARD.id, 1)))
        val expected = Figures("Sleep", "60 ft, 5-ft sphere", Odds.Save(14, "Wis"), "Incapacitated")

        // When
        val actual = figuresOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion takes its penalty off the bonus to hit shown`() {
        // Given
        val state = corinAtTheRoadside().after(listOf(Occurrence.Own(DndEvent.ExhaustionChanged(ActorId.PLAYER, 1))))
        val choice = TurnChoice.Use(KnownAction.Id.Cast(spellId("fire-bolt")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Fire Bolt", "120 ft", Odds.Bonus(3), "1d10 fire")

        // When
        val actual = figuresOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rages damage bonus adds to a strength weapons damage shown`() {
        // Given
        val state = THE_ROADSIDE.with(lasting(Modifier.DamageBonus(Ability.Strength, 2)))
        val expected = Figures("Longsword", "5 ft", Odds.Bonus(5), "1d8+5 slashing")

        // When
        val actual = figuresOf(TurnChoice.Use(KnownAction.Id.Wielded(srdItem("longsword")), ROADSIDE_GOBLIN_1, UNHURT_GOBLIN), state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch spear carries a spell attack as far as play reaches with it`() {
        // Given: 120 feet and 30 for each of its 2 warlock levels
        val choice = TurnChoice.Use(KnownAction.Id.Cast(ELDRITCH_BLAST.id), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Eldritch Blast", "180 ft", Odds.Bonus(5), "1d10+3 force")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside().withBuild(A_SPEAR_WARLOCK), NAMING_ELDRITCH_BLAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sheet gives a lineages save spell the dc of the ability chosen for it in its line and its details`() {
        // Given
        val expected = "DC 10 DEX" to "DC 10 DEX save, 1d8 radiant damage on a failure."

        // When
        val actual = cantripRowOf(corinOfTheFlameLegacy(), "Sacred Flame").let { (value, detail) -> value to detail?.substringBefore("\n\n") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is added to an attacks damage goes on its first part only`() {
        // Given
        val numbers = THE_ROADSIDE.actors.getValue(ActorId.PLAYER).numbers(SRD_RULEBOOK)
        val expected = "1d8+2 slashing plus 1d6 fire"

        // When
        val actual = damage(listOf(dice("1d8", DamageType.Slashing), dice("1d6", DamageType.Fire)), numbers, added = 2)

        // Then
        assertEquals(expected, actual)
    }
}
