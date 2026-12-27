package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// #361: a save-resolved action that ends the grapple it starts from, such as a Swallow, ties none of its conditions to
// Grappled (`endsWith: grappled`): the tie would end them as soon as the grapple goes. The save-resolved grapples that
// tie their Restrained to their own Grappled (the Constricts, Engulf, Whelm) wait on #277 and are not counted here.

/**
 * Each save-resolved action of the SRD's monsters that removes the Grappled on a failed save, as "file id: name", with
 * whether it carries `endsWith: grappled`.
 */
private val SWALLOWS: Map<String, Boolean> by lazy {
    SRD52.resolve("monsters").listDirectoryEntries("*.yaml").sorted().flatMap { file ->
        val entries = (readYaml(file.readText()) as? Yaml.Sequence)?.items.orEmpty().filterIsInstance<Yaml.Mapping>()
        entries.flatMap { entry -> saveActions(entry).map { "${file.name} ${(entry["id"] as? Yaml.Text)?.text}: ${it.first}" to it.second } }
    }.toMap()
}

// The named maps under [yaml] whose activation resolves by a save that removes the Grappled, each with whether a tie to
// Grappled is in it.
private fun saveActions(yaml: Yaml): List<Pair<String, Boolean>> = when (yaml) {
    is Yaml.Mapping -> {
        val resolution = (yaml["activation"] as? Yaml.Mapping)?.get("resolution") as? Yaml.Mapping
        val own = if ((resolution?.get("kind") as? Yaml.Text)?.text == "save" && removesGrappled(resolution["onFail"])) {
            listOf(((yaml["name"] as? Yaml.Text)?.text ?: "?") to tiesToGrappled(yaml))
        } else {
            emptyList()
        }
        own + yaml.entries.flatMap { saveActions(it.second) }
    }
    is Yaml.Sequence -> yaml.items.flatMap(::saveActions)
    is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
}

private fun removesGrappled(onFail: Yaml?): Boolean = (onFail as? Yaml.Sequence)?.items.orEmpty().filterIsInstance<Yaml.Mapping>()
    .any { (it["kind"] as? Yaml.Text)?.text == "removeCondition" && (it["condition"] as? Yaml.Text)?.text == "grappled" }

private fun tiesToGrappled(yaml: Yaml): Boolean = when (yaml) {
    is Yaml.Mapping -> (yaml["endsWith"] as? Yaml.Text)?.text == "grappled" || yaml.entries.any { tiesToGrappled(it.second) }
    is Yaml.Sequence -> yaml.items.any(::tiesToGrappled)
    is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

class ShippedSaveTiesTest {
    @Test
    fun `no swallow the srd ships ties a condition to the grapple it ends`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = SWALLOWS.filterValues { it }.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the census reads the swallows that end a grapple`() {
        // Given
        val expected = listOf("behir", "kraken", "purple-worm", "remorhaz", "tarrasque").map { "srd.yaml srd52:monster/$it: Swallow" }

        // When
        val actual = SWALLOWS.keys.filter { it.endsWith(": Swallow") }

        // Then
        assertEquals(expected, actual)
    }
}
