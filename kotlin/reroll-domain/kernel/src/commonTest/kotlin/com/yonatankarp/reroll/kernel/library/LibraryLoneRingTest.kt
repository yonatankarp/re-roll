package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.AlreadyReplaced
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacementCycle
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

// Entries that replace each other in a ring that nothing refers to, names or would replace. None of them would play
// under any id, their own included, so each is found in itself rather than lost without a word, after all else.
class LibraryLoneRingTest {
    @Test
    fun `an entry that replaces itself is found in itself`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = GOBLIN), entry(WOLF))
        val expected = listOf(ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)))

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two entries that replace each other are each found in themselves`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), entry(CLUB))
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin replaces the wolf, the wolf the bear, the bear the goblin: round the ring from the goblin comes the
    // bear before the wolf, which is listed first.
    @Test
    fun `each entry of a ring of three is found in the order the entries are listed`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = BEAR),
            entry(BEAR, replaces = GOBLIN),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
            ReplacementCycle(id(BESTIARY), content(BEAR), content(BEAR)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin and the wolf each carry an item nobody declares. Each is replaced, by the other, so nobody looks.
    @Test
    fun `what the entries of a ring refer to is not held to anything`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF, refersTo = listOf(NO_ITEM)),
            entry(WOLF, replaces = GOBLIN, refersTo = listOf(NO_ITEM)),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring is found under the pack that declares it`() {
        // Given
        val expansion = anExpansion(entry(GOBLIN_CHIEF, replaces = GOBLIN_CHIEF))
        val mill = anAdventure(requires = listOf(EXPANSION))
        val expected = listOf(ReplacementCycle(id(EXPANSION), content(GOBLIN_CHIEF), content(GOBLIN_CHIEF)))

        // When
        val actual = libraryOf(mill, expansion, theBestiary()).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The expansion's spiked club replaces the bestiary's club, and the homebrew's great club the spiked club, a
    // chain the mill names the start of. Beside it the goblin and the wolf replace each other.
    @Test
    fun `a ring beside a chain of replacements is the only thing found`() {
        // Given
        val bestiary = aBestiary(entry(GOBLIN, replaces = WOLF), entry(WOLF, replaces = GOBLIN), entry(CLUB))
        val homebrew = pack(
            HOMEBREW,
            entry("homebrew:item/great-club", replaces = SPIKED_CLUB),
            requires = listOf(EXPANSION),
        )
        val mill = anAdventure(requires = listOf(HOMEBREW), names = listOf(CLUB))
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(mill, homebrew, theExpansion(), bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin and the wolf replace each other. The wolf rider refers to the goblin, but the bear replaces the wolf
    // rider, so the rider never plays and nothing that plays leads into the ring.
    @Test
    fun `a replaced entry that refers into a ring does not lead into it`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
            entry(WOLF_RIDER, refersTo = listOf(GOBLIN)),
            entry(BEAR, replaces = WOLF_RIDER),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The goblin and the wolf replace each other. The wolf rider would replace the wolf too, and cannot, but the bear
    // replaces the wolf rider, so the rider never plays and nothing that plays leads into the ring.
    @Test
    fun `a replaced entry that would replace one of a ring does not lead into it`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
            entry(WOLF_RIDER, replaces = WOLF),
            entry(BEAR, replaces = WOLF_RIDER),
        )
        val expected = listOf(
            AlreadyReplaced(id(BESTIARY), content(WOLF_RIDER), content(WOLF), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The bear replaces itself and nothing leads to it. The goblin and the wolf replace each other, and the wolf
    // rider refers to the goblin.
    @Test
    fun `of two rings only the one nothing leads into is found in each of its entries`() {
        // Given
        val bestiary = aBestiary(
            entry(BEAR, replaces = BEAR),
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
            entry(WOLF_RIDER, refersTo = listOf(GOBLIN)),
        )
        val expected = listOf(
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(WOLF_RIDER)),
            ReplacementCycle(id(BESTIARY), content(BEAR), content(BEAR)),
        )

        // When
        val actual = libraryOf(bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }

    // The ring is listed first. The wolf rider after it carries an item nobody declares, and the mill sends a monster
    // nobody declares to fight.
    @Test
    fun `a ring nothing leads into is found after what entries refer to and what an adventure names`() {
        // Given
        val bestiary = aBestiary(
            entry(GOBLIN, replaces = WOLF),
            entry(WOLF, replaces = GOBLIN),
            entry(WOLF_RIDER, refersTo = listOf(NO_ITEM)),
        )
        val mill = anAdventure(requires = listOf(BESTIARY), names = listOf(NO_MONSTER))
        val expected = listOf(
            UnknownReference(id(BESTIARY), content(NO_ITEM), content(WOLF_RIDER)),
            UnknownReference(id(THE_MILL), content(NO_MONSTER), null),
            ReplacementCycle(id(BESTIARY), content(GOBLIN), content(GOBLIN)),
            ReplacementCycle(id(BESTIARY), content(WOLF), content(WOLF)),
        )

        // When
        val actual = libraryOf(mill, bestiary).findings()

        // Then
        assertEquals(expected, actual)
    }
}
