package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.yaml.library.notesLink

/**
 * What a scene links of the books for a DM to run it with, as its story files write it, before its rule system adds
 * its own: the library headings it names ([written]), the scene's own, then each NPC's met there, then each encounter's
 * it starts, then the notes alone of each NPC's the scene says is there; the content those encounters name ([named]),
 * in the order they start; and the checks its choices ask ([checks]), in the order written. None is resolved here.
 */
class SceneLinks<out C : Check>(written: List<String>, named: List<ContentId>, checks: List<C>) {
    val written: List<String> = written.toList()
    val named: List<ContentId> = named.toList()
    val checks: List<C> = checks.toList()
}

/**
 * Each scene's links among the [drafts] of the adventure [adventure], its checks as the scene [parts] read them. An NPC
 * is met in a scene where an attitude effect or condition of its choices, or the condition of one of its texts, names
 * it, then where an encounter it starts fights the NPC's own stat block: one of the adventure's own that no other NPC
 * has, so a stat block many share (a bandit) meets none of them.
 *
 * An NPC a scene only says is there links its sections' notes, never their read-aloud boxes: a player is read those of a
 * scene's sections, and being there doesn't mean the party has come to what the box tells.
 */
internal fun <C : Check> linksOf(
    adventure: String,
    drafts: StoryDrafts<Encounter>,
    parts: List<ScenePart<*, *, C>>,
): Map<Scene.Id, SceneLinks<C>> {
    val npcs = drafts.npcs.associateBy { it.npc.id }
    val encounters = drafts.encounters.associateBy { it.encounter.id }
    val ownStats = drafts.npcs.mapNotNull { draft -> draft.npc.statsId?.takeIf { it.plugin.value == adventure }?.let { it to draft.npc.id } }
    val statBlocks = ownStats.groupBy({ it.first }, { it.second }).filterValues { it.size == 1 }.mapValues { it.value.single() }
    return drafts.scenes.zip(parts).associate { (scene, part) ->
        val conditions = scene.textVariants.map { it.first } + scene.choices.flatMap { choice ->
            listOfNotNull(choice.condition)
        }
        val effects = scene.choices.flatMap { choice ->
            when (val act = choice.act) {
                is ChoiceDraft.Act.Effects -> act.effects
                is ChoiceDraft.Act.Check -> act.results.flatMap { it.second }
            }
        }.mapNotNull { (it as? EffectDraft.Story)?.effect }
        val started = effects.mapNotNull { (it as? StoryEffect.StartEncounter)?.encounter }.distinct().mapNotNull(encounters::get)
        val met = (
            conditions.flatMap(::attitudesIn) + effects.mapNotNull { (it as? StoryEffect.AdjustAttitude)?.npc } +
                started.flatMap { encounter -> encounter.encounter.references.mapNotNull(statBlocks::get) }
            ).distinct().mapNotNull(npcs::get)
        val checks = part.choices.mapNotNull { (it as? ChoicePart.Checked)?.check }
        val opened = scene.library + met.flatMap { it.library } + started.flatMap { it.library }
        val present = scene.present.mapNotNull(npcs::get).flatMap { it.library }.filter { it !in opened }
        scene.id to SceneLinks(
            opened + present.mapNotNull(::notesLink),
            started.flatMap { it.encounter.references },
            checks,
        )
    }
}

// The NPCs whose attitude [condition] asks about, in the order written.
private fun attitudesIn(condition: ConditionDraft): List<Npc.Id> {
    val leaves = when (condition) {
        is ConditionDraft.One -> listOf(condition.leaf)
        is ConditionDraft.AllOf -> condition.leaves
        is ConditionDraft.AnyOf -> condition.leaves
    }
    return leaves.mapNotNull { ((it as? ConditionDraft.Leaf.Story)?.leaf as? Condition.Attitude)?.npc }
}
