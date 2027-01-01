package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Storage
import kotlin.test.Test
import kotlin.test.assertEquals

private const val GHOST_AND_WOLF = "- { id: a:foe/ghost, name: Ghost, menace: 1 }\n- { id: a:foe/wolf, name: Wolf, menace: 1 }\n"
private const val ADA_A_GHOST = "- { id: ada, name: Ada, pronouns: p, motive: m, statsId: a:foe/ghost }\n"
private const val TOME = "plugins/assets/tome"

// The face an art index's entry gives in its picture comes with the picture wherever the entry's picture is shown, and
// never with another entry's, though both name one picture.
class FacesTest {
    private fun read(index: String, write: Storage.() -> Unit = {}): Content.Read<*, *, *, *, *> =
        when (val content = anAdventure(mapOf("foes/a.yaml" to GHOST_AND_WOLF, "npcs.yaml" to ADA_A_GHOST, "assets/index.json" to index), write).read()) {
            is Content.Read -> content
            is Content.Refused -> error("Refused: ${content.issues}")
        }

    private fun Map<ContentId, Likeness>.byName() = entries.associate { (id, likeness) -> "$id" to likeness }

    private fun shown(path: String, face: Likeness.Face? = null) = Likeness(PicturePath.of(path), face)

    @Test
    fun `two monsters in one picture have each their own face in it, and a third whose entry gives none has none`() {
        // Given
        val index = """[{"file": "pack.webp", "monster": "a:foe/ghost", "face": {"x": 0.25, "y": 0.125, "size": 0.2}},
            {"file": "pack.webp", "monster": "a:foe/wolf", "face": {"x": 0.75, "y": 0.5, "size": 1}},
            {"file": "pack.webp", "monster": "a:foe/owl"}]"""
        val expected = mapOf(
            "a:foe/ghost" to shown("$A/assets/pack.webp", Likeness.Face.of(0.25, 0.125, 0.2)),
            "a:foe/wolf" to shown("$A/assets/pack.webp", Likeness.Face.of(0.75, 0.5, 1.0)),
            "a:foe/owl" to shown("$A/assets/pack.webp"),
        )

        // When
        val actual = read(index).tokens.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the picture that wins brings its own face, or none, never the losing picture's`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost"},
            {"file": "wolf.webp", "monster": "a:foe/wolf", "face": {"x": 0.5, "y": 0.25, "size": 0.5}}]"""
        val book = """[{"file": "ghost.webp", "monster": "a:foe/ghost", "face": {"x": 0.1, "y": 0.1, "size": 0.1}},
            {"file": "wolf.webp", "monster": "a:foe/wolf", "face": {"x": 0.1, "y": 0.1, "size": 0.1}}]"""
        val expected = mapOf(
            "a:foe/ghost" to shown("$A/assets/ghost.webp"),
            "a:foe/wolf" to shown("$A/assets/wolf.webp", Likeness.Face.of(0.5, 0.25, 0.5)),
        )

        // When
        val actual = read(index) { file("$TOME/index.json", book) }.tokens.byName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a person's portrait has the face its entry gives, an npc's borrowed token its monster's, and a class picture its own`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost", "face": {"x": 0.5, "y": 0.25, "size": 0.5}},
            {"file": "hero.webp", "people": ["a:pregen/hero"], "face": {"x": 0.4, "y": 0.2, "size": 0.3}},
            {"file": "fighter.webp", "classes": ["a:class/fighter"], "face": {"x": 0.6, "y": 0.1, "size": 0.2}}]"""
        val expected = listOf(
            shown("$A/assets/ghost.webp", Likeness.Face.of(0.5, 0.25, 0.5)),
            shown("$A/assets/hero.webp", Likeness.Face.of(0.4, 0.2, 0.3)),
            shown("$A/assets/fighter.webp", Likeness.Face.of(0.6, 0.1, 0.2)),
        )

        // When
        val content = read(index)
        val actual = listOf(
            content.portraits.byName()["a:npc/ada"],
            content.portraits.byName()["a:pregen/hero"],
            content.classPictures.of(requireNotNull(ContentId.parse("a:class/fighter")), null),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a face whose numbers cannot be one is left out, and its picture and the rest of the index still shown`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost", "face": {"x": 1.5, "y": 0.5, "size": 0.5}},
            {"file": "wolf.webp", "monster": "a:foe/wolf", "face": {"x": 0.5, "y": 0.5, "size": 0.5}}]"""
        val expected = mapOf(
            "a:foe/ghost" to shown("$A/assets/ghost.webp"),
            "a:foe/wolf" to shown("$A/assets/wolf.webp", Likeness.Face.of(0.5, 0.5, 0.5)),
        )

        // When
        val actual = read(index).tokens.byName()

        // Then
        assertEquals(expected, actual)
    }
}
