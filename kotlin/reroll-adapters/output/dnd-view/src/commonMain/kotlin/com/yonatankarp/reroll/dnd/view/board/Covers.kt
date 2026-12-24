package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.grid.ground.Cover

/** The shield a fighter's [Cover] shows on its token, as the old board's shield said it; none without a bonus to AC. */
internal val Cover.shield: Combat.Cover?
    get() = when (this) {
        Cover.Half -> Combat.Cover("+$acBonus", "Half cover: +$acBonus to AC and Dexterity saves")
        Cover.ThreeQuarters -> Combat.Cover("+$acBonus", "Three-quarters cover: +$acBonus to AC and Dexterity saves")
        Cover.None, Cover.Total -> null
    }

/** An [armorClass] with this cover counted in, as "Armor Class 17, with half cover"; plain where it adds nothing. */
internal fun Cover.armour(armorClass: Int): String = when (this) {
    Cover.Half -> "Armor Class ${armorClass + acBonus}, with half cover"
    Cover.ThreeQuarters -> "Armor Class ${armorClass + acBonus}, with three-quarters cover"
    Cover.None, Cover.Total -> "Armor Class $armorClass"
}
