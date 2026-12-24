package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin warrior (Dexterity 15) cursed by the warlock's Hex, hiding: its Stealth check against DC 15 on d20s showing 16
// then 3. Cursed in Dexterity it keeps the lower of two; cursed in Strength the curse doesn't touch the check.

private fun aGoblinHindered(ability: Ability) = aGoblin(effects = listOf(hexedInRound(), hinderedInRound(ability)))

private fun theCheckOf(goblin: Actor): Occurrence<DndEvent> {
    val fight = anArena(goblin to Square(5, 4), aWarlockHexing() to Square(5, 8))
    return fight.hidden(fight.actors.getValue(GOBLIN), HEX_RULEBOOK, ScriptedDice(listOf(16, 3))).first()
}

private fun stealth(natural: Int, total: Int, setAside: Int? = null): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(
        GOBLIN, face(natural), total,
        DndEvent.RollReported.Against.Check(Dc.of(15), DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth)),
        setAside?.let(::face),
    ),
)

class HexedCheckTest {
    @Test
    fun `a goblin cursed in dexterity hides with the lower of two d20s`() {
        // Given
        val expected = stealth(3, 5, setAside = 16)

        // When
        val actual = theCheckOf(aGoblinHindered(Ability.Dexterity))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin cursed in strength hides with one d20`() {
        // Given
        val expected = stealth(16, 18)

        // When
        val actual = theCheckOf(aGoblinHindered(Ability.Strength))

        // Then
        assertEquals(expected, actual)
    }
}
