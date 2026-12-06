package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// A run is taken up from what its save says happened, never played again from the seed its header names: so a save
// whose header names another seed than the one its run was played from still stands where the run stood.
class LoadRunSeedTest {
    private val keeping = Keeping()
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)
    private val kept = SaveName(GOBLIN_AMBUSH, "kept")

    // The fight saved as the first goblin's cost is asked, from bot-4, kept as if started from another seed.
    private fun keptUnderAnotherSeed() = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0").also { played ->
        val save = keeping.saveOf(played)
        keeping.keep(kept, Save(save.header.copy(seed = Seed("other")), save.log))
    }

    @Test
    fun `a run kept under another seed plays on with the dice it stood at`() {
        // Given
        val played = keptUnderAnotherSeed()
        val expected = keeping.saveOf(played.answering("spendLuck", "takeTime", "0")).log

        // When
        val actual = keeping.saveOf(loadRun(kept).session.answering("spendLuck", "takeTime", "0")).log

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run kept under another seed is saved again with the log it was loaded with`() {
        // Given
        val played = keptUnderAnotherSeed()
        val expected = keeping.saveOf(played).log

        // When
        val actual = keeping.saveOf(loadRun(kept).session).log

        // Then
        assertEquals(expected, actual)
    }
}
