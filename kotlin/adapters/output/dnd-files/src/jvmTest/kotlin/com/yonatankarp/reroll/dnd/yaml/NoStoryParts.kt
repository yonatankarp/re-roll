package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** A rule system's parts of an adventure for a story that has none: every part asked for is refused. */
object NoStoryParts : StoryFiles<SystemEffect, SystemPredicate, Check, Encounter> {
    override fun effect(name: String, args: Yaml): Decoded<SystemEffect>? = null

    override fun predicate(name: String, args: Yaml): Decoded<SystemPredicate>? = null

    override fun check(check: Yaml): Decoded<Check> = refused

    override fun encounter(encounter: Yaml.Mapping): Decoded<Encounter> = refused

    private val refused = Decoded.Refused(listOf(Flaw("", Problem.InvalidInput)))
}
