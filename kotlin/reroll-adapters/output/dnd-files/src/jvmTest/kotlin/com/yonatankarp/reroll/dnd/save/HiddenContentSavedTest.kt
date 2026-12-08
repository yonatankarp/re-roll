package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.rulebook.aClass
import com.yonatankarp.reroll.dnd.rulebook.fileOf
import com.yonatankarp.reroll.dnd.rulebook.rulebookWith
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.run.StoredSaves
import kotlin.test.Test
import kotlin.test.assertEquals

// A save names a hero's class, species and background by id, so it loads where content of higher precedence prints
// another of the same name and only that one is offered.
class HiddenContentSavedTest {
    @Test
    fun `a hero of a class another of its name hides reads back as it was`() {
        // Given
        val rulebook = rulebookWith(mapOf("classes/c.yaml" to fileOf(aClass("[{ level: 1 }]", name = "Fighter"))))
        val saves = StoredSaves(DndRecords(rulebook))
        val fighter = Actor(
            ActorId.PLAYER, Actor.Side.Party, 12, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            SRD_FIGHTER.build, false, null,
        )
        val save = aSaveHolding(state = DndState(listOf(fighter)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = saves.read(saves.write(save))

        // Then
        assertEquals(expected, actual)
    }
}
