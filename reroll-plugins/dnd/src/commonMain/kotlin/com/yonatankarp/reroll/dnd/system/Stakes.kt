package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType

/** What failing a save would cost the creature making it, which a monster weighs before it spends Legendary Resistance. */
internal sealed interface Stakes {
    /** A failure leaves something on it a success would not: a condition, an effect, a lost Concentration, a move. */
    data object Lasting : Stakes

    /** A failure changes nothing a success would not, as a condition it is immune to. */
    data object Harmless : Stakes

    /** A failure only deals damage: [failure] of each type, where a success deals [success]. */
    class Damage(failure: Map<DamageType, Int>, success: Map<DamageType, Int>) : Stakes {
        val failure: Map<DamageType, Int> = failure.toMap()
        val success: Map<DamageType, Int> = success.toMap()
    }
}
