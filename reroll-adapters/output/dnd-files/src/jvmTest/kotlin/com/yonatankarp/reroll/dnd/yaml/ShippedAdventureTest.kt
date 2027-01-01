package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.REARGUARD_FIGHT_AS_SHIPPED
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT_AS_SHIPPED
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** The repository, whose `plugins` hold the goblin-ambush adventure and the SRD 5.2 as they ship. */
private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

// The [adventure] as it ships, read with D&D's parts kept.
private fun shipped(adventure: String): Pair<RecordedParts, DndContent> =
    RecordedParts().let { parts -> parts to repository.content(parts, adventure = adventure) }

private val goblinAmbush by lazy { shipped("goblin-ambush") }

private val hauntedHouse by lazy { shipped("haunted-house") }

// What an encounter of the road plays as, with every start its map writes: four for the party, three for monsters.
private fun DndEncounter.onTheRoad() = battlemap?.seen(party = 4, monsters = 3)

// What the author of a shipped adventure is told, or nothing when it reads well.
private fun DndContent.told(): List<String> = when (this) {
    is Content.Read -> emptyList()
    is Content.Refused -> issues.map { it.message }
}

// Tam the Peddler's wares, at the given discount.
private fun tamsShop(discount: Int) = DndEffect.VisitShop(
    Shop(
        Merchant.of("Tam the Peddler"),
        listOf(Shop.Stock(srdItem("potion-of-healing"), quantity = 3)) +
            listOf("dagger", "shortsword", "shortbow", "leather-armor", "shield").map { Shop.Stock(srdItem(it)) },
        discount,
    ),
)

// The shipped D&D adventures, read through D&D's files: every effect, check and encounter they hold plays.
class ShippedAdventureTest {
    @Test
    fun `the goblin ambush opens`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = goblinAmbush.second.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its effects are inspiration, treasure, a level, two rests, the peddlers shop at two prices and a companions approval`() {
        // Given
        val expected = listOf(
            DndEffect.GrantInspiration,
            DndEffect.Treasure(Coins.of(1200), listOf(srdItem("spell-scroll-magic-missile"))),
            DndEffect.LevelUp,
            DndEffect.ShortRest,
            DndEffect.LongRest,
            tamsShop(discount = 0),
            tamsShop(discount = 20),
            DndEffect.Approval(1),
        )

        // When
        val actual = goblinAmbush.first.effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its checks are perception against 12 and persuasion against 10`() {
        // Given
        val expected: List<DndCheck> =
            listOf(DndCheck.OfSkill(Skill.Perception, Dc.of(12)), DndCheck.OfSkill(Skill.Persuasion, Dc.of(10)))

        // When
        val actual = goblinAmbush.first.checks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its encounters are the roadside and the rearguard`() {
        // Given
        val expected = listOf(ROADSIDE_FIGHT_AS_SHIPPED.seen(), REARGUARD_FIGHT_AS_SHIPPED.seen())

        // When
        val actual = goblinAmbush.first.encounters.map { it.seen() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its encounters are fought on the road map with every start it writes`() {
        // Given
        val expected = listOf(ROADSIDE_FIGHT_AS_SHIPPED.onTheRoad(), REARGUARD_FIGHT_AS_SHIPPED.onTheRoad())

        // When
        val actual = goblinAmbush.first.encounters.map { it.onTheRoad() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its own monster plays as the chief the rules are tested with`() {
        // Given
        val chief = requireNotNull(ContentId.parse("goblin-ambush:monster/chief"))
        val expected = seen(SrdMonsters.goblinChief)

        // When
        val actual = when (val read = goblinAmbush.second) {
            is Content.Read -> listOfNotNull(read.library.entry(chief)).filterIsInstance<MonsterEntry>().single().monster.let(::seen)
            is Content.Refused -> error("Refused: ${read.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house opens`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = hauntedHouse.second.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house grants inspiration and asks for athletics against 13`() {
        // Given
        val expected = listOf(listOf(DndEffect.GrantInspiration), listOf(DndCheck.OfSkill(Skill.Athletics, Dc.of(13))))

        // When
        val actual = listOf(hauntedHouse.first.effects, hauntedHouse.first.checks)

        // Then
        assertEquals(expected, actual)
    }
}
