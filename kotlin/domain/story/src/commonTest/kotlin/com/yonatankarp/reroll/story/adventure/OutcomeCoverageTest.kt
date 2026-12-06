package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.fixtures.D6
import com.yonatankarp.reroll.story.fixtures.adventure
import com.yonatankarp.reroll.story.fixtures.check
import com.yonatankarp.reroll.story.fixtures.checkOf
import com.yonatankarp.reroll.story.fixtures.choice
import com.yonatankarp.reroll.story.fixtures.clockAt
import com.yonatankarp.reroll.story.fixtures.clockId
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.findings
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.hallWith
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.scene
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretId
import com.yonatankarp.reroll.story.fixtures.twice
import com.yonatankarp.reroll.story.fixtures.uncovered
import com.yonatankarp.reroll.story.fixtures.undeclared
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.Risk
import kotlin.test.Test
import kotlin.test.assertEquals

private fun keys(vararg names: String) = names.map(Outcomes::Key)

// A system with more ways out than d6, whose groups overlap, two of them naming the same outcomes, one naming an
// outcome twice and one naming none.
private val WIDE = Outcomes(
    keys("crit", "hit", "graze", "miss"),
    mapOf(
        Outcomes.Name("good") to keys("crit", "hit"),
        Outcomes.Name("notMiss") to keys("crit", "hit", "graze"),
        Outcomes.Name("bad") to keys("graze", "miss"),
        Outcomes.Name("great") to keys("crit", "hit"),
        Outcomes.Name("pair") to keys("hit", "hit"),
        Outcomes.Name("nothing") to emptyList(),
    ),
)

/** What is found in the hall when it holds a check with a result of each of these names. */
private fun asked(outcomes: Outcomes, names: List<String>) =
    findings(adventure(scenes = hallWith(checkOf(*names.toTypedArray())), outcomes = outcomes))

// Each verdict is what validateAdventure reports for the same adventure (oracle-story6.ts, sections
// "OutcomeCoverageTest"): `scene "hall": outcome "mixed" is not covered` is uncovered("mixed") here, `is covered
// twice` is twice(…) and `undeclared outcome "nope"` is undeclared("nope").
class OutcomeCoverageTest {
    // "d6 …" rows, four of them the cases of tests/loader.test.ts (an undeclared, an uncovered and a twice-covered
    // outcome, and outcomes covered through a group). Undeclared names come first, as written, then each outcome
    // in the system's order, whatever order the results are in.
    @Test
    fun `a check needs one result for each outcome of the system`() {
        // Given
        val expected = mapOf<List<String>, List<Finding>?>(
            listOf("hit", "mixed", "miss") to null,
            listOf("miss", "hit", "mixed") to null,
            listOf("notMiss", "miss") to null,
            listOf("hit", "miss") to listOf(uncovered("mixed")),
            listOf("notMiss", "hit", "miss") to listOf(twice("hit")),
            listOf("hit", "mixed", "miss", "success") to listOf(undeclared("success")),
            emptyList<String>() to listOf(uncovered("hit"), uncovered("mixed"), uncovered("miss")),
            listOf("mixed", "miss") to listOf(uncovered("hit")),
            listOf("hit", "mixed") to listOf(uncovered("miss")),
            listOf("notMiss") to listOf(uncovered("miss")),
            listOf("notMiss", "mixed", "miss") to listOf(twice("mixed")),
            listOf("nope", "hit", "mixed", "miss") to listOf(undeclared("nope")),
            listOf("hit", "nope", "mixed", "miss") to listOf(undeclared("nope")),
            listOf("zz", "hit", "aa") to
                listOf(undeclared("zz"), undeclared("aa"), uncovered("mixed"), uncovered("miss")),
            listOf("Hit", "mixed", "miss") to listOf(undeclared("Hit"), uncovered("hit")),
            listOf("notmiss", "miss") to listOf(undeclared("notmiss"), uncovered("hit"), uncovered("mixed")),
        )

        // When
        val actual = expected.keys.associateWith { asked(D6, it) }

        // Then
        assertEquals(expected, actual)
    }

    // "wide …" rows: groups that overlap cover an outcome twice however many of them do (hit, three times, is
    // found once); a group that names an outcome twice covers it twice by itself; a group of none is declared
    // and covers nothing; and d6's "mixed" is no outcome of this system.
    @Test
    fun `a group covers each outcome it names`() {
        // Given
        val expected = mapOf<List<String>, List<Finding>?>(
            listOf("good", "bad") to null,
            listOf("bad", "good") to null,
            listOf("crit", "hit", "graze", "miss") to null,
            listOf("good", "great", "bad") to listOf(twice("crit"), twice("hit")),
            listOf("good", "notMiss", "miss") to listOf(twice("crit"), twice("hit")),
            listOf("notMiss", "bad") to listOf(twice("graze")),
            listOf("good", "notMiss", "hit", "bad") to listOf(twice("crit"), twice("hit"), twice("graze")),
            listOf("pair", "crit", "graze", "miss") to listOf(twice("hit")),
            listOf("nothing", "crit", "hit", "graze", "miss") to null,
            listOf("nothing") to listOf(uncovered("crit"), uncovered("hit"), uncovered("graze"), uncovered("miss")),
            listOf("miss", "nope", "good") to listOf(undeclared("nope"), uncovered("graze")),
            listOf("mixed", "crit", "hit", "graze", "miss") to listOf(undeclared("mixed")),
        )

        // When
        val actual = expected.keys.associateWith { asked(WIDE, it) }

        // Then
        assertEquals(expected, actual)
    }

