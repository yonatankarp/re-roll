package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.MartialArtsBar
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor

/** The feet of Speed [this] character's features add in what it wears now, as Fast Movement's out of Heavy armour. */
internal fun Actor.unburdenedSpeed(rulebook: Rulebook): Int =
    build?.passives.orEmpty().filterIsInstance<Passive.UnburdenedSpeed>()
        .filterNot { loses(it.lostIn, rulebook) }
        .sumOf { it.bonus.evaluate(numbers(rulebook)) }

private fun Actor.loses(lostIn: Passive.UnburdenedSpeed.LostIn, rulebook: Rulebook): Boolean = when (lostIn) {
    Passive.UnburdenedSpeed.LostIn.HeavyArmour -> wearsHeavyArmour(rulebook)
    Passive.UnburdenedSpeed.LostIn.ArmourOrShield -> when (martialArtsBar(rulebook)) {
        MartialArtsBar.Armour, MartialArtsBar.Shield -> true
        MartialArtsBar.NonMonkWeapon, null -> false
    }
}
