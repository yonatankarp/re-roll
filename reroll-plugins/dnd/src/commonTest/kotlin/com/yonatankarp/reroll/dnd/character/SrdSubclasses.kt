package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.DISCIPLE_OF_LIFE
import com.yonatankarp.reroll.dnd.feature.DRACONIC_SPELLS
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.LIFE_DOMAIN_SPELLS
import com.yonatankarp.reroll.dnd.feature.POTENT_CANTRIP
import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.REMARKABLE_ATHLETE
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

// Subclasses of plugins/rules/srd52/subclasses/*.yaml, as far as the rules read them: the features each grants, with
// only the passives the rules play.

fun subclassId(text: String) = Subclass.Id(requireNotNull(ContentId.parse(text)))

/** Improved Critical: attack rolls land as Critical Hits on a 19 or 20. */
val IMPROVED_CRITICAL =
    Feature(featureId("improved-critical"), "Improved Critical", listOf(Passive.CriticalRange(face(19))), null, emptyList())

/** The Fighter's Champion: Improved Critical, then Remarkable Athlete, at level 3. */
val CHAMPION = Subclass(subclassId("srd52:subclass/champion"), "Champion", mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL, REMARKABLE_ATHLETE)))

/** A feature made up for a test: Critical Hits on an 18 or more. */
val KEEN = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/keen"))), "Keen", listOf(Passive.CriticalRange(face(18))), null, emptyList(),
)

/** A feature made up for a test: Critical Hits on a 17 or more. */
val KEENER =
    Feature(
        Feature.Id(requireNotNull(ContentId.parse("test:feature/keener"))), "Keener", listOf(Passive.CriticalRange(face(17))), null, emptyList(),
    )

/** A subclass made up for a test: Improved Critical then Keen at level 3, and Keener at level 5. */
val A_KEEN_SUBCLASS = Subclass(subclassId("test:subclass/keen"), "Keen", mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL, KEEN), Level.of(5) to listOf(KEENER)))

/** A subclass made up for a test: Keen then Improved Critical at level 3. */
val A_KEEN_FIRST_SUBCLASS = Subclass(subclassId("test:subclass/keen-first"), "Keen First", mapOf(Level.of(3) to listOf(KEEN, IMPROVED_CRITICAL)))

/** Second-Story Work: a Climb Speed, and a Long Jump by Dexterity. */
val SECOND_STORY_WORK = Feature(
    featureId("second-story-work"), "Second-Story Work", listOf(Passive.ClimbSpeed, Passive.JumpsByDexterity), null, emptyList(),
)

/** The Rogue's Thief: Second-Story Work at level 3. Fast Hands changes nothing the rules play yet. */
val THIEF = Subclass(subclassId("srd52:subclass/thief"), "Thief", mapOf(Level.of(3) to listOf(SECOND_STORY_WORK)))

/** The Wizard's Evoker: Potent Cantrip at level 3. Evocation Savant changes nothing the rules play. */
val EVOKER = Subclass(subclassId("srd52:subclass/evoker"), "Evoker", mapOf(Level.of(3) to listOf(POTENT_CANTRIP)))

/** The Cleric's Life Domain: Disciple of Life, Life Domain Spells, then Preserve Life, at level 3. */
val LIFE_DOMAIN = Subclass(
    subclassId("srd52:subclass/life-domain"), "Life Domain", mapOf(Level.of(3) to listOf(DISCIPLE_OF_LIFE, LIFE_DOMAIN_SPELLS, PRESERVE_LIFE)),
)

/** The Sorcerer's Draconic Sorcery: Draconic Spells at level 3. Draconic Resilience changes nothing these tests read. */
val DRACONIC_SORCERY = Subclass(subclassId("srd52:subclass/draconic-sorcery"), "Draconic Sorcery", mapOf(Level.of(3) to listOf(DRACONIC_SPELLS)))
