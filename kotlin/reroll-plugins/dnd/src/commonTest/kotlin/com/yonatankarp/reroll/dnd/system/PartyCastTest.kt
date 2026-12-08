package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A party member the rules play casting Magic Missile or Bless (or, the cleric pregen knowing them, its healing): what the judge weighs each way of casting worth (darts
// at one foe, or spread until each would drop; Bless on the allies worth most), less the slot's price, and what it then
// chooses. A spell that begins Concentration is passed over while the caster's Concentration still holds someone up,
// and worth half to a caster under two fifths of its Hit Points. The caster, played by the rules, on 5,5; goblin
// warriors on 5,4 (10 HP), 6,4 (4 HP) and 4,4; a fighter ally in its gear on 6,5.

private val PLAYER = ActorId.PLAYER
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun aFight(caster: Actor, vararg others: Pair<Actor, Square>): DndState = anArena(caster to Square(5, 5), *others)

private val THE_GOBLIN = aGoblin() to Square(5, 4)
private val A_HURT_GOBLIN = aGoblin(GOBLIN_2, hp = 4) to Square(6, 4)
private val THE_ALLY = aCompanion() to Square(6, 5)

private fun darts(aim: TurnChoice.Cast.Aim, slot: Int? = null) =
    TurnChoice.Cast(MAGIC_MISSILE_ID, aim, slot?.let(Spell.Level::of))

private fun choosingWhereDartsGo(darts: Int, slot: Int? = null) =
    darts(TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(darts)), slot)

private val BLESSING_THREE = TurnChoice.Cast(BLESS_ID, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))

private fun option(id: String) = Option.Id(id)

/** What the rules pick next for the player choosing [spell]'s targets, having [picked] those. */
private fun DndState.picking(spell: Spell.Id, picked: List<ActorId> = emptyList()): Option.Id =
    PARTY_RULES.decidePolicy(askedBy(choosingTargets(spell, picked)), this, noDice())

