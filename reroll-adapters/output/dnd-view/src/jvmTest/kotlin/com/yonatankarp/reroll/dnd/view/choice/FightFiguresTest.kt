package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Figures
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup.Choice.Odds
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.TIRELESS_VIGOUR
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.aRangerBuiltWith
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The columns of a fight row (name, reach, odds, effect), worked out from the rules' data for the one acting: Hollis
// Brand, Dara Wynn and Corin Vale at the roadside, and a guard captain's and a xorn's turns there against Hollis.

private val CORIN = TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(8))
private val DARA = TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(10))
private val THE_FIGHTER = TurnChoice.Use.Looks.HitPoints(12)
private val GUARD_CAPTAIN = Monster.Id(requireNotNull(ContentId.parse("srd52:monster/guard-captain")))
private val XORN = Monster.Id(requireNotNull(ContentId.parse("srd52:monster/xorn")))

/** The SRD rulebook the roadside is played under, with the guard captain's and the xorn's stat blocks besides. */
private val WITH_MULTIATTACKS = DndView(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + (GUARD_CAPTAIN to SrdMonsters.guardCaptain) + (XORN to SrdMonsters.xorn), SrdItems.catalogue,
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
    ShippedWords,
)

/** The roadside with its first goblin's stat block [statBlock]'s, choosing its printed action at [place] at Hollis. */
private fun aFoeChoosing(statBlock: Monster.Id, place: Int): Pair<TurnChoice, DndState> {
    val state = THE_ROADSIDE.let { run ->
        DndState(run.actors.values.map { if (it.id == ROADSIDE_GOBLIN_1) it.withStatBlock(statBlock) else it }, run.gold, run.difficulty, run.combat)
    }
    return TurnChoice.Use(KnownAction.Id.Printed(place), ActorId.PLAYER, THE_FIGHTER) to state
}

/** Burning Hands as the SRD prints it: a 15-foot cone from the caster, 3d6 Fire on a failed Dexterity save, half on a success. */
private val BURNING_HANDS = Spell(
    spellId("burning-hands"), Spell.Level.of(1), 5,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("3d6"), DamageType.Fire, null, upcast = DiceExpression.of("1d6"), halved = true),
        Spell.Resolution.Save.Cube(15),
    ),
)

/** The shipped content's words, with Burning Hands named. */
private val NAMING_BURNING_HANDS = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES + ("srd52:spell/burning-hands" to "Burning Hands")))

private fun castAtTheGoblin(spell: String, slot: Int? = null) =
    TurnChoice.Use(KnownAction.Id.Cast(spellId(spell)), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN, slot?.let(Spell.Level::of))

private fun feature(name: String) = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/$name")))

/** [this] run with all [count] of the player's spell slots of [level] spent. */
private fun DndState.spending(level: Int, count: Int): DndState =
    after(listOf(Occurrence.Own(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(level), count))))

/** [this] goblin as it stands, but of [statBlock]. */
private fun Actor.withStatBlock(statBlock: Monster.Id) = Actor(
    id, side, hp, tempHp, deathSaves, effects, exhaustion, budget, usedThisTurn, spent, inventory, build, heroicInspiration, statBlock,
    concentratingOn, pregen,
)

/** The roadside with its first goblin a foe of Dara Wynn's build, casting Sacred Flame at Hollis. */
private fun aFoeCasting(): Pair<TurnChoice, DndState> {
    val dara = clericPregen(1).built()
    val state = THE_ROADSIDE.let { run ->
        DndState(
            run.actors.values.map {
                if (it.id == ROADSIDE_GOBLIN_1) {
                    Actor(
                        it.id, it.side, it.hp, it.tempHp, it.deathSaves, it.effects, it.exhaustion, it.budget, it.usedThisTurn, it.spent,
                        it.inventory, dara, false, null, null, null,
                    )
                } else {
                    it
                }
            },
            run.gold, run.difficulty, run.combat,
        )
    }
    return TurnChoice.Cast(spellId("sacred-flame"), TurnChoice.Cast.Aim.At(ActorId.PLAYER, THE_FIGHTER)) to state
}

