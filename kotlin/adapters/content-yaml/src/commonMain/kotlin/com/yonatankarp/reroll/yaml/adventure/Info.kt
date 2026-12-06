package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.party.Companion
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.number
import com.yonatankarp.reroll.yaml.plugin.sequence

// What a party is when the adventure does not say: the player and three of the game's six companions.
private const val PARTY_SIZE = 4
private const val COMPANIONS = 6
private const val LARGEST_PARTY = 8

/**
 * What `adventure.yaml` says of the adventure as a whole: where it starts, what it counts from the start, and who
 * sets out on it. Its [title] and [blurb] are kept for the screen; its levels and setting are checked and not kept.
 */
internal class Info(
    val title: String,
    val blurb: String?,
    val startScene: Scene.Id,
    val resources: Map<ResourceId, Int>,
    val party: Party,
) {
    companion object Reading {
        private val companion: Reads<Companion> = Read.map {
            val name = required("name", Read.text(least = 1))
            val pronouns = required("pronouns", Read.text(least = 1))
            done { Companion(name.read, pronouns.read) }
        }

        // A party names enough companions for every place but the player's, counting the game's own where it names
        // none. Asked only of a party whose size and companions are a number and a list.
        private val party: Reads<Party> = Read.map {
            val size = optional("size", Read.whole(least = 1, most = LARGEST_PARTY))
            val companions = optional("companions", Read.list(least = 1, item = companion))
            val rule = {
                val places = written("size")?.number() ?: PARTY_SIZE.toDouble()
                val named = written("companions")?.sequence()?.size ?: COMPANIONS
                Problem.FewerCompanions.takeIf { named < places - 1 }
            }
            done(rule) { partyOf(size.read, companions.read) }
        }

        val info: Reads<Info> = Read.map {
            val title = required("title", Read.text(least = 1))
            optional("levels", Read.text(least = 1))
            val blurb = optional("blurb", Read.text(least = 1))
            val startScene = required("startScene", Read.slug)
            optional("setting", Read.slug)
            val resources = optional("resources", Read.record({ Slug.parse(it) != null }, Read.whole(least = 0)))
            val party = optional("party", party)
            done {
                Info(
                    title.read,
                    blurb.read,
                    Scene.Id(startScene.read),
                    resources.read.orEmpty().associate { (id, amount) ->
                        ResourceId(requireNotNull(Slug.parse(id))) to amount
                    },
                    party.read ?: Party(),
                )
            }
        }

        private fun partyOf(size: Int?, companions: List<Companion>?): Party = when {
            size != null && companions != null -> Party(size, companions)
            size != null -> Party(size = size)
            companions != null -> Party(candidates = companions)
            else -> Party()
        }
    }
}