class PartyCastTest {
    @Test
    fun `all three darts at the only goblin are worth what they take of it`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN)
        val expected = 3.09971771484375

        // When
        val actual = fight.worthOfTheTurns(darts(TurnChoice.Cast.Aim.At(GOBLIN, UNHURT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of darts worth the same the wizard sends them at the goblin, offered first`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN)
        val expected = option("$MAGIC_MISSILE_KEY|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts at one of two goblins are worth less than darts spread until each would drop`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = listOf(3.6692906250000004, 4.983103125, 4.983103125)

        // When
        val actual = listOf(
            darts(TurnChoice.Cast.Aim.At(GOBLIN, UNHURT)), choosingWhereDartsGo(3), darts(TurnChoice.Cast.Aim.LowestHitPoints),
        ).map { fight.worthOfTheTurns(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `facing two goblins the wizard chooses where its darts go`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = option("$MAGIC_MISSILE_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts spread over three goblins drop the weakest two first`() {
        // Given
        val fight = aFight(
            aWizard(1), aGoblin(hp = 7) to Square(5, 4), aGoblin(GOBLIN_2, hp = 3) to Square(6, 4),
            aGoblin(GOBLIN_3) to Square(4, 4),
        )
        val expected = 7.41881765625

        // When
        val actual = fight.worthOfTheTurns(choosingWhereDartsGo(3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 slot's fourth dart is worth its higher price, and the wizard spends it`() {
        // Given: the wizard at level 3, at its 20 Hit Points
        val fight = aFight(aWizard(3).copy(hp = 20), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = listOf(4.22381334375, 4.6938766874999995, 2.0662516875) to option("$MAGIC_MISSILE_KEY|pick|2")

        // When
        val worths = listOf(choosingWhereDartsGo(3), choosingWhereDartsGo(4, slot = 2), darts(TurnChoice.Cast.Aim.At(GOBLIN, UNHURT), slot = 2))
            .map { fight.worthOfTheTurns(it) }
        val actual = worths to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent the wizard keeps its slot and stabs with its dagger`() {
        // Given
        val wizard = aWizard(1).copy(budget = Actor.Budget.Whole.without(Actor.Budget.Part.BonusAction))
        val fight = aFight(wizard, THE_GOBLIN)
        val expected = option("weapon:srd52:item/dagger|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blessing the cleric and its ally is worth more than guiding bolt, and the cleric casts it`() {
        // Given
        val fight = aFight(aCleric(1), THE_ALLY, THE_GOBLIN)
        val expected = 1.8630871875000001 to option("$BLESS_KEY|pick")

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE) to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while its bless still holds the ally the cleric casts guiding bolt instead`() {
        // Given
        val fight = aFight(
            aCleric(1).copy(concentratingOn = BLESSING), aCompanion(effects = blessedBy(PLAYER)) to Square(6, 5), THE_GOBLIN,
        )
        val expected = 0.8235871875 to option(GUIDING_BOLT_KEY + "|goblin")

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE) to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentrating on a bless that holds no one the cleric blesses again`() {
        // Given
        val fight = aFight(aCleric(1).copy(concentratingOn = BLESSING), THE_ALLY, THE_GOBLIN)
        val expected = option("$BLESS_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric down to 3 hit points knowing no healing still blesses, at half its worth above guiding bolt`() {
        // Given
        val fight = aFight(aClericKnowingOnlyBlessAndGuidingBolt(1).copy(hp = 3), THE_ALLY, THE_GOBLIN)
        val expected = option("$BLESS_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric down to 3 hit points knowing no healing facing two goblins dodges rather than bless at half its worth`() {
        // Given
        val fight = aFight(
            aClericKnowingOnlyBlessAndGuidingBolt(1).copy(hp = 3), THE_ALLY, THE_GOBLIN, aGoblin(GOBLIN_2) to Square(6, 4),
        )
        val expected = 2.007885861636513 to option("tactic:dodge")

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE) to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first dart goes at the goblin nearest to dropping`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = option("+goblin-2")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second dart goes at the same goblin while it would still stand`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = option("+goblin-2")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID, listOf(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once a goblin would drop the next dart goes at the one still standing`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = option("+goblin")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed the spell is cast`() {
        // Given
        val fight = aFight(aWizard(1), THE_GOBLIN, A_HURT_GOBLIN)
        val expected = option("cast")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN_2, GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once both goblins would drop the last dart goes where it is least wasted`() {
        // Given
        val fight = aFight(aWizard(1), aGoblin(hp = 3) to Square(5, 4), aGoblin(GOBLIN_2, hp = 2) to Square(6, 4))
        val expected = option("+goblin")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID, listOf(GOBLIN_2, GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin one dart drops takes no second while another stands`() {
        // Given
        val fight = aFight(aWizard(1), aGoblin(hp = 3) to Square(5, 4), aGoblin(GOBLIN_2, hp = 2) to Square(6, 4))
        val expected = option("+goblin")

        // When
        val actual = fight.picking(MAGIC_MISSILE_ID, listOf(GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless goes first to the one of the cleric's side with the fewest hit points, then the next`() {
        // Given
        val fight = aFight(aCleric(1), THE_ALLY, THE_GOBLIN)
        val expected = listOf(option("+player"), option("+player"))

        // When
        val actual = listOf(fight.picking(BLESS_ID), fight.picking(BLESS_ID, listOf(ALLY)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every one in reach blessed bless is cast`() {
        // Given
        val fight = aFight(aCleric(1), THE_ALLY, THE_GOBLIN)
        val expected = option("cast")

        // When
        val actual = fight.picking(BLESS_ID, listOf(ALLY, PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally already blessed by anyone is not picked`() {
        // Given
        val fight = aFight(aCleric(1), aCompanion(effects = blessedBy(ActorId("cleric-2"))) to Square(6, 5), THE_GOBLIN)
        val expected = option("cast")

        // When
        val actual = fight.picking(BLESS_ID, listOf(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with everyone in reach already blessed by another the cleric casts guiding bolt, having no one to pick`() {
        // Given
        val byAnother = blessedBy(ActorId("cleric-2"))
        val fight = aFight(aCleric(1).copy(effects = byAnother), aCompanion(effects = byAnother) to Square(6, 5), THE_GOBLIN)
        val expected = Pair<Double?, Option.Id>(null, option(GUIDING_BOLT_KEY + "|goblin"))

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE) to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally who deals less than half what an average goblin does is worth blessing as that half`() {
        // Given: on Hard, an ally with nothing to hand (2.31 a round) among three goblins (4.98 each)
        val fight = aFight(
            aCleric(1), anAlly() to Square(6, 5), THE_GOBLIN, aGoblin(GOBLIN_2) to Square(6, 4),
            aGoblin(GOBLIN_3) to Square(4, 4),
        ).at(Difficulty.Hard)
        val expected = 1.6313111718750002

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bless held only by a downed ally holds no one, so a cleric knowing no healing blesses again`() {
        // Given
        val fight = aFight(
            aClericKnowingOnlyBlessAndGuidingBolt(1).copy(concentratingOn = BLESSING), aCompanion(hp = 0, effects = blessedBy(PLAYER)) to Square(6, 5),
            aCompanion(ActorId("ally-2")) to Square(4, 5), THE_GOBLIN,
        )
        val expected = option("$BLESS_KEY|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric down to 3 hit points beside its ally heals itself with healing word rather than bless`() {
        // Given
        val fight = aFight(aCleric(1).copy(hp = 3), THE_ALLY, THE_GOBLIN)
        val expected = option("$HEALING_WORD_KEY|player")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric down to 3 hit points facing two goblins heals itself rather than dodge or bless`() {
        // Given
        val fight = aFight(aCleric(1).copy(hp = 3), THE_ALLY, THE_GOBLIN, aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = 2.0067023190789475 to option("$HEALING_WORD_KEY|player")

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE) to fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bless held only by a downed ally the cleric heals that ally with healing word`() {
        // Given
        val fight = aFight(
            aCleric(1).copy(concentratingOn = BLESSING), aCompanion(hp = 0, effects = blessedBy(PLAYER)) to Square(6, 5),
            aCompanion(ActorId("ally-2")) to Square(4, 5), THE_GOBLIN,
        )
        val expected = option("$HEALING_WORD_KEY|ally")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
