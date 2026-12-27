package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private val WARRIORS = Monster.Id(requireNotNull(ContentId.parse("srd52:monster/goblin-warrior")))

/** The adventure a whose choice has D&D leave a condition for the next fight, with [args] as written. */
private fun leaving(args: String) = doing("dnd5.5e:condition", args)

// A condition the story leaves for the party's next fight, as a story writes it: on the player's character unless
// written, a fear or a charm naming the stat block it is of, and no other condition naming one. One the rules do not
// play from a story is told at its place.
class StoryConditionReadTest {
    @Test
    fun `a fear of a stat block is the player's for the whole fight unless written otherwise`() {
        // Given
        val expected = listOf<DndEffect>(DndEffect.StoryCondition(Condition.Frightened, WARRIORS))

        // When
        val actual = leaving("{ condition: frightened, of: 'srd52:monster/goblin-warrior' }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition may reach the companions or the party, with a save, its rounds and its repeated save`() {
        // Given
        val wis = Disease.Save(Ability.Wisdom, Dc.of(15))
        val expected = listOf<DndEffect>(
            DndEffect.StoryCondition(Condition.Charmed, WARRIORS, DndEffect.Contagion.Who.Companions, wis),
            DndEffect.StoryCondition(
                Condition.Paralyzed, who = DndEffect.Contagion.Who.Party, rounds = 10,
                repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(12)),
            ),
        )

        // When
        val actual = leaving(
            "{ condition: charmed, of: 'srd52:monster/goblin-warrior', who: companions, save: { ability: wis, dc: 15 } }",
        ).parts().effects + leaving("{ condition: paralyzed, who: party, rounds: 10, repeats: { ability: con, dc: 12 } }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear without its source and a fall with one are refused at the source`() {
        // Given
        val expected = listOf(
            "dnd5.5e:condition.of: missing, expected text",
            "dnd5.5e:condition.of: not written in any way allowed here",
        )

        // When
        val actual = leaving("{ condition: frightened }").told() +
            leaving("{ condition: prone, of: 'srd52:monster/goblin-warrior' }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of a stat block the content does not hold is refused`() {
        // Given
        val expected = listOf("unknown reference \"srd52:monster/no-such-thing\"")

        // When
        val actual = leaving("{ condition: frightened, of: 'srd52:monster/no-such-thing' }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unknown condition, whom it reaches, its rounds and a key nobody knows are each told at their places`() {
        // Given
        val expected = listOf(
            "dnd5.5e:condition.condition: must be one of \"blinded\", \"charmed\", \"deafened\", \"frightened\", " +
                "\"grappled\", \"incapacitated\", \"invisible\", \"paralyzed\", \"petrified\", \"poisoned\", \"prone\", " +
                "\"restrained\", \"stunned\", \"unconscious\"",
            "dnd5.5e:condition.who: must be one of \"party\", \"player\", \"companions\"",
            "dnd5.5e:condition.rounds: must be at least 1",
            "dnd5.5e:condition: unknown key \"lasts\"",
        )

        // When
        val actual = leaving("{ condition: dazed }").told() + leaving("{ condition: prone, who: everyone }").told() +
            leaving("{ condition: prone, rounds: 0 }").told() + leaving("{ condition: prone, lasts: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappled, invisible and deafened are told, not refused`() {
        // Given
        val expected = listOf(
            "scenes.yaml dnd5.5e:condition.condition: grappled",
            "scenes.yaml dnd5.5e:condition.condition: invisible",
            "scenes.yaml dnd5.5e:condition.condition: deafened",
        )

        // When
        val actual = listOf("grappled", "invisible", "deafened").flatMap { leaving("{ condition: $it }").toldNotPlayed() }

        // Then
        assertEquals(expected, actual)
    }
}
