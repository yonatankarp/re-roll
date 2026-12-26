package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.yaml.DndEntry
import com.yonatankarp.reroll.dnd.yaml.MonsterEntry
import com.yonatankarp.reroll.yaml.adventure.SceneLinks
import com.yonatankarp.reroll.yaml.content.Content

// The folder of the rules plugins' skills, which a run leaves unread, and the kind their ids name.
private const val SKILLS = "skills"
private const val SKILL = "skill"

/**
 * What a scene of a run of D&D links of the books for the DM, read from the run's [content], each entry's headings
 * where [words] give them: what its story files link, then the stat block of each monster the encounters it starts
 * fight, then what each check its choices ask rolls: a skill's entry in each rules plugin of the run that has one, in
 * the order they load, or the dungeon feature it is made against.
 */
internal class DndLinks(private val content: Content.Read<DndEntry, *, *, *, *>, private val words: ContentWords) {
    fun of(links: SceneLinks<DndCheck>): List<String> =
        links.written + links.named.filter { content.library.entry(it) is MonsterEntry }.flatMap(words::sections) +
            links.checks.flatMap(::checked)

    private fun checked(check: DndCheck): List<String> = when (check) {
        is DndCheck.OfSkill -> content.headingsIn(SKILLS).filterKeys { it.kind == SKILL && it.name == check.skill.word }.values.flatten()
        // shortcut: no book has an entry for an ability, only its table, so an ability check links none; link one when a book's importer makes them.
        is DndCheck.OfAbility -> emptyList()
        is DndCheck.AgainstFeature -> words.sections(check.feature)
    }
}

// The skill as the books' ids name it: its name in lower case, a dash between its words.
private val Skill.word: String get() = name.replace(Regex("(?<=[a-z])(?=[A-Z])"), "-").lowercase()