    // "cased …" rows: outcomes whose keys differ only by case are two outcomes, each with its own result.
    @Test
    fun `outcomes are told apart by case`() {
        // Given
        val cased = Outcomes(keys("hit", "Hit", "miss"))
        val expected = mapOf<List<String>, List<Finding>?>(
            listOf("hit", "Hit", "miss") to null,
            listOf("hit", "miss") to listOf(uncovered("Hit")),
            listOf("Hit", "miss") to listOf(uncovered("hit")),
        )

        // When
        val actual = expected.keys.associateWith { asked(cased, it) }

        // Then
        assertEquals(expected, actual)
    }

    // "d6 miss,9,x,1" row, where Kotlin differs on purpose. TypeScript reports 1, 9, x: a JavaScript object lists
    // keys that look like numbers first, in number order. Kotlin keeps the results as the adventure wrote them.
    @Test
    fun `undeclared results are found in the order written`() {
        // Given
        val results = listOf("miss", "9", "x", "1")
        val expected = listOf(undeclared("9"), undeclared("x"), undeclared("1"), uncovered("hit"), uncovered("mixed"))

        // When
        val actual = asked(D6, results)

        // Then
        assertEquals(expected, actual)
    }

    // "keys x, 2, 1" row, where Kotlin differs on purpose for the same reason: TypeScript looks through the
    // results as 1, 2, x and so reports xc, xb, xa. Kotlin goes through them as written.
    @Test
    fun `a checks results are looked through in the order written`() {
        // Given
        val hall = ReferenceOrigin.InScene(sceneId("hall"))
        val scenes = hallWith(
            check("x" to effects(goto("xa")), "2" to effects(goto("xb")), "1" to effects(goto("xc"))),
        )
        val outcomes = Outcomes(keys("x", "2", "1"))
        val expected: List<Finding> =
            listOf("xa", "xb", "xc").map { UnknownReference(Reference.Scene(sceneId(it)), hall) }

        // When
        val actual = findings(adventure(scenes = scenes, outcomes = outcomes))

        // Then
        assertEquals(expected, actual)
    }

    // "every check of every scene" row: a faulty check first, last and alone among a scene's choices, in the first,
    // a middle and the last scene, each finding naming its own scene; the attic's check is sound.
    @Test
    fun `every check of every scene is asked`() {
        // Given
        val scenes = listOf(
            scene("hall", checkOf("hit", "mixed"), choice(goto("attic")), checkOf("hit", "mixed", "miss", "nope")),
            scene("attic", checkOf("notMiss", "miss"), choice(goto("cellar"))),
            scene("end"),
            scene("cellar", choice(goto("end")), checkOf("notMiss", "mixed", "miss")),
        )
        val expected = listOf(uncovered("miss"), undeclared("nope"), twice("mixed", "cellar"))

        // When
        val actual = findings(adventure(scenes = scenes))

        // Then
        assertEquals(expected, actual)
    }

    // "a check's condition, cover and results" row: what a check choice names is looked up like a direct choice's
    // (its condition, then each result's effects, a result the system never declared included), with what is
    // wrong with the cover in between.
    @Test
    fun `a checks results name things like any effects`() {
        // Given
        val hall = ReferenceOrigin.InScene(sceneId("hall"))
        val scenes = hallWith(
            check(
                "nope" to effects(goto("x2")), "hit" to effects(reveal("x3"), goto("attic")),
                "miss" to effects(goto("x4")),
                condition = clockAt("x1"),
            ),
        )
        val expected = listOf(
            UnknownReference(Reference.Clock(clockId("x1")), hall), undeclared("nope"), uncovered("mixed"),
            UnknownReference(Reference.Scene(sceneId("x2")), hall),
            UnknownReference(Reference.Secret(secretId("x3")), hall),
            UnknownReference(Reference.Scene(sceneId("x4")), hall),
        )

        // When
        val actual = findings(adventure(scenes = scenes))

        // Then
        assertEquals(expected, actual)
    }

    // Without its "miss" the caller's map is one outcome short, and with "nope" it has one too many.
    @Test
    fun `a check keeps its results when the callers map changes`() {
        // Given
        val results =
            listOf("hit", "mixed", "miss").associateTo(mutableMapOf()) { Outcomes.Name(it) to effects(goto("attic")) }
        val check = Choice.Check<Nothing, Nothing, D6Check>(null, "Try it", null, D6Check(Risk.Low), results)
        val expected = null

        // When
        results.remove(Outcomes.Name("miss"))
        results[Outcomes.Name("nope")] = effects(goto("x1"))
        val actual = findings(adventure(scenes = hallWith(check)))

        // Then
        assertEquals(expected, actual)
    }
}
