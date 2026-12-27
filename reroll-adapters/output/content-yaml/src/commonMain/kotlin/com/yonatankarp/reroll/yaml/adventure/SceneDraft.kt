package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem

private val ASSET_PATH = Regex("assets/[^\\\\:]+")

// The sounds a scene may name, each by its word; `none` keeps it quiet.
private val AMBIENCES = Ambience.entries.associateBy { it.name.lowercase() }

/**
 * A scene as a story file writes it, its [title], the picture it shows ([art]), if any, which must be one of the
 * plugin's own, and the sound it names ([ambience]), if it names one; all are shown beside the story. Whether the party
 * may rest there ([rest]) is the story's: it offers the rule system's rests only where it may. The library headings it
 * names ([library]), each `<book>/<section id>`, are for the DM who runs it, as written, and so are the NPCs it says are
 * there ([present]): no rule reads them. Its [text] and each of its [textVariants] must be written, and may be written
 * empty, never as spaces alone.
 */
internal class SceneDraft(
    val id: Scene.Id,
    val title: String?,
    val art: String?,
    val ambience: Ambience?,
    val text: String,
    val textVariants: List<Pair<ConditionDraft, String>>,
    val choices: List<ChoiceDraft>,
    val rest: Boolean,
    val library: List<String> = emptyList(),
    val present: List<Npc.Id> = emptyList(),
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
            val text = required("text", Read.text(words = true))
            done { condition.read to text.read }
        }

        val scene: Reads<SceneDraft> = Read.map {
            val id = required("id", Read.slug)
            val title = optional("title", Read.text(least = 1))
            val text = required("text", Read.text(words = true))
            val textVariants = defaulted("textVariants", emptyList(), Read.list(item = textVariant))
            val art = optional("art", art)
            val ambience = optional("ambience", Read.word(AMBIENCES.keys.toList()))
            val rest = defaulted("rest", true, Read.truth)
            val choices = defaulted("choices", emptyList(), Read.list(item = ChoiceDraft.choice))
            val library = defaulted("library", emptyList(), Read.library)
            val present = defaulted("present", emptyList(), Read.list(item = Read.slug))
            done {
                SceneDraft(
                    Scene.Id(id.read), title.read, art.read, ambience.read?.let(AMBIENCES::getValue), text.read,
                    textVariants.read, choices.read, rest.read, library.read, present.read.map(Npc::Id),
                )
            }
        }
    }
}
