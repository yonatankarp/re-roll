package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.aPlayerWithNoCharacter
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// How Hollis's turn at the roadside is drawn: grouped under headings when it offers one of his own actions, else one
// plain list, as it is out of a fight or for a creature with neither a character nor a stat block.

private val LONGSWORD = srdItem("longsword")
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)
private val SWING = TurnChoice.Use(KnownAction.Id.Wielded(LONGSWORD), ROADSIDE_GOBLIN_1, UNHURT)
private val OFF_HAND = TurnChoice.OffHand(KnownAction.Id.Wielded(LONGSWORD), ROADSIDE_GOBLIN_1, UNHURT, nick = false)
private val DRINK = TurnChoice.Drink(ActorId.PLAYER, srdItem("potion-of-healing"), "Potion of Healing")
private val SECOND_WIND = TurnChoice.UseFeature(
    ActorId.PLAYER, Feature.Id(requireNotNull(ContentId.parse("srd52:feature/second-wind"))), 0, "Second Wind",
)
private val EXTENDING = TurnChoice.Extend(ActorId.PLAYER, SECOND_WIND.feature, 0, "Second Wind")
private val DODGE = TurnChoice.Dodge(TurnChoice.Spending.Action)

class TurnHeadingsTest {
    @Test
    fun `a turn is drawn under attacks then actions then items then the rest`() {
        // Given
        val expected = listOf(
            "Attacks" to listOf("tactic:offhand|roadside:goblin-warrior-1|weapon:srd52:item/longsword", "weapon:srd52:item/longsword|roadside:goblin-warrior-1"),
            "Actions" to listOf("tactic:dodge"),
            "Items" to listOf("item:srd52:item/potion-of-healing|player"),
            "Other" to listOf("pass", "move", "feature:srd52:feature/second-wind:0|player", "extend:srd52:feature/second-wind:0|player", "flee"),
        )

        // When
        val actual = drawn(
            TurnChoice.Pass, DRINK, TurnChoice.Move(30), OFF_HAND, SECOND_WIND, EXTENDING, DODGE, SWING, TurnChoice.Flee(0),
        ).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn offering none of the creatures own actions is one plain list`() {
        // Given
        val expected = listOf(null to listOf("tactic:dodge", "move", "pass"))

        // When
        val actual = drawn(DODGE, TurnChoice.Move(30), TurnChoice.Pass).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying heros turn is one plain list`() {
        // Given
        val expected = listOf(null to listOf("deathSave"))

        // When
        val actual = drawn(TurnChoice.DeathSave).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn out of a fight is one plain list`() {
        // Given
        val expected = listOf(null to listOf("weapon:srd52:item/longsword|roadside:goblin-warrior-1", "pass"))

        // When
        val actual = drawn(SWING, TurnChoice.Pass, state = HOLLIS_CHOSEN).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn of a creature with no character and no stat block is one plain list`() {
        // Given
        val expected = listOf(null to listOf("weapon:srd52:item/longsword|roadside:goblin-warrior-1", "pass"))

        // When
        val actual = drawn(SWING, TurnChoice.Pass, state = aFight(aPlayerWithNoCharacter())).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn of a creature not in the run is one plain list`() {
        // Given
        val expected = listOf(null to listOf("weapon:srd52:item/longsword|roadside:goblin-warrior-1", "pass"))

        // When
        val actual = drawn(SWING, TurnChoice.Pass, actor = ActorId("stranger")).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn whose only action is a feature is grouped with the rest`() {
        // Given
        val expected = listOf("Other" to listOf("feature:srd52:feature/second-wind:0|player", "pass"))

        // When
        val actual = drawn(SECOND_WIND, TurnChoice.Pass).headings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn whose only action is offered last is grouped`() {
        // Given
        val expected = listOf(
            "Attacks" to listOf("weapon:srd52:item/longsword|roadside:goblin-warrior-1"),
            "Other" to listOf("pass", "move"),
        )

        // When
        val actual = drawn(TurnChoice.Pass, TurnChoice.Move(30), SWING).headings()

        // Then
        assertEquals(expected, actual)
    }
}
