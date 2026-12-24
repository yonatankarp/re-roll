package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The other d20 of a roll with Advantage or Disadvantage, as a save keeps it beside the one that counted: read back as
// it was, written only where a second die was rolled, and absent from a roll saved before rolls kept it.

/** The player's Perception check with Advantage: 17 counted against DC 12, the 4 set aside. */
private val A_CHECK_WITH_ADVANTAGE =
    DndEvent.RollReported(ActorId.PLAYER, D20Face.of(17), 20, DndEvent.RollReported.Against.Check(Dc.of(12)), D20Face.of(4))

/** The goblin's attack at the player with Disadvantage: 3 counted against AC 16, the 18 set aside. */
private val AN_ATTACK_WITH_DISADVANTAGE = DndEvent.RollReported(
    THE_GOBLIN, D20Face.of(3), 7, DndEvent.RollReported.Against.Attack(ActorId.PLAYER, 16, AttackOutcome.Miss), D20Face.of(18),
)

/** The goblin's Wisdom save on one die. */
private val A_SAVE_ON_ONE_DIE =
    DndEvent.RollReported(THE_GOBLIN, D20Face.of(11), 11, DndEvent.RollReported.Against.Save(Ability.Wisdom, Dc.of(13)))

class SetAsideSavedTest {
    @Test
    fun `rolls with a die set aside read back with the die they set aside`() {
        // Given
        val save = aSaveHolding(events = listOf(A_CHECK_WITH_ADVANTAGE, AN_ATTACK_WITH_DISADVANTAGE))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with a die set aside writes the face it set aside`() {
        // Given
        val expected = """{"kind":"dnd5.5e:rollReported","actor":"player","natural":17,"total":20,""" +
            """"against":{"is":"check","dc":12},"setAside":4}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(A_CHECK_WITH_ADVANTAGE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll on one die writes no die set aside`() {
        // Given
        val expected = false

        // When
        val actual = "setAside" in theJsonOfTheOneIn(aSaveHolding(events = listOf(A_SAVE_ON_ONE_DIE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll saved before rolls kept the die set aside reads as one with none`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(events = listOf(A_CHECK_WITH_ADVANTAGE.copy(setAside = null))))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:rollReported","actor":"player","natural":17,"total":20,"against":{"is":"check","dc":12}}"""),
        )

        // Then
        assertEquals(expected, actual)
    }
}
