package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.monster.Monster
import kotlin.test.Test
import kotlin.test.assertEquals

/** The SRD's green hag, whose Ray of Sickness, a spell attack after her Claw, the rules do not play yet. */
private const val GREEN_HAG = "srd52:monster/green-hag"

/** The SRD's seahorse, whose one action, a Bubble Dash, the rules do not play yet. */
private const val SEAHORSE = "srd52:monster/seahorse"

// What the rules do not play keeps a run from playing where something names it, each found once where it is named; a
// stat block plays whatever of it is left out.
class AssemblyFindingsTest {
    @Test
    fun `an encounter fielding a monster with an attack left out keeps nothing from playing`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: e, monsters: [{ monster: '$GREEN_HAG' }] }"))
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding a monster none of whose actions plays fields its stat block`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: e, monsters: [{ monster: '$SEAHORSE', count: 2 }] }"))
        val expected = emptyList<KnownAction>()

        // When
        val actual = rulebookWith(files).monster(Monster.Id(id(SEAHORSE)))?.stats()?.actions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding monsters whose stat blocks play keeps nothing from playing`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior' }] }"))
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stats an npc takes from a kind the rules do not play keep the run from playing`() {
        // Given
        val files = mapOf("npcs.yaml" to fileOf("{ id: n, name: N, pronouns: they/them, motive: M, attitude: 0, statsId: 'srd52:condition/blinded' }"))
        val expected = listOf(Assembled.Finding.NotPlayed(id("srd52:condition/blinded"), null))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class granting what is no feature is found once and once more for each pregen taking it`() {
        // Given
        val files = mapOf(
            "classes/c.yaml" to fileOf(aClass("[{ level: 1, grants: ['srd52:spell/fire-bolt'] }]")),
            "pregens/p.yaml" to fileOf(aPregenNamed("x", characterClass = "a:class/c"), aPregenNamed("y", characterClass = "a:class/c")),
        )
        val expected = listOf(
            Assembled.Finding.NotPlayed(id("srd52:spell/fire-bolt"), id("a:class/c")),
            Assembled.Finding.NotPlayed(id("a:class/c"), id("a:pregen/x")),
            Assembled.Finding.NotPlayed(id("a:class/c"), id("a:pregen/y")),
        )

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen whose background does not raise what it raises cannot be built`() {
        // Given
        val pregen = aPregenNamed("x").replace("backgroundIncrease: { str: 2, con: 1 }", "backgroundIncrease: { wis: 2, con: 1 }")
        val files = mapOf("pregens/p.yaml" to fileOf(pregen))
        val expected = listOf(Assembled.Finding.BuildRefused(id("a:pregen/x"), CharacterBuild.Finding.IncreaseOutsideBackground(Ability.Wisdom)))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat granting several features is not played yet where a pregen takes it`() {
        // Given
        val feat = "{ id: 'a:feat/twice', name: Twice, category: origin, text: T, " +
            "grants: ['srd52:feature/alert', 'srd52:feature/savage-attacker'] }"
        val files = mapOf(
            "feats/f.yaml" to fileOf(feat),
            "pregens/p.yaml" to fileOf(aPregenNamed("x", "{ kind: feats, values: ['a:feat/twice'] }")),
        )
        val expected = listOf(Assembled.Finding.NotPlayed(id("a:feat/twice"), id("a:pregen/x")))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a variant a pregen picks that its feature does not print keeps the pregen from playing`() {
        // Given
        val answers = "{ kind: variant, feature: 'srd52:feature/divine-order', values: [poet] }"
        val files = mapOf("pregens/p.yaml" to fileOf(aPregenNamed("x", answers)))
        val expected = listOf(Assembled.Finding.NotPlayed(id("srd52:feature/divine-order"), id("a:pregen/x")))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background whose increase goes to any ability is one a pregen can take`() {
        // Given
        val background = "{ id: 'a:background/any', name: Any, abilities: [str, dex, con, int, wis, cha], skills: [] }"
        val pregen = aPregenNamed("x").replace("srd52:background/soldier", "a:background/any")
        val files = mapOf("backgrounds/b.yaml" to fileOf(background), "pregens/p.yaml" to fileOf(pregen))
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen raising each of an any-ability background's six by 2 cannot be built`() {
        // Given
        val background = "{ id: 'a:background/any', name: Any, abilities: [str, dex, con, int, wis, cha], skills: [] }"
        val pregen = aPregenNamed("x").replace("srd52:background/soldier", "a:background/any")
            .replace("{ str: 2, con: 1 }", "{ str: 2, dex: 2, con: 2, int: 2, wis: 2, cha: 2 }")
        val files = mapOf("backgrounds/b.yaml" to fileOf(background), "pregens/p.yaml" to fileOf(pregen))
        val expected = listOf(Assembled.Finding.BuildRefused(id("a:pregen/x"), CharacterBuild.Finding.IncreaseBeyondBackground(12)))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class giving a tool that is no item keeps the class from playing`() {
        // Given
        val characterClass = aClass("[{ level: 1 }]").replace("armor: [],", "armor: [], tools: ['srd52:spell/fire-bolt'],")
        val files = mapOf(
            "classes/c.yaml" to fileOf(characterClass),
            "pregens/p.yaml" to fileOf(aPregenNamed("x", characterClass = "a:class/c")),
        )
        val expected = listOf(
            Assembled.Finding.NotPlayed(id("srd52:spell/fire-bolt"), id("a:class/c")),
            Assembled.Finding.NotPlayed(id("a:class/c"), id("a:pregen/x")),
        )

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen carrying what is no item keeps the pregen from playing`() {
        // Given
        val pregen = aPregenNamed("x").replace("equipment: ['srd52:item/longsword']", "equipment: ['srd52:spell/fire-bolt']")
        val files = mapOf("pregens/p.yaml" to fileOf(pregen))
        val expected = listOf(Assembled.Finding.NotPlayed(id("srd52:spell/fire-bolt"), id("a:pregen/x")))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }
}
