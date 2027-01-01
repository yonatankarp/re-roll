package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Each thing that keeps the rules from playing the content of a run of [adventure], as its author is told it: under
 * the plugin of the entry that names what is not played, or of the adventure.
 */
fun Assembled.Refused.issues(adventure: PluginId): List<Issue> = findings.map { finding ->
    when (finding) {
        is Assembled.Finding.NotPlayed -> Issue(
            (finding.from?.plugin ?: adventure).value,
            null,
            "${finding.from ?: "the adventure"} names \"${finding.reference}\", which the rules do not play yet",
        )
        is Assembled.Finding.BuildRefused ->
            Issue(finding.pregen.plugin.value, null, "${finding.pregen} cannot be built: ${wordsFor(finding.finding)}")
        is Assembled.Finding.OfTheRules -> Issue(adventure.value, null, wordsFor(finding.finding))
        is Assembled.Finding.ApartWithoutDefeat ->
            Issue(adventure.value, null, "${finding.encounter} is a fight for those set apart and needs what happens if they lose (onDefeat)")
    }
}

private fun wordsFor(finding: CharacterBuild.Finding): String = when (finding) {
    CharacterBuild.Finding.NoLevels -> "it takes no level"
    is CharacterBuild.Finding.TooManyLevels -> "it takes ${finding.count} levels, more than 20"
    is CharacterBuild.Finding.NoLevelData -> "${finding.characterClass} has no level ${finding.level.value}"
    is CharacterBuild.Finding.IncreaseOutsideBackground -> "its background does not raise ${finding.ability}"
    is CharacterBuild.Finding.IncreaseOutOfRange -> "its background raises ${finding.ability} by ${finding.amount}"
    is CharacterBuild.Finding.IncreaseBeyondBackground ->
        "its background's increase adds ${finding.total}, more than +2 and +1 or +1 to three"
    is CharacterBuild.Finding.HitDieFace -> "its level ${finding.index + 1} rolled ${finding.face} on its Hit Die, which it can't"
}

private fun wordsFor(finding: Rulebook.Finding): String = when (finding) {
    Rulebook.Finding.NoPregen -> "there is no pregen to choose and nothing to make a hero from"
    is Rulebook.Finding.PregenTwice -> "two pregens are ${finding.pregen}"
}
