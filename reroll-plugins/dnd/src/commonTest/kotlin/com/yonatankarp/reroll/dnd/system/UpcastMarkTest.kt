package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A mark and a favor whose dice a higher slot adds to, both invented, in the hands of the wizard at level 3, which has
// slots of level 1 and 2: the mark of 1d6 Force grows by 1d6 a slot level and moves with the Bonus Action, the favor of
// 1d4 Radiant by 1d4. The wizard stands on 5,5, a goblin warrior on 5,1 and another on 9,1.

private val GROWING_MARK = Spell(
    testSpellId("growing-mark"), Spell.Level.of(1), 90,
    Automatic.Gives(
        Spell.Side.Foes, Spell.Targets.Creatures(1),
        Automatic.Mark(DiceExpression.of("1d6"), DamageType.Force, moves = true, upcast = DiceExpression.of("1d6")),
    ),
    Spell.CastingTime.BonusAction,
    concentration = 60,
)

private val GROWING_FAVOR = Spell(
    testSpellId("growing-favor"), Spell.Level.of(1), 5,
    Automatic.Gives(
        Spell.Side.Itself, Spell.Targets.Creatures(1),
        Automatic.Favor(DiceExpression.of("1d4"), DamageType.Radiant, 1, upcast = DiceExpression.of("1d4")),
    ),
    Spell.CastingTime.BonusAction,
)

private val OF_THE_MARK = ActiveEffect.Source.ofSpell(GROWING_MARK.id)

private fun aMarkOf(dice: String, caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    OF_THE_MARK, caster, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of(dice), DamageType.Force)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 601),
)

private fun aFavorOf(dice: String) = ActiveEffect(
    ActiveEffect.Source.ofSpell(GROWING_FAVOR.id), ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Favored(DiceExpression.of(dice), DamageType.Radiant)),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ActorId.PLAYER, 11),
)

private fun theWizardKnowing(spell: Spell, goblinHp: Int = 10): DndState = anArena(
    aWizardOnlyKnowing(spell, 3, 24) to Square(5, 5), aGoblin(hp = goblinHp) to Square(5, 1), aGoblin(GOBLIN_2, hp = goblinHp) to Square(9, 1),
)

/** The wizard concentrating on a mark of [dice] left on a goblin that has dropped, another goblin of [hp] standing. */
private fun theMarkedGoblinDropped(dice: String, hp: Int = 10, before: List<ActiveEffect> = emptyList()): DndState = anArena(
    aWizardOnlyKnowing(GROWING_MARK, 3, 24).copy(concentratingOn = OF_THE_MARK) to Square(5, 5),
    aGoblin(hp = 0, effects = before + aMarkOf(dice)) to Square(5, 1),
    aGoblin(GOBLIN_2, hp = hp) to Square(9, 1),
)

private val MOVED_TO_THE_SECOND = TurnChoice.MoveMark(GROWING_MARK.id, GOBLIN_2, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

private fun DndState.laidBy(frame: DndFrame): List<DndEvent.EffectAdded> =
    played(frame).events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.EffectAdded }

private fun favoring(slot: Int?) = TurnChoice.Cast(
    GROWING_FAVOR.id, TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(24)), slot?.let(Spell.Level::of),
)

private fun marking(slot: Int?) =
    TurnChoice.Cast(GROWING_MARK.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(200)), slot?.let(Spell.Level::of))

