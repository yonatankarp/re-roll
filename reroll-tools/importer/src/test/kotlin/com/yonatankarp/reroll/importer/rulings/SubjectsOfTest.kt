package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals

// What a ruling rules on, over the invented headings of a compendium of questions and errata.
class SubjectsOfTest {
    private fun ruledOn(case: String): List<String> =
        RulingCases.place(case).let { subjectsOf(RulingCases.verdicts, it.at, "new", RulingCases.index, RulingCases::bookOf, it.glossary) }

    // The old importer also took both things named Hush, a spell and an item, which the question leaves open.
    @Test
    fun `a question rules on the names it prints, not on a feature its section shares a name with`() {
        // Given
        val cases = listOf("a question's section and its names", "a question beside a question")
        val expected = listOf(listOf("hb:class/warden"), RulingCases.ruledOn("a question beside a question"))

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    // The old importer also took Hush, printed only as the end of the longer name "Scroll of Hush".
    @Test
    fun `a question rules on its class's section, once where it names the class too`() {
        // Given
        val cases = listOf("a question in a class's section", "a question in a class's section naming the class")
        val expected = listOf(listOf("hb:class/warden", "hb:item/scroll"), RulingCases.ruledOn("a question in a class's section naming the class"))

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question rules on every class and feat its section is linked to, whichever the section is told as`() {
        // Given
        val linked = listOf("hb:feature/warden-spellwork", "hb:class/warden", "hb:feat/quiet-mind").map(RulingCases.index.byId::getValue)
        val verdicts = listOf(
            Verdict.Linked(Heading("sa/0001-x", "sa", "0001-x.md", 2, "Spellwork", ""), linked.first(), linked.drop(1)),
            Verdict.Missing(Heading("sa/0001-x#q", "sa", "0001-x.md", 3, "Is it loud?", ""), "ruling"),
        )
        val expected = listOf("hb:class/warden", "hb:feat/quiet-mind")

        // When
        val actual = subjectsOf(verdicts, 1, "new", RulingCases.index, RulingCases::bookOf)

        // Then
        assertEquals(expected, actual)
    }

    // The Duskborn is a species of two books and a spell; the section states the species beside the class it is told as.
    @Test
    fun `a shared name means the kind of any entry its section states`() {
        // Given
        fun entity(id: String, name: String) =
            Entity(id = id, plugin = id.substringBefore(':'), kind = id.substringAfter(':').substringBefore('/'), name = name, edition = "new")
        val entities = listOf(
            entity("hb:class/warden", "Warden"),
            entity("hb:species/duskborn", "Duskborn"),
            entity("fs:species/duskborn", "Duskborn"),
            entity("hb:spell/duskborn", "Duskborn"),
        )
        val verdicts = listOf(
            Verdict.Linked(Heading("sa/0001-x", "sa", "0001-x.md", 2, "Wardens", ""), entities[0], listOf(entities[1])),
            Verdict.Missing(Heading("sa/0001-x#q", "sa", "0001-x.md", 3, "Is Duskborn quiet?", ""), "ruling"),
        )
        val expected = listOf("hb:class/warden", "hb:species/duskborn", "fs:species/duskborn")

        // When
        val actual = subjectsOf(verdicts, 1, "new", EntityIndex(entities), RulingCases::bookOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question rules on the feat its section is about, a sibling question passed over`() {
        // Given
        val cases = listOf("a question in a feat's section", "a question below a question in a feat's section", "a question in no linked section")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum rules on its entry in the book its top heading names`() {
        // Given
        val cases = listOf("an erratum's entry")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum of a book the library lacks rules on nothing`() {
        // Given
        val cases = listOf("an erratum of a book the library lacks")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum whose name is a rules term rules on the term alone`() {
        // Given
        val cases = listOf("an erratum whose name is a term", "a term's erratum", "a plural term's erratum")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum drops its page and its glossary label`() {
        // Given
        val cases = listOf("a labelled term's erratum", "a labelled term's erratum with the glossary's kinds")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `other lore is an erratum's entry where nothing else has its name, and only by that name`() {
        // Given
        val cases = listOf("other lore's erratum", "other lore's erratum outside the glossary's kinds", "other lore's erratum by another name", "an erratum of a spell and other lore of one name")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an erratum finds no feature by its last word, no ruling and no other book's entry`() {
        // Given
        val cases = listOf("an erratum naming only a feature's last word", "an erratum naming a ruling", "an erratum naming another book's entry")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a place with no heading is no ruling`() {
        // Given
        val cases = listOf("no ruling there", "past the last heading")
        val expected = cases.map(RulingCases::ruledOn)

        // When
        val actual = cases.map(::ruledOn)

        // Then
        assertEquals(expected, actual)
    }

    // A ruling's about links, by the entries' ids and not their names alone: of features several owners share, the one
    // of the owner the question or its section names; nothing a name leaves open between kinds, nothing the question
    // calls another kind, and nothing it prints only as the end of a longer name.
    @Test
    fun `a question rules on the entries its ids pin down, and on nothing a name leaves open`() {
        // Given
        val cases = mapOf(
            "a feature several owners share, none named" to listOf("hb:feature/warden-vigil", "hb:feature/keeper-vigil"),
            "a named owner picks its feature" to listOf("hb:class/keeper", "hb:feature/keeper-vigil"),
            "an owner in lower case picks its feature" to listOf("hb:feature/keeper-vigil"),
            "a section's owner picks its feature" to listOf("hb:class/warden", "hb:feature/warden-vigil"),
            "a subclass the question calls a feature" to listOf("hb:class/warden"),
            "another owner's subclass the question names" to listOf("hb:class/warden", "hb:subclass/keeper-lamp-oath"),
            "a name of two kinds" to emptyList(),
            "a name ending a longer name" to listOf("hb:item/lantern-of-dusk"),
            "a section's own feature at the end of a longer name" to listOf("hb:feature/keeper-vigil"),
            "a copy that leaves out its owner's class" to listOf("hb:feature/warden-lore-chant", "hb:feature/lore-chant"),
        )
        val expected = cases.values.toList()

        // When
        val actual = cases.keys.map { ruledOn("about: $it") }

        // Then
        assertEquals(expected, actual)
    }

    // A name of two kinds that the question pins down: a class beside a monster where the question also names the
    // class's feature or subclass, and an item beside a spell where it counts the thing ("a +1 Buckler", "Bucklers").
    @Test
    fun `a question's own words settle a name of two kinds`() {
        // Given
        val cases = mapOf(
            "a class whose feature is named, not the monster of its name" to listOf("hb:class/tender", "hb:feature/tender-graft"),
            "a class ending its named subclass's name" to listOf("hb:subclass/tender-circle-of-moss", "hb:class/tender"),
            "a class and a monster of one name" to emptyList(),
            "an item counted with a bonus" to listOf("hb:item/buckler"),
            "an item counted in the plural" to listOf("hb:item/buckler"),
            "a name of two kinds, uncounted" to emptyList(),
        )
        val expected = cases.values.toList()

        // When
        val actual = cases.keys.map { ruledOn("about: $it") }

        // Then
        assertEquals(expected, actual)
    }

    // A species's trait and a sidekick's feature by their owners: "Magic Resistance" in a question about creatures is
    // no one species's, "a half-orc" is no orc, and where no owner is named a feature whose owner the books hold no
    // class, subclass or species for (a sidekick's) is passed over.
    @Test
    fun `a question rules on a species's trait only where it names the species`() {
        // Given
        val cases = mapOf(
            "a species trait whose species goes unnamed" to emptyList(),
            "a species trait of the species named" to listOf("hb:feature/mossling-bark-hide"),
            "a species named as the end of a longer one" to listOf("hb:feature/half-thorn-stubborn"),
            "a feature of an owner the books hold no entry for" to listOf("hb:feature/warden-watch", "hb:feature/keeper-watch"),
            "a species named alone, a longer one ending in its name unnamed" to listOf("hb:feature/thorn-stubborn"),
        )
        val expected = cases.values.toList()

        // When
        val actual = cases.keys.map { ruledOn("about: $it") }

        // Then
        assertEquals(expected, actual)
    }
}