/** The columns of a foe of [statBlock]'s turn at the roadside, choosing its printed action at [place]. */
private fun aFoesFigures(statBlock: Monster.Id, place: Int): Figures? =
    aFoeChoosing(statBlock, place).let { (choice, state) -> figuresOf(choice, state, WITH_MULTIATTACKS, ROADSIDE_GOBLIN_1) }

class FightFiguresTest {
    @Test
    fun `a dagger in hand reaches 5 feet`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Dagger", "5 ft", Odds.Bonus(4), "1d4+2 piercing")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack cantrip gives the casters spell attack bonus and its dice`() {
        // Given
        val expected = Figures("Fire Bolt", "120 ft", Odds.Bonus(5), "1d10 fire")

        // When
        val actual = figuresOf(castAtTheGoblin("fire-bolt"), corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack cantrip at the fifth level hits harder with the dice of its next tier`() {
        // Given
        val expected = Figures("Fire Bolt", "120 ft", Odds.Bonus(6), "2d10 fire")

        // When
        val actual = figuresOf(castAtTheGoblin("fire-bolt"), corinAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cantrip at the fifth level gives the higher dc in the abilitys brief name and its next tiers dice`() {
        // Given
        val choice = TurnChoice.Cast(spellId("sacred-flame"), TurnChoice.Cast.Aim.At(ROADSIDE_GOBLIN_2, UNHURT_GOBLIN))
        val expected = Figures("Sacred Flame", "60 ft", Odds.Save(14, "Dex"), "2d8 radiant")

        // When
        val actual = figuresOf(choice, daraAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save spell that afflicts reaches its range and the sphere it fills and does its condition`() {
        // Given
        val choice = TurnChoice.Cast(spellId("sleep"), TurnChoice.Cast.Aim.Area)
        val expected = Figures("Sleep", "60 ft, 5-ft sphere", Odds.Save(13, "Wis"), "Incapacitated")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area from the caster reaches its cube from itself and deals half on a save`() {
        // Given
        val choice = TurnChoice.Cast(BURNING_HANDS.id, TurnChoice.Cast.Aim.Area)
        val state = corinAtTheRoadside().withBuild(wizardPregen(1, listOf(BURNING_HANDS)).built())
        val expected = Figures("Burning Hands", "Self, 15-ft cube", Odds.Save(13, "Dex"), "3d6 fire, half on a save")

        // When
        val actual = figuresOf(choice, state, NAMING_BURNING_HANDS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area cast with a higher slot deals the dice that slot adds`() {
        // Given
        val choice = TurnChoice.Cast(BURNING_HANDS.id, TurnChoice.Cast.Aim.Area, Spell.Level.of(2))
        val state = corinAtTheRoadside().withBuild(wizardPregen(3, listOf(BURNING_HANDS)).built())
        val expected = Figures("Burning Hands, level 2", "Self, 15-ft cube", Odds.Save(13, "Dex"), "4d6 fire, half on a save")

        // When
        val actual = figuresOf(choice, state, NAMING_BURNING_HANDS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile rolls nothing and gives its darts and each darts damage`() {
        // Given
        val choice = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints)
        val expected = Figures("Magic Missile", "120 ft", null, "3 × 1d4+1 force")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile with a level 2 slot chosen is named with it and sends a dart more`() {
        // Given
        val choice = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints, Spell.Level.of(2))
        val expected = Figures("Magic Missile, level 2", "120 ft", null, "4 × 1d4+1 force")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside(level = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile with no level 1 slot left is cast with the level 2 slot it spends`() {
        // Given
        val choice = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints)
        val expected = Figures("Magic Missile, level 2", "120 ft", null, "4 × 1d4+1 force")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside(level = 3).spending(level = 1, count = 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack with a higher slot is named with it and deals the dice it adds`() {
        // Given
        val expected = Figures("Guiding Bolt, level 2", "120 ft", Odds.Bonus(5), "5d6 radiant")

        // When
        val actual = figuresOf(castAtTheGoblin("guiding-bolt", slot = 2), daraAtTheRoadside(level = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a healing spell by touch heals its dice and the casters modifier`() {
        // Given
        val choice = TurnChoice.Cast(spellId("cure-wounds"), DARA)
        val expected = Figures("Cure Wounds", "Touch", null, "2d8+3 healing")

        // When
        val actual = figuresOf(choice, daraAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a life clerics cure wounds with a level 2 slot heals the slots dice and disciple of lifes bonus at that slot`() {
        // Given
        val choice = TurnChoice.Cast(spellId("cure-wounds"), DARA, Spell.Level.of(2))
        val state = daraAtTheRoadside().withBuild(clericPregen(3, domain = LIFE_DOMAIN).built())
        val expected = Figures("Cure Wounds, level 2", "Touch", null, "4d8+7 healing")

        // When
        val actual = figuresOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ward with no roll reaches by touch and gives no odds or effect`() {
        // Given
        val choice = TurnChoice.Cast(spellId("mage-armor"), CORIN)
        val expected = Figures("Mage Armor", "Touch")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tireless gives the ranger itself temporary hp`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, feature("tireless"), 0, "Tireless")
        val state = THE_ROADSIDE.withBuild(aRangerBuiltWith(TIRELESS_VIGOUR))
        val expected = Figures("Tireless", "Self", null, "1d8+2 temporary HP")

        // When
        val actual = figuresOf(choice, state)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `second wind heals the fighter itself`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, feature("second-wind"), 0, "Second Wind")
        val expected = Figures("Second Wind", "Self", null, "1d10+1 healing")

        // When
        val actual = figuresOf(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine spark at a foe reaches its range and deals half on a save`() {
        // Given
        val choice = TurnChoice.UseFeature(
            ActorId.PLAYER, feature("channel-divinity"), 1, "Divine Spark, Radiant",
            TurnChoice.UseFeature.Aim.At(ROADSIDE_GOBLIN_2, UNHURT_GOBLIN),
        )
        val expected = Figures("Divine Spark, Radiant", "30 ft", Odds.Save(14, "Con"), "1d8+3 radiant, half on a save")

        // When
        val actual = figuresOf(choice, daraAtTheRoadside(level = 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tactic has no columns`() {
        // Given
        val expected: Figures? = null

        // When
        val actual = figuresOf(TurnChoice.Dash(30, TurnChoice.Spending.Action))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes multiattack of one weapon is named with its count and hides the foes bonus to hit`() {
        // Given
        val expected = Figures("Longsword ×2", "5 ft", null, "2d10+4 slashing")

        // When
        val actual = aFoesFigures(GUARD_CAPTAIN, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes multiattack of different attacks is named by its count with the chosen attacks numbers`() {
        // Given
        val expected = Figures("Multiattack ×4", "5 ft", null, "4d6+3 piercing")

        // When
        val actual = aFoesFigures(XORN, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foes multiattack of different attacks lists them behind the tap`() {
        // Given
        val (choice, state) = aFoeChoosing(XORN, 1)
        val expected = "Multiattack: Bite, Claw, Claw and Claw."

        // When
        val actual = drawn(choice, actor = ROADSIDE_GOBLIN_1, state = state, view = WITH_MULTIATTACKS).flatMap { it.choices }.single().detail

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe that casts a save spell hides its spell save dc`() {
        // Given
        val (choice, state) = aFoeCasting()
        val expected = Figures("Sacred Flame", "60 ft", null, "1d8 radiant")

        // When
        val actual = figuresOf(choice, state, actor = ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off hand dagger leaves the ability modifier out of its damage`() {
        // Given
        val choice = TurnChoice.OffHand(KnownAction.Id.Wielded(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN, nick = false)
        val stab = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("dagger")), ROADSIDE_GOBLIN_2, UNHURT_GOBLIN)
        val expected = Figures("Off-hand Dagger", "5 ft", Odds.Bonus(4), "1d4 piercing")

        // When: offered beside the attack it follows, as a turn offers it
        val actual = drawn(stab, choice, state = corinAtTheRoadside()).flatMap { it.choices }.single { it.option == choice.option.id }.figures

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a free cast spends no slot and is cast at the spell's own level`() {
        // Given
        val choice = TurnChoice.Cast(spellId("magic-missile"), TurnChoice.Cast.Aim.LowestHitPoints, free = true)
        val expected = Figures("Magic Missile (free)", "120 ft", null, "3 × 1d4+1 force")

        // When
        val actual = figuresOf(choice, corinAtTheRoadside(level = 3).spending(1, 4))

        // Then
        assertEquals(expected, actual)
    }
}
