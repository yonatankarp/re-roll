package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.yaml.plugin.Problem

/** How the story files' NPCs and secrets are read: neither holds anything of the rule system's but a content id. */
internal object Cast {
    /** An NPC. Its name, pronouns and motive are for the screen. */
    val npc: Reads<Npc> = Read.map {
        val id = required("id", Read.slug)
        required("name", Read.text(least = 1))
        required("pronouns", Read.text(least = 1))
        required("motive", Read.text(least = 1))
        val attitude = defaulted("attitude", 0, Read.whole())
        val knows = defaulted("knows", emptyList(), Read.list(item = Read.slug))
        val statsId = optional("statsId", Read.parsed(Problem.NotContentId, ContentId::parse))
        done { Npc(Npc.Id(id.read), attitude.read, knows.read.map(Secret::Id), statsId.read) }
    }

    private val clue: Reads<Clue> = Read.map {
        val scene = required("scene", Read.slug)
        val text = required("text", Read.text(least = 1))
        done { Clue(Scene.Id(scene.read), text.read) }
    }

    /** A secret and its clues. Its truth and the words that would give it away are for the screen. */
    val secret: Reads<Secret> = Read.map {
        val id = required("id", Read.slug)
        required("truth", Read.text(least = 1))
        defaulted("spoilerTerms", emptyList(), Read.list(item = Read.text(least = 1)))
        val clues = required("clues", Read.list(least = 2, item = clue))
        done { Secret(Secret.Id(id.read), clues.read) }
    }
}
