package com.yonatankarp.reroll.story.plot

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Verdicts are SlugSchema's (engine/story/adventure.ts), from the "slug" rows of oracle-story.ts.
class SlugTest {
    @Test
    fun readsLowercaseWordsWithDashes() {
        val slugs = listOf("a", "0", "road", "safe-road", "a--b", "a-", "9lives", "0-0", "007", "zebra", "fizz", "k9")
        for (text in slugs) {
            assertEquals(text, Slug.parse(text)?.toString())
        }
    }

    @Test
    fun refusesAnythingElse() {
        val refused = listOf(
            "", "-a", "-", "Road", "roAd", "ROAD", "road ", " road", "ro ad", "road\n", "\nroad", "ro_ad", "ro.ad",
            "ro/ad", "ro:ad", "é", "roadé", "١",
        )
        for (text in refused) assertNull(Slug.parse(text), "\"$text\" should not be a slug")
    }
}
