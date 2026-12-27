package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/** What a monster's spells need of the run's content and of the rules. */
interface SpellRules {
    /** The spell [name] names, as the run's content holds it with its defaults: the first printing that plays, else the first; null where none. */
    fun spell(name: String): Value.Mapping?

    /** Whether a [resolution] does anything in a fight. */
    fun doesSomething(resolution: Value.Mapping): Boolean

    /** An [activation] as a higher slot makes it, by [step] for each of [times] levels above the spell's. */
    fun scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double): Value.Mapping
}
