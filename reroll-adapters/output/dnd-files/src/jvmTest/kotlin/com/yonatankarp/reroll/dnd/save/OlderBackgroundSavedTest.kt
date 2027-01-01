package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.rulebook.fileOf
import com.yonatankarp.reroll.dnd.rulebook.id
import com.yonatankarp.reroll.dnd.rulebook.rulebookWith
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.save.run.StoredSaves
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero of an older book's background is saved in the records every hero is: its increase on any abilities, and the
// origin feat its background asks, under the background's own key.
class OlderBackgroundSavedTest {
    private val rulebook = rulebookWith(
        mapOf(
            "backgrounds/b.yaml" to fileOf(
                "{ id: 'a:background/wanderer', name: Wanderer, abilities: [str, dex, con, int, wis, cha], skills: [], " +
                    "choices: [{ kind: feat, id: wanderer, category: origin }] }",
            ),
        ),
    )

    private val rules = DndSystem(rulebook)

    private fun asked(frame: DndFrame): MakeHero = rules.runFrame(frame, DndState(emptyList()), noDice()).next
        .filterIsInstance<Next.Ask<DndFrame, *>>().map { it.decision.resume }.filterIsInstance<MakeHero>().single()

    private fun MakeHero.then(change: SheetChange): MakeHero = asked(DndFrame.ChangeSheet(sheet, change))

    @Test
    fun `a wanderer raising charisma and wisdom who took skilled at its background reads back as it was`() {
        // Given
        val wanderer = checkNotNull(rulebook.background(id("a:background/wanderer")))
        val started = asked(DndFrame.StartSheet(null)).then(SheetChange.ChooseBackground(wanderer))
        val raised = started.then(started.changes.single { it.option.id.value == "increase:cha:2,wis:1" })
        val made = raised.then(raised.changes.single { it.option.id.value == "pick:wanderer-feat=srd52:feat/skilled" })
        val save = aSaveHolding(frames = listOf(DndFrame.ChangeSheet(made.sheet, SheetChange.Accept)))
        val saves = StoredSaves(DndRecords(rulebook))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = saves.read(saves.write(save))

        // Then
        assertEquals(expected, actual)
    }
}