class UpcastMarkTest {
    @Test
    fun `from its own slot the mark deals 1d6 and from a level 2 slot 2d6`() {
        // Given
        val fight = theWizardKnowing(GROWING_MARK)
        val expected = listOf(DndEvent.EffectAdded(GOBLIN, aMarkOf("1d6"))) to listOf(DndEvent.EffectAdded(GOBLIN, aMarkOf("2d6")))

        // When
        val actual = fight.laidBy(castingAt(GROWING_MARK.id, GOBLIN)) to fight.laidBy(castingAt(GROWING_MARK.id, GOBLIN, slot = 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mark is offered from its own slot and from a level 2 slot`() {
        // Given
        val fight = theWizardKnowing(GROWING_MARK)
        val key = KnownAction.Id.Cast(GROWING_MARK.id).key
        val expected = listOf("$key|goblin", "$key|goblin-2", "$key|goblin|2", "$key|goblin-2|2")

        // When
        val actual = fight.castingOffered(key).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark cast from a level 2 slot keeps its 2d6 as it moves`() {
        // Given
        val fight = theMarkedGoblinDropped("2d6")
        val expected = listOf(DndEvent.EffectAdded(GOBLIN_2, aMarkOf("2d6")))

        // When
        val actual = fight.laidBy(DndFrame.TakeAction(ActorId.PLAYER, MOVED_TO_THE_SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving a mark of 2d6 is worth twice what moving one of 1d6 is`() {
        // Given
        val expected = 2.0
        val tolerance = 1e-9

        // When
        val actual = listOf("2d6", "1d6").map { checkNotNull(theMarkedGoblinDropped(it, hp = 200).worthOfTheTurns(MOVED_TO_THE_SECOND)) }
            .let { (grown, plain) -> grown / plain }

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `from its own slot the favor deals 1d4 and from a level 2 slot 2d4`() {
        // Given
        val fight = theWizardKnowing(GROWING_FAVOR)
        val expected = listOf(DndEvent.EffectAdded(ActorId.PLAYER, aFavorOf("1d4"))) to listOf(DndEvent.EffectAdded(ActorId.PLAYER, aFavorOf("2d4")))

        // When
        val actual = fight.laidBy(DndFrame.TakeAction(ActorId.PLAYER, favoring(null))) to fight.laidBy(DndFrame.TakeAction(ActorId.PLAYER, favoring(2)))

        // Then
        assertEquals(expected, actual)
    }

    // A grown gift's dice and the price of its slot both double from a level 1 slot to a level 2 one.
    @Test
    fun `from a level 2 slot the mark is worth twice what it is from a level 1 slot`() {
        // Given
        val fight = theWizardKnowing(GROWING_MARK, goblinHp = 200)
        val expected = 2.0
        val tolerance = 1e-9

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(marking(2))) / checkNotNull(fight.worthOfTheTurns(marking(null)))

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `from a level 2 slot the favor is worth twice what it is from a level 1 slot`() {
        // Given
        val fight = theWizardKnowing(GROWING_FAVOR)
        val expected = 2.0
        val tolerance = 1e-9

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(favoring(2))) / checkNotNull(fight.worthOfTheTurns(favoring(null)))

        // Then
        assertEquals(expected, actual, tolerance)
    }

    @Test
    fun `a mark that moves takes the dice of its own caster's, not those of another's of the same spell`() {
        // Given
        val fight = theMarkedGoblinDropped("2d6", before = listOf(aMarkOf("3d6", caster = ALLY)))
        val expected = listOf(DndEvent.EffectAdded(GOBLIN_2, aMarkOf("2d6")))

        // When
        val actual = fight.laidBy(DndFrame.TakeAction(ActorId.PLAYER, MOVED_TO_THE_SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor cast twice deals the dice of the higher slot, whichever came first`() {
        // Given
        val castings = listOf(listOf("1d4", "2d4"), listOf("2d4", "1d4"))
        val expected = listOf(listOf("2d4"), listOf("2d4"))

        // When
        val actual = castings.map { dice ->
            aWizardOnlyKnowing(GROWING_FAVOR, 3, 24).copy(effects = dice.map(::aFavorOf))
                .favorsOn(KnownAction.Id.Wielded(srdItem("dagger"))).map { "${it.dice.count}d${it.dice.die.sides}" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favor is offered from its own slot and from a level 2 slot`() {
        // Given
        val fight = theWizardKnowing(GROWING_FAVOR)
        val key = KnownAction.Id.Cast(GROWING_FAVOR.id).key
        val expected = listOf("$key|player", "$key|player|2")

        // When
        val actual = fight.castingOffered(key).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor of another spell counts beside the strongest of the first`() {
        // Given
        val another = aFavorOf("1d4").copy(source = ActiveEffect.Source.ofSpell(testSpellId("another-favor")))
        val favored = aWizardOnlyKnowing(GROWING_FAVOR, 3, 24).copy(effects = listOf(aFavorOf("2d4"), another))
        val expected = listOf("2d4", "1d4")

        // When
        val actual = favored.favorsOn(KnownAction.Id.Wielded(srdItem("dagger"))).map { "${it.dice.count}d${it.dice.die.sides}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor cast without a slot and again with one counts once`() {
        // Given
        val free = aFavorOf("1d4").copy(source = ActiveEffect.Source.ofSpell(GROWING_FAVOR.id, free = true))
        val favored = aWizardOnlyKnowing(GROWING_FAVOR, 3, 24).copy(effects = listOf(free, aFavorOf("2d4")))
        val expected = listOf("2d4")

        // When
        val actual = favored.favorsOn(KnownAction.Id.Wielded(srdItem("dagger"))).map { "${it.dice.count}d${it.dice.die.sides}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark whose bearer has left the fight moves with the spell's own dice`() {
        // Given
        val fight = anArena(
            aWizardOnlyKnowing(GROWING_MARK, 3, 24).copy(concentratingOn = OF_THE_MARK) to Square(5, 5), aGoblin(GOBLIN_2) to Square(9, 1),
        )
        val expected = listOf(DndEvent.EffectAdded(GOBLIN_2, aMarkOf("1d6")))

        // When
        val actual = fight.laidBy(DndFrame.TakeAction(ActorId.PLAYER, MOVED_TO_THE_SECOND))

        // Then
        assertEquals(expected, actual)
    }
}
