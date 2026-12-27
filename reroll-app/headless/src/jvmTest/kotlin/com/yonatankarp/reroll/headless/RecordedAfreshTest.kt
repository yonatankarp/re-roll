@file:OptIn(ExperimentalPathApi::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Recorded
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.Test
import kotlin.test.assertEquals

// Every case of the corpus recorded afresh over the tree as it is, against its kept recording, byte for byte. A
// recording this game made is the same; the D&D cases this game plays otherwise than recorded are pinned at the
// first line where this game plays them otherwise, until a change of play records them afresh on purpose.
class RecordedAfreshTest {
    private val fresh: List<FreshCase> by lazy {
        val saves = Files.createTempDirectory("recorded-afresh-")
        try {
            freshCases(repository, repository.resolve(BLACKBOX_CASES), saves)
        } finally {
            saves.deleteRecursively()
        }
    }

    @Test
    fun `a fresh recording of each case is its kept one byte for byte up to the line each is pinned at`() {
        // Given
        val expected = PINNED

        // When
        val actual = fresh.associate { case ->
            case.listed.path to when (val recorded = case.recorded) {
                is Recorded.Failed -> "not recorded: ${recorded.said}"
                is Recorded.Case -> case.differsFrom()?.let { "line $it" }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        // The d6 cases, and the D&D cases this game plays as recorded, record the same. Each D&D case pinned differs
        // from the step its line holds (the case's head is 9 lines, then a step a line, the start's first):
        // - Another hero drawn: the bot picks another hero at the first decision than the recording's, a pregen or a
        //   ready hero of another class, so its run is one of its own from there.
        // - The first turn in the fight: its prompt, the small print of its options (DndBlackBoxPartsTest pins where it
        //   differs) and the turn order's words are this game's own.
        // - The short rest's card: this game shows the rest taken above the choices, which the recording does not.
        // - The scene after the restart: a companion's spell is offered between the scene's choices (differences.json,
        //   cast-between-fights).
        val PINNED: Map<String, String?> = mapOf(
            "d6/goblin-ambush/bot-0.json" to null,
            "d6/goblin-ambush/bot-1.json" to null,
            "d6/goblin-ambush/bot-3.json" to null,
            "d6/goblin-ambush/bot-4.json" to null,
            "d6/haunted-house/bot-0.json" to null,
            "d6/haunted-house/bot-2.json" to null,
            "d6/haunted-house/bot-3.json" to null,
            "d6/haunted-house/bot-5.json" to null,
            "d6/goblin-ambush/answer-by-number.json" to null,
            "d6/goblin-ambush/answer-by-id.json" to null,
            "d6/goblin-ambush/answer-by-label.json" to null,
            "d6/goblin-ambush/not-a-choice.json" to null,
            "d6/goblin-ambush/act.json" to null,
            "d6/goblin-ambush/act-partly-refused.json" to null,
            "d6/goblin-ambush/save-load.json" to null,
            "d6/haunted-house/answer-by-label.json" to null,
            "d6/haunted-house/save-load.json" to null,
            "d6/goblin-ambush/restart.json" to null,
            "d6/goblin-ambush/saves-listing.json" to null,
            "dnd/goblin-ambush/smart-story-bot-0.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/smart-normal-bot-0.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/smart-hard-bot-0.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/smart-normal-bot-1.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/random-story-bot-1.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/random-normal-bot-2.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/random-hard-bot-45.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/random-normal-bot-21.json" to "line 11", // another hero drawn
            "dnd/goblin-ambush/answer-forms.json" to null,
            "dnd/goblin-ambush/not-a-choice.json" to null,
            "dnd/goblin-ambush/map-move.json" to "line 15", // the first turn in the fight
            "dnd/goblin-ambush/save-load-in-combat.json" to "line 15", // the first turn in the fight
            "dnd/goblin-ambush/rest-and-sheet.json" to "line 12", // the short rest's card
            "dnd/haunted-house/smart-normal-bot-0.json" to "line 11", // another hero drawn
            "dnd/haunted-house/random-story-bot-1.json" to "line 11", // another hero drawn
            "dnd/haunted-house/random-hard-bot-2.json" to "line 11", // another hero drawn
            "dnd/haunted-house/restart.json" to "line 14", // the scene after the restart
        )
    }
}
