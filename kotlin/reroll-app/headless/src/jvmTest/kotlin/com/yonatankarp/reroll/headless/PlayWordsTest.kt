package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The play command in words: the screen as text, each line a choice named by its number or its label, or a word such
// as save or saves, until quit.
class PlayWordsTest {
    @Test
    fun `a hero is picked by number and the cellar door by its label`() {
        // Given
        val typed = listOf("1", "try the cellar door", "quit")
        val expected = Written(
            listOf(
                "Seed bot-0. Type a number or label, or: act <ids…>, save <name>, saves, load <name>, delete <name>, restart [seed], json, quit.",
                "",
                "Choose your character.",
                "  1. Human Cleric",
                "  2. Human Fighter",
                "  3. Human Rogue",
                "  4. Human Wizard",
                "  5. Ready hero: Barbarian",
                "  6. Ready hero: Bard",
                "  7. Ready hero: Cleric",
                "  8. Ready hero: Druid",
                "  9. Ready hero: Fighter",
                "  10. Ready hero: Monk",
                "  11. Ready hero: Paladin",
                "  12. Ready hero: Ranger",
                "  13. Ready hero: Rogue",
                "  14. Ready hero: Sorcerer",
                "  15. Ready hero: Warlock",
                "  16. Ready hero: Wizard",
                "  17. Build a hero yourself",
                ">   You are playing Dara Wynn, a Human Cleric.",
                "",
                "The hallway smells of cold ash and old roses.",
                "",
                "",
                "Dara Wynn: HP 10/10, AC 16",
                "  1. Try the cellar door",
                "  2. Talk to the caretaker",
                "  3. Short rest (1 hour)",
                "  4. Long rest (8 hours)",
                "  5. Stow Mace",
                "  6. Stow Shortbow",
                "  7. Stow Scale Mail",
                "  8. Stow Shield",
                "> ",
                "The door is warm to the touch, and something pounds back hard enough to rattle the hinges.",
                "",
                "",
                "Slow footsteps cross the floor above, though the house has no upstairs.",
                "",
                "",
                "Dara Wynn: HP 10/10, AC 16",
                "  1. Keep moving",
                "  2. Short rest (1 hour)",
                "  3. Long rest (8 hours)",
                "  4. Stow Mace",
                "  5. Stow Shortbow",
                "  6. Stow Scale Mail",
                "  7. Stow Shield",
                "> ",
            ).joinToString("\n"),
            0,
        )

        // When
        val actual = playShipped(listOf("haunted-house", "--seed=bot-0", "--difficulty=normal"), typed)

        // Then
        assertEquals(expected, actual)
    }
}
