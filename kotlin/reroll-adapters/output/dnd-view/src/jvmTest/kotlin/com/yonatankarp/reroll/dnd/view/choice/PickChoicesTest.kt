package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Picking the creatures a spell goes to, one by one: Dara Wynn blessing her side, and Corin Vale aiming Magic Missile's
// three darts, at the roadside, and Hollis Brand picking for a feature.

private const val BLESS = "spell:srd52:spell/bless|pick"
private const val MAGIC_MISSILE = "spell:srd52:spell/magic-missile|pick"
private const val GOBLIN_1 = "roadside:goblin-warrior-1"
private const val GOBLIN_2 = "roadside:goblin-warrior-2"

// Bless needs a Holy Symbol worth 5 GP, had while the party holds that much.
private val THE_CLERIC_WITH_A_HOLY_SYMBOLS_WORTH =
    aRunAs(SRD_CLERIC).after(listOf(Occurrence.Own(DndEvent.TreasureFound(ActorId.PLAYER, Coins.of(500), emptyList(), emptyList()))))

class PickChoicesTest {
    @Test
    fun `before anyone is blessed each creature in reach is offered by name with its hit points`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(THE_CLERIC_WITH_A_HOLY_SYMBOLS_WORTH, ROADSIDE_FIGHT, "replay-0")
        val expected = listOf("+player" to "Add Dara Wynn (10 HP)", "back" to "Choose something else")

        // When
        val actual = playing.after(turn, BLESS).second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once one is blessed the spell may be cast at those so far or one taken back`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(THE_CLERIC_WITH_A_HOLY_SYMBOLS_WORTH, ROADSIDE_FIGHT, "replay-0")
        val (picking, _) = playing.after(turn, BLESS)
        val expected = listOf(
            "cast" to "Cast Bless (1 of 3)",
            "-player" to "Remove Dara Wynn",
            "back" to "Choose something else",
        )

        // When
        val actual = playing.after(picking, "+player").second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dart is offered at each foe by its name and hit points`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
        val expected = listOf(
            "+$GOBLIN_1" to "One at Goblin Warrior 1 (10 HP)",
            "+$GOBLIN_2" to "One at Goblin Warrior 2 (10 HP)",
            "back" to "Choose something else",
        )

        // When
        val actual = playing.after(turn, MAGIC_MISSILE).second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darts aimed at a foe are counted and one may be taken back`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
        val (none, _) = playing.after(turn, MAGIC_MISSILE)
        val (one, _) = playing.after(none, "+$GOBLIN_1")
        val expected = listOf(
            "+$GOBLIN_1" to "One at Goblin Warrior 1 (10 HP, 2 aimed)",
            "-$GOBLIN_1" to "Take one back from Goblin Warrior 1",
            "+$GOBLIN_2" to "One at Goblin Warrior 2 (10 HP)",
            "back" to "Choose something else",
        )

        // When
        val actual = playing.after(one, "+$GOBLIN_1").second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every dart aimed the spell may be cast and each foe aimed at offers one back`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
        val (none, _) = playing.after(turn, MAGIC_MISSILE)
        val (one, _) = playing.after(none, "+$GOBLIN_1")
        val (two, _) = playing.after(one, "+$GOBLIN_1")
        val expected = listOf(
            "cast" to "Cast Magic Missile (3 of 3)",
            "-$GOBLIN_1" to "Take one back from Goblin Warrior 1",
            "-$GOBLIN_2" to "Take one back from Goblin Warrior 2",
            "back" to "Choose something else",
        )

        // When
        val actual = playing.after(two, "+$GOBLIN_2").second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking for a feature names the feature`() {
        // Given
        val feature = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/preserve-life")))
        val preserveLife = Picking.OfFeature(feature, 0, "Preserve Life")
        val picking = PickTargets(
            ActorId.PLAYER, preserveLife, listOf(PickTargets.Candidate(ActorId.PLAYER, 10)), 1, darts = false,
            picked = listOf(ActorId.PLAYER),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:targets:player:1", ActorId.PLAYER, "Pick", picking.options, picking)
        val expected = listOf(
            "cast" to "Cast Preserve Life (1 of 1)",
            "-player" to "Remove Hollis Brand",
            "back" to "Choose something else",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), THE_ROADSIDE).labels()

        // Then
        assertEquals(expected, actual)
    }
}

