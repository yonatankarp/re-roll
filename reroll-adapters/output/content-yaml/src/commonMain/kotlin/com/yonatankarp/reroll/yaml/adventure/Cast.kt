package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.story.scene.Clue
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.yaml.plugin.Problem

/** An NPC as its file writes it, and the library headings it names for the DM ([library]), as written. */
internal class NpcDraft(val npc: Npc, val library: List<String>)

/** How the story files' NPCs and secrets are read: neither holds anything of the rule system's but a content id. */
internal object Cast {
    /** An NPC. Its name, pronouns and motive are kept as written. */
    val npc: Reads<NpcDraft> = Read.map {
        val id = required("id", Read.slug)
        val name = required("name", Read.text(least = 1))
        val pronouns = required("pronouns", Read.text(least = 1))
        val motive = required("motive", Read.text(least = 1))
        val attitude = defaulted("attitude", 0, Read.whole())
        val knows = defaulted("knows", emptyList(), Read.list(item = Read.slug))
        val statsId = optional("statsId", Read.parsed(Problem.NotContentId, ContentId::parse))
        val library = defaulted("library", emptyList(), Read.library)
        done {
            val known = knows.read.map(Secret::Id)
            NpcDraft(Npc(Npc.Id(id.read), attitude.read, known, statsId.read, name.read, pronouns.read, motive.read), library.read)
        }
    }

    private val clue: Reads<Clue> = Read.map {
        val scene = required("scene", Read.slug)
        val text = required("text", Read.text(least = 1))
        done { Clue(Scene.Id(scene.read), text.read) }
    }

    /** A secret and its clues, with its truth and the words that would give it away, as written. */
    val secret: Reads<Secret> = Read.map {
        val id = required("id", Read.slug)
        val truth = required("truth", Read.text(least = 1))
        val spoilerTerms = defaulted("spoilerTerms", emptyList(), Read.list(item = Read.text(least = 1)))
        val clues = required("clues", Read.list(least = 2, item = clue))
        done { Secret(Secret.Id(id.read), clues.read, truth.read, spoilerTerms.read) }
    }
}
