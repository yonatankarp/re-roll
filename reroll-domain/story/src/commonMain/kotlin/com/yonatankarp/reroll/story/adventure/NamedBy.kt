package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect

/** Each of the adventure's things these effects name, in order. */
internal fun namedBy(effects: Effects<*>): List<Reference> = effects.all.mapNotNull { effect ->
    when (effect) {
        // An adventure never declares its flags: one exists by being set or asked about.
        is StoryEffect.SetFlag -> null
        is StoryEffect.Goto -> Reference.Scene(effect.scene)
        is StoryEffect.AdvanceClock -> Reference.Clock(effect.clock)
        is StoryEffect.AdjustAttitude -> Reference.Npc(effect.npc)
        is StoryEffect.AdjustResource -> Reference.Resource(effect.resource)
        is StoryEffect.StartEncounter -> Reference.Encounter(effect.encounter)
        is StoryEffect.Reveal -> Reference.Secret(effect.secret)
        // What a system's effect names is the system's content, not the adventure's.
        is StoryEffect.System -> null
    }
}

/** The rule system's content these effects name, in order: what each of the system's own effects among them names. */
internal fun contentNamedBy(effects: Effects<*>): List<ContentId> = effects.all.flatMap { effect ->
    when (effect) {
        is StoryEffect.System -> effect.effect.references
        is StoryEffect.SetFlag,
        is StoryEffect.Goto,
        is StoryEffect.AdvanceClock,
        is StoryEffect.AdjustAttitude,
        is StoryEffect.AdjustResource,
        is StoryEffect.StartEncounter,
        is StoryEffect.Reveal,
        -> emptyList()
    }
}

/** The rule system's content the choice's check names, in order: nothing for a direct choice. */
internal fun contentNamedBy(choice: Choice<*, *, *>): List<ContentId> = when (choice) {
    is Choice.Direct -> emptyList()
    is Choice.Check -> choice.check.references
}

/** Each of the adventure's things the condition asks about, in order. No condition asks about nothing. */
internal fun namedBy(condition: Condition<*>?): List<Reference> = when (condition) {
    null -> emptyList()
    is Condition.AllOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.AnyOf -> condition.leaves.mapNotNull(::namedByLeaf)
    is Condition.Leaf -> listOfNotNull(namedByLeaf(condition))
}

private fun namedByLeaf(leaf: Condition.Leaf<*>): Reference? = when (leaf) {
    // An adventure never declares its flags: one exists by being set or asked about.
    is Condition.Flag -> null
    is Condition.Clock -> Reference.Clock(leaf.clock)
    is Condition.Resource -> Reference.Resource(leaf.resource)
    is Condition.Attitude -> Reference.Npc(leaf.npc)
    is Condition.Visited -> Reference.Scene(leaf.scene)
    // What a system's predicate asks about is the system's, not the adventure's.
    is Condition.System -> null
}
