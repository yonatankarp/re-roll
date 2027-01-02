package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent

// What a character's features give it as its turn starts in a fight.

// shortcut: a fight's first turn starts without a turn passing to it, so the character that takes it gets neither on it,
// and a Stable one whose turn is passed over gets no Heroic Inspiration on it; weaker than printed. Upgrade when a
// fight's first turn, and one passed over, start as every other does.

/**
 * What [this] character's features give it as its turn starts: the Hit Points it regains while Bloodied with at least 1,
 * up to its maximum and where nothing keeps it from regaining them, as Heroic Rally; then Heroic Inspiration where it has
 * none, as Heroic Warrior. In a form, only the features it keeps give them ([passives]). Nothing for a monster. It rolls
 * no dice.
 */
internal fun Actor.turnStartFeatures(rulebook: Rulebook): List<DndEvent> {
    val rallies = hp > 0 && isBloodied(rulebook) && !cannotHeal
    val healed = passives.filterIsInstance<Passive.BloodiedHealing>().filter { rallies }
        .maxOfOrNull { minOf(it.hp.evaluate(numbers(rulebook)), maxHp(rulebook) - hp) } ?: 0
    return listOfNotNull(
        DndEvent.Healed(id, healed).takeIf { healed > 0 },
        DndEvent.InspirationGranted(id).takeIf { Passive.TurnInspiration in passives && !heroicInspiration },
    )
}
