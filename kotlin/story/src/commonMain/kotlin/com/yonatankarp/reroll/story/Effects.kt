package com.yonatankarp.reroll.story

/** What happens, in order, wherever the story says something happens. Never nothing. */
class Effects(effects: List<StoryEffect>) {
    val all: List<StoryEffect> = effects.toList()

    init {
        require(all.isNotEmpty()) { "Something has to happen: no effects given" }
    }
}

/** The scenes these effects send the story to. */
internal fun destinations(effects: Effects): List<SceneId> =
    effects.all.filterIsInstance<StoryEffect.Goto>().map { it.scene }

/** Each of the adventure's things these effects name, in order. */
internal fun namedBy(effects: Effects): List<Reference> = effects.all.map { effect ->
    when (effect) {
        is StoryEffect.Goto -> Reference.Scene(effect.scene)
        is StoryEffect.AdvanceClock -> Reference.Clock(effect.clock)
        is StoryEffect.AdjustAttitude -> Reference.Npc(effect.npc)
        is StoryEffect.AdjustResource -> Reference.Resource(effect.resource)
        is StoryEffect.StartEncounter -> Reference.Encounter(effect.encounter)
        is StoryEffect.Reveal -> Reference.Secret(effect.secret)
    }
}
