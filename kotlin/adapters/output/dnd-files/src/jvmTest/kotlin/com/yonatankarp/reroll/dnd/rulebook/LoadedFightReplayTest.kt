package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.FIGHTER_ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.PlayedOn
import com.yonatankarp.reroll.dnd.system.Playing
import com.yonatankarp.reroll.dnd.system.REARGUARD_ON_HARD
import com.yonatankarp.reroll.dnd.system.REARGUARD_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.ROADSIDE_ON_STORY
import com.yonatankarp.reroll.dnd.system.ROGUE_REARGUARD_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.ROGUE_ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.replayed
import com.yonatankarp.reroll.dnd.yaml.RecordedParts
import com.yonatankarp.reroll.dnd.yaml.content
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** The repository, whose `plugins` hold the goblin ambush and the SRD 5.2 as they ship. */
private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** The goblin ambush as it ships, read once: its rulebook, its fights by name and its pregens by name. */
private val goblinAmbush: PlayedOn by lazy {
    val parts = RecordedParts()
    val rulebook = when (val assembled = repository.content(parts, adventure = "goblin-ambush").assembled("goblin-ambush")) {
        is Assembled.Built -> assembled.rulebook
        is Assembled.Refused -> error("Refused: ${assembled.findings}")
    }
    PlayedOn(
        DndSystem(rulebook),
        parts.encounters.associateBy { it.id.value },
        rulebook.pregens.associateBy { it.id.toString().substringAfterLast('/') },
    )
}

// The shipped goblin ambush fights, read from its files and the SRD's and played by the script of the replays, log
// what they log on the content the rules are tested with, which is what the replays recorded.
class LoadedFightReplayTest {
    @Test
    fun `the roadside fight on normal read from the content plays as it always has`() {
        // Given
        val expected = ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = replayed(ROADSIDE_ON_NORMAL, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight on story read from the content plays as it always has`() {
        // Given
        val expected = ROADSIDE_ON_STORY.log.toList()

        // When
        val actual = replayed(ROADSIDE_ON_STORY, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on normal read from the content plays as it always has`() {
        // Given
        val expected = REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = replayed(REARGUARD_ON_NORMAL, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard read from the content plays as it always has`() {
        // Given
        val expected = REARGUARD_ON_HARD.log.toList()

        // When
        val actual = replayed(REARGUARD_ON_HARD, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's roadside fight on normal read from the content plays as it always has, masteries and all`() {
        // Given
        val expected = FIGHTER_ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = replayed(FIGHTER_ROADSIDE_ON_NORMAL, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's roadside fight on normal read from the content plays as it always has, its sneak attack and all`() {
        // Given
        val expected = ROGUE_ROADSIDE_ON_NORMAL.log.toList()

        // When
        val actual = replayed(ROGUE_ROADSIDE_ON_NORMAL, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's rearguard on normal read from the content plays as it always has`() {
        // Given
        val expected = ROGUE_REARGUARD_ON_NORMAL.log.toList()

        // When
        val actual = replayed(ROGUE_REARGUARD_ON_NORMAL, Playing.ByTheScript, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard on hard read from the content plays by the rules' policy as on the content the rules are tested with`() {
        // Given
        val expected = replayed(REARGUARD_ON_HARD, Playing.EveryoneByPolicy)

        // When
        val actual = replayed(REARGUARD_ON_HARD, Playing.EveryoneByPolicy, goblinAmbush)

        // Then
        assertEquals(expected, actual)
    }
}
