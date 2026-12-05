package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.SystemEffect

/** What happens, in order, wherever the story says something happens. Never nothing. */
class Effects<out E : SystemEffect>(effects: List<StoryEffect<E>>) {
    val all: List<StoryEffect<E>> = effects.toList()

    init {
        require(all.isNotEmpty()) { "Something has to happen: no effects given" }
    }
}

/** The scenes these effects send the story to. */
internal fun destinations(effects: Effects<*>): List<SceneId> =
    effects.all.filterIsInstance<StoryEffect.Goto>().map { it.scene }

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
