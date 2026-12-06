package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem

// How a scene may sound: one of these, or none at all.
private val AMBIENCES =
    listOf("wind", "cave", "town", "rain", "storm", "campfire", "sea", "swamp", "temple", "interior", "none")

private val ASSET_PATH = Regex("assets/[^\\\\:]+")

/**
 * A scene as a story file writes it, and the picture it shows, if any, which must be one of the plugin's own. Its
 * title, sound and whether the party may rest there are for the screen.
 */
internal class SceneDraft(
    val id: Scene.Id,
    val art: String?,
    val text: String,
    val textVariants: List<Pair<ConditionDraft, String>>,
    val choices: List<ChoiceDraft>,
) {
    companion object {
        // A picture of the plugin's own, inside its assets/.
        private val art: Reads<String> = { value, at ->
            when (val text = Read.text()(value, at)) {
                is Got.Flawed -> text
                is Got.Value -> gotUnless(
                    listOfNotNull(
                        Problem.OutsideAssets.takeIf { !ASSET_PATH.matches(text.value) },
                        Problem.DotSegments.takeIf { text.value.split("/").any { it == "." || it == ".." } },
                    ).map { Flaw(at, it) },
                ) { text.value }
            }
        }

        private val textVariant: Reads<Pair<ConditionDraft, String>> = Read.map {
            val condition = required("when", ConditionDraft.condition)
            val text = required("text", Read.text(least = 1))
            done { condition.read to text.read }
        }

        val scene: Reads<SceneDraft> = Read.map {
            val id = required("id", Read.slug)
            optional("title", Read.text(least = 1))
            val text = required("text", Read.text(least = 1))
            val textVariants = defaulted("textVariants", emptyList(), Read.list(item = textVariant))
            val art = optional("art", art)
            optional("ambience", Read.word(AMBIENCES))
            defaulted("rest", true, Read.truth)
            val choices = defaulted("choices", emptyList(), Read.list(item = ChoiceDraft.choice))
            done { SceneDraft(Scene.Id(id.read), art.read, text.read, textVariants.read, choices.read) }
        }
    }
}
