package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TOKENS
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.dnd.view.words.likenessOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "plugins/adventures/goblin-ambush/assets/goblin-warrior.webp"
private const val PREGEN_PORTRAIT = "books/assets/a-book/hollis.webp"
private const val CLASS_PICTURE = "plugins/rules/srd52/assets/fighter.webp"

// A fighter's token on the board is its monster's picture, as the content draws it, and the kind of creature the
// party first sees is that monster by its name and picture; a character has neither, nor has a monster drawn by none.
// A hero played as a pregen is drawn by the pregen's portrait, where the content has one, else by the picture of their
// class, as their sheet is.
class TokensTest {
    private val drawn = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS)
    private val undrawn = WordsOf(SHIPPED_NAMES)
    private val unnamed = WordsOf(emptyMap(), tokens = SHIPPED_TOKENS)

    private fun actorsByName() = THE_ROADSIDE.actors.keys.sortedBy { it.value }

    @Test
    fun `each goblin warrior is drawn by the goblin warrior's picture, and the hero by none`() {
        // Given
        val ids = actorsByName()
        val expected = ids.associateWith { if (it == ActorId.PLAYER) null else Likeness(PicturePath.of(WARRIOR)) }

        // When
        val actual = ids.associateWith { drawn.likenessOf(THE_ROADSIDE.actors.getValue(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin warrior is first seen as a goblin warrior, and the hero as no kind at all`() {
        // Given
        val ids = actorsByName()
        val expected = ids.associateWith { if (it == ActorId.PLAYER) null else Combat.Fighter.Kind("Goblin Warrior", PicturePath.of(WARRIOR)) }

        // When
        val actual = ids.associateWith { drawn.kindOf(THE_ROADSIDE.actors.getValue(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that borrows no picture has no token and no kind, while the others of its kind keep theirs`() {
        // Given
        val goblins = THE_ROADSIDE.actors.values.filter { it.monster != null }
        val unlike = goblins.first().id
        val words = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, borrowingNone = setOf(unlike))
        val picture = PicturePath.of(WARRIOR)
        val expected = goblins.associate { it.id to if (it.id == unlike) null to null else Likeness(picture) to Combat.Fighter.Kind("Goblin Warrior", picture) }

        // When
        val actual = goblins.associate { it.id to (words.likenessOf(it) to words.kindOf(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster the content draws no picture for has no token and no kind`() {
        // Given
        val goblin = THE_ROADSIDE.actors.values.first { it.monster != null }
        val expected = null to null

        // When
        val actual = undrawn.likenessOf(goblin) to undrawn.kindOf(goblin)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster the content names not keeps its token but has no kind`() {
        // Given
        val goblin = THE_ROADSIDE.actors.values.first { it.monster != null }
        val expected = Likeness(PicturePath.of(WARRIOR)) to null

        // When
        val actual = unnamed.likenessOf(goblin) to unnamed.kindOf(goblin)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero played as a pregen is drawn by the pregen's portrait, and the goblins still by their tokens`() {
        // Given
        val hero = THE_ROADSIDE.actors.getValue(ActorId.PLAYER)
        val pregen = requireNotNull(hero.pregen).content.toString()
        val words = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, portraits = mapOf(pregen to PREGEN_PORTRAIT))
        val ids = actorsByName()
        val expected = ids.associateWith { Likeness(PicturePath.of(if (it == ActorId.PLAYER) PREGEN_PORTRAIT else WARRIOR)) }

        // When
        val actual = ids.associateWith { words.likenessOf(THE_ROADSIDE.actors.getValue(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a portrait of someone else leaves the hero drawn by none`() {
        // Given
        val words = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, portraits = mapOf("srd52:pregen/rogue" to PREGEN_PORTRAIT))
        val expected = null

        // When
        val actual = words.likenessOf(THE_ROADSIDE.actors.getValue(ActorId.PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero whose pregen has no portrait is drawn by the picture of their class and species`() {
        // Given
        val hero = THE_ROADSIDE.actors.getValue(ActorId.PLAYER)
        val build = requireNotNull(hero.build)
        val drawnAs = build.levels.first().characterClass.id.content.toString() to build.species.id.toString()
        val words = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, classPictures = mapOf(drawnAs to CLASS_PICTURE))
        val expected = Likeness(PicturePath.of(CLASS_PICTURE))

        // When
        val actual = words.likenessOf(hero)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's token, a pregen's portrait and a class's picture each show the face in their own picture`() {
        // Given
        val hero = THE_ROADSIDE.actors.getValue(ActorId.PLAYER)
        val pregen = requireNotNull(hero.pregen).content.toString()
        val build = requireNotNull(hero.build)
        val drawnAs = build.levels.first().characterClass.id.content.toString() to build.species.id.toString()
        val goblin = THE_ROADSIDE.actors.values.first { it.monster != null }
        val (goblins, pregens, fighters) = listOf(0.2, 0.4, 0.6).map { Likeness.Face.of(it, 0.3, 0.5) }
        val faces = mapOf(WARRIOR to goblins, PREGEN_PORTRAIT to pregens, CLASS_PICTURE to fighters)
        val asPregen = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, portraits = mapOf(pregen to PREGEN_PORTRAIT), faces = faces)
        val asFighter = WordsOf(SHIPPED_NAMES, tokens = SHIPPED_TOKENS, classPictures = mapOf(drawnAs to CLASS_PICTURE), faces = faces)
        val expected = listOf(Likeness(PicturePath.of(WARRIOR), goblins), Likeness(PicturePath.of(PREGEN_PORTRAIT), pregens), Likeness(PicturePath.of(CLASS_PICTURE), fighters))

        // When
        val actual = listOf(asPregen.likenessOf(goblin), asPregen.likenessOf(hero), asFighter.likenessOf(hero))

        // Then
        assertEquals(expected, actual)
    }
}
