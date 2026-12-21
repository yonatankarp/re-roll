package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.yaml.aShelf
import com.yonatankarp.reroll.dnd.yaml.content
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.yaml.content.Content
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** Magic plate with no price: its +1 version made as Plate Armor, were it offered, would be any trained companion's. */
private const val WARD_PLATE = "{ id: 'a:item/ward-plate', name: Ward Plate, type: magicItem, category: armor, rarity: rare, " +
    "text: T, bonuses: [{ to: ac, amount: 1 }] }"

private const val NAMED_PLATE = "a:item/ward-plate--1--plate-armor"

/** The adventure a holding the ward plate, its encounter's loot naming [named]. */
private fun aShelfWithWardPlate(vararg named: String) = aShelf(
    mapOf(
        "equipment/m.yaml" to "- $WARD_PLATE\n",
        "encounters.yaml" to "- { id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }], " +
            "loot: { items: [${named.joinToString { "'$it'" }}] } }\n",
    ),
)

/** What the companion of a run of [rules] carries as it sets out, made on each of eight seeds. */
private fun companionKits(rules: DndSystem): List<List<ContentId>> = (0 until 8).map { seed ->
    val party = listOf(
        RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player),
        RunSetup.Member(ActorId("ivy"), "Ivy", RunSetup.Member.Role.Companion),
    )
    val run = rules.createRun(RunSetup(mapOf(SystemSetting.Id("difficulty") to Option.Id("normal")), party, SeededDice(RngState.fromSeed("companion-$seed"))))
    run.actors.getValue(ActorId("ivy")).inventory.items
}

// An item found only by the id that names it, as a version of a magic item, is held apart from the content's list: it
// is found by its id, and never offered as a new character's gear, priceless as it may be.
class DerivedGearAssembledTest {
    @Test
    fun `a version an adventure names is found by its id and held apart from the content's list`() {
        // Given
        val expected = listOf(NAMED_PLATE) to false

        // When
        val read = aShelfWithWardPlate(NAMED_PLATE).content()
        val actual = when (read) {
            is Content.Read -> read.derived.map { "${it.id}" } to read.entries.any { "${it.id}" == NAMED_PLATE }
            is Content.Refused -> error("Refused: ${read.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a named plus one plate is the rulebook's armour by its id`() {
        // Given
        val plate = id(NAMED_PLATE)
        val expected = true

        // When
        val actual = rulebookWithNamedPlate().armor(plate) != null

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a named plus one plate is never a companion's starting armour`() {
        // Given
        val expected = companionKits(DndSystem(assembledRulebook(aShelfWithWardPlate())))

        // When
        val actual = companionKits(DndSystem(rulebookWithNamedPlate()))

        // Then
        assertEquals(expected, actual)
    }
}

private fun rulebookWithNamedPlate() = assembledRulebook(aShelfWithWardPlate(NAMED_PLATE))

private fun assembledRulebook(storage: Path) = when (val assembled = storage.content().assembled("a")) {
    is Assembled.Built -> assembled.rulebook
    is Assembled.Refused -> error("Refused: ${assembled.findings}")
}
