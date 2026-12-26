package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.JsonElement

/**
 * A black-box case as the corpus lists it: the [adventure] of the [pack] it plays, its [name], the [milestone] it must
 * pass by and its [purpose]; the [seed] its run starts from, with the options its [settings] choose, none given when
 * null; and how it is [answered].
 */
class ListedCase(
    val pack: String,
    val adventure: PluginId,
    val name: String,
    val milestone: String,
    val purpose: String,
    val seed: String,
    settings: Map<String, String>?,
    val answered: Answered,
) {
    val settings: Map<String, String>? = settings?.toMap()

    /** Where the case is kept among the cases: its pack's folder, its adventure's in it, and its name as a JSON file. */
    val path: String get() = "${pack}/${adventure.value}/$name.json"

    /** How a case's run is answered after its start. */
    sealed interface Answered {
        /** By the [commands] written in the corpus, each as written. */
        class Written(commands: List<JsonElement>) : Answered {
            val commands: List<JsonElement> = commands.toList()
        }

        /** By the bot's run from the case's seed, [smart] when it takes the rule system's tactics. */
        data class ByTheBot(val smart: Boolean) : Answered
    }
}
