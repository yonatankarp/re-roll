package com.yonatankarp.reroll.story

import kotlin.test.Test
import kotlin.test.assertEquals

class SecretTest {
    // SecretSchema: clues is min(2), counted as written, so two clues in one scene are two ("secret clues" rows of
    // oracle-story.ts; tests/loader.test.ts "requires secrets to have at least two clues").
    @Test
    fun needsTwoClues() {
        val verdicts = mapOf(
            emptyList<String>() to "Secret letter needs at least two clues",
            listOf("hall") to "Secret letter needs at least two clues",
            listOf("hall", "attic") to null,
            listOf("hall", "hall") to null,
            listOf("hall", "attic", "hall") to null,
        )
        assertEquals(
            verdicts,
            verdicts.keys.associateWith { scenes -> refusal { Secret(secretId("letter"), scenes.map(::sceneId)) } },
        )
    }

    @Test
    fun keepsItsClueScenesWhenTheCallersListChanges() {
        val scenes = mutableListOf(sceneId("hall"), sceneId("attic"), sceneId("hall"))
        val secret = Secret(secretId("letter"), scenes)
        scenes.clear()
        assertEquals(listOf(sceneId("hall"), sceneId("attic"), sceneId("hall")), secret.clueScenes)
    }
}
