package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem

private val ASSET_PATH = Regex("assets/[^\\\\:]+")

/**
 * A scene as a story file writes it, and the picture it shows, if any, which must be one of the plugin's own. Its
 * [title], [art] and [ambience] are kept for the screen; whether the party may rest there is checked and not kept.
 */
internal class SceneDraft(
    val id: Scene.Id,
    val title: String?,
    val art: String?,
    val ambience: Ambience?,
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
            val title = optional("title", Read.text(least = 1))
            val text = required("text", Read.text(least = 1))
            val textVariants = defaulted("textVariants", emptyList(), Read.list(item = textVariant))
            val art = optional("art", art)
            val ambience = optional("ambience", Read.word(Ambience.entries.map { it.word }))
            defaulted("rest", true, Read.truth)
            val choices = defaulted("choices", emptyList(), Read.list(item = ChoiceDraft.choice))
            done {
                SceneDraft(
                    Scene.Id(id.read), title.read, art.read,
                    ambience.read?.let { word -> Ambience.entries.first { it.word == word } },
                    text.read, textVariants.read, choices.read,
                )
            }
        }
    }
}
