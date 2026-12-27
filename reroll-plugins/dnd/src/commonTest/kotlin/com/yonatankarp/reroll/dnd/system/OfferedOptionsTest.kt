package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Each decision offers what each of its options does together with that option, so the two are read as one.
class OfferedOptionsTest {
    @Test
    fun `at a shop leaving comes first, then each ware bought, then each thing sold, each under its own option`() {
        // Given
        val dagger = ShopChoice.Offer(SrdItems.dagger, "Dagger", Coins.of(200))
        val shield = ShopChoice.Offer(SrdItems.shield, "Shield", Coins.of(500))
        val choice = ShopChoice(DndFrame.ShopStep(0, TAMS_SHOP), listOf(dagger), listOf(shield))
        val expected = listOf(
            ShopChoice.Trade.Leave to "leave",
            ShopChoice.Trade.Buy(dagger) to "buy:${SrdItems.dagger}",
            ShopChoice.Trade.Sell(shield) to "sell:${SrdItems.shield}",
        )

        // When
        val actual = choice.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ways in are each pregen, then a ready hero of each class, then building one, each under its own option`() {
        // Given
        val choice = ChooseCharacter(listOf(SRD_WIZARD), listOf(WIZARD))
        val expected = listOf(
            ChooseCharacter.Way.OfPregen(SRD_WIZARD) to SRD_WIZARD.id.toString(),
            ChooseCharacter.Way.Ready(WIZARD) to "ready:${WIZARD.id}",
            ChooseCharacter.Way.Build to "build",
        )

        // When
        val actual = choice.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no class to make a hero of only the pregens are ways in`() {
        // Given
        val choice = ChooseCharacter(listOf(SRD_WIZARD, SRD_FIGHTER))
        val expected = listOf<ChooseCharacter.Way>(ChooseCharacter.Way.OfPregen(SRD_WIZARD), ChooseCharacter.Way.OfPregen(SRD_FIGHTER))

        // When
        val actual = choice.offered.map { it.what }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pick of a level is offered under its own option`() {
        // Given
        val picks = listOf(Pick.Proficiency(Skill.Arcana), Pick.Proficiency(Skill.History))
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(1), CharacterClass.Choice.Skills(1, listOf(Skill.Arcana, Skill.History)), picks)
        val expected = listOf<Pair<Pick, String>>(Pick.Proficiency(Skill.Arcana) to "arcana", Pick.Proficiency(Skill.History) to "history")

        // When
        val actual = choice.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missed attack offers rerolling first, then keeping the miss`() {
        // Given
        val missed = MissedAttack(ActorId.PLAYER, KnownAction.Id.UnarmedStrike, GOBLIN)
        val expected = listOf(MissedAttack.Answer.Reroll to "reroll", MissedAttack.Answer.Keep to "decline")

        // When
        val actual = missed.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after initiative keeping its place comes first, then a swap with each ally under the ally's id`() {
        // Given
        val swap = InitiativeSwap(ActorId.PLAYER, listOf(ALLY, GOBLIN))
        val expected = listOf(
            InitiativeSwap.Place.Keep to "decline",
            InitiativeSwap.Place.SwapWith(ALLY) to ALLY.value,
            InitiativeSwap.Place.SwapWith(GOBLIN) to GOBLIN.value,
        )

        // When
        val actual = swap.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each walk is offered under its square, then staying put`() {
        // Given
        val near = aWalk(5, Square(4, 5))
        val far = aWalk(10, Square(4, 6), Square(5, 7))
        val moving = MoveTo(ActorId.PLAYER, listOf(near, far))
        val expected = listOf(MoveTo.Step.Walking(near) to "4,5", MoveTo.Step.Walking(far) to "5,7", MoveTo.Step.Stay to "stay")

        // When
        val actual = moving.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking darts offers one more at a picked goblin, one back from it, and something else, each under its own option`() {
        // Given
        val goblin = PickTargets.Candidate(GOBLIN, 7)
        val picking = PickTargets(ActorId.PLAYER, Picking.OfSpell(MAGIC_MISSILE_ID, null), listOf(goblin), 3, true, listOf(GOBLIN))
        val expected = listOf(
            PickTargets.Offered.Add(goblin, 1) to "+goblin",
            PickTargets.Offered.TakeBack(goblin) to "-goblin",
            PickTargets.Offered.Back to "back",
        )

        // When
        val actual = picking.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest offers spending the hit die, then finishing, then changing gear, each under its own option`() {
        // Given
        val resting = ShortRestChoice(CharacterClass.HitDie.D6, gear = true, RestStart(mapOf(ActorId.PLAYER to RestStart.Member(1, 0))))
        val expected = listOf(
            ShortRestChoice.Next.Spend(CharacterClass.HitDie.D6) to "spend",
            ShortRestChoice.Next.Finish to "finish",
            ShortRestChoice.Next.ChangeGear to "gear",
        )

        // When
        val actual = resting.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each command is offered under its own name`() {
        // Given
        val commanding = ChooseCommand(ActorId.PLAYER, COMMAND.id, GOBLIN, listOf(HALT, GROVEL))
        val expected = listOf(HALT to "Halt", GROVEL to "Grovel")

        // When
        val actual = commanding.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each square to aim at is offered under its column and row, then something else`() {
        // Given
        val aim = AimArea.Aim(Square(5, 4), listOf(GOBLIN))
        val aiming = AimArea(ActorId.PLAYER, SLEEP.id, null, listOf(aim))
        val expected = listOf(AimArea.Aimed.At(aim) to "5,4", AimArea.Aimed.Back to "back")

        // When
        val actual = aiming.offered.map { it.what to it.option.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `being done with gear after a find carries on`() {
        // Given
        val choosing = GearChoice(DndFrame.GearStep(0, Coins.of(0), emptyList()), listOf(GearChoice.Change.Equip(SrdItems.shield, "Shield")))
        val expected = DndFrame.CarryOn

        // When
        val actual = choosing.answered(choosing.done.id)

        // Then
        assertEquals(expected, actual)
    }
}
