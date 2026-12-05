package com.yonatankarp.reroll.kernel.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import com.yonatankarp.reroll.kernel.Version

class SystemRequirementTest {
    // The id and range the TypeScript SystemRequirementSchema reads from each text (oracle-2b.ts "sysreq" rows), and
    // what satisfiesCaret says of that range (its "caret" rows, and tests/semver.test.ts for ^1 and ^0).
    @Test
    fun readsTheSystemBeforeTheAtSignAndTheRangeAfterIt() {
        val rows = listOf(
            Triple("d6@^1", "d6", mapOf(Version(1, 4, 0) to true, Version(2, 0, 0) to false)),
            Triple(
                "a.b@^1.2.3",
                "a.b",
                mapOf(Version(1, 2, 3) to true, Version(1, 9, 0) to true, Version(1, 2, 2) to false, Version(2, 0, 0) to false),
            ),
            Triple("0@^0", "0", mapOf(Version(0, 3, 0) to true, Version(1, 0, 0) to false)),
        )
        for ((text, system, accepted) in rows) {
            val requirement = assertNotNull(SystemRequirement.parse(text), text)
            assertEquals(system, requirement.system.value, text)
            assertEquals(accepted, accepted.mapValues { (version, _) -> requirement.range.accepts(version) }, text)
        }
    }

    // Every text the TypeScript SystemRequirementSchema rejects in oracle-2b.ts: a part missing, a part malformed,
    // a second at sign before, between and after, and space at either end.
    @Test
    fun rejectsTextThatIsNotSystemAtRange() {
        val malformed = listOf(
            "", "@", "d6", "^1", "d6^1", "d6@", "@^1", "d6@1", "d6@^", "d6@~1", "d6@^1.2.3.4", "D6@^1", "d6:^1",
            "^1@d6", "a@b@^1", "d6@@^1", "d6@^1@", "d6 @^1", "d6@^1 ", " d6@^1", "d6@^1\n",
        )
        // The TypeScript schema accepts this one; a range part that does not fit an Int is refused on purpose (CaretRange).
        assertNull(SystemRequirement.parse("d6@^99999999999"))
        for (text in malformed) assertNull(SystemRequirement.parse(text), "\"$text\" should not parse")
    }
}
