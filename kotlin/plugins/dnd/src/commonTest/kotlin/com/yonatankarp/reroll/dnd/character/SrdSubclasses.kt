package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.DISCIPLE_OF_LIFE
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.LIFE_DOMAIN_SPELLS
import com.yonatankarp.reroll.dnd.feature.POTENT_CANTRIP
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.REMARKABLE_ATHLETE
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

// Subclasses of plugins/rules/srd52/subclasses/*.yaml, as far as the rules read them: the features each grants, with
// only the passives the rules play.

/** Improved Critical: attack rolls land as Critical Hits on a 19 or 20. */
val IMPROVED_CRITICAL =
    Feature(featureId("improved-critical"), "Improved Critical", listOf(Passive.CriticalRange(face(19))), null, emptyList())

/** The Fighter's Champion: Improved Critical, then Remarkable Athlete, at level 3. */
val CHAMPION = Subclass(mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL, REMARKABLE_ATHLETE)))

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
val A_KEEN_SUBCLASS = Subclass(mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL, KEEN), Level.of(5) to listOf(KEENER)))

/** A subclass made up for a test: Keen then Improved Critical at level 3. */
val A_KEEN_FIRST_SUBCLASS = Subclass(mapOf(Level.of(3) to listOf(KEEN, IMPROVED_CRITICAL)))

/** Second-Story Work: a Climb Speed, and a Long Jump by Dexterity. */
val SECOND_STORY_WORK = Feature(
    featureId("second-story-work"), "Second-Story Work", listOf(Passive.ClimbSpeed, Passive.JumpsByDexterity), null, emptyList(),
)

/** The Rogue's Thief: Second-Story Work at level 3. Fast Hands changes nothing the rules play yet. */
val THIEF = Subclass(mapOf(Level.of(3) to listOf(SECOND_STORY_WORK)))

/** The Wizard's Evoker: Potent Cantrip at level 3. Evocation Savant changes nothing the rules play. */
val EVOKER = Subclass(mapOf(Level.of(3) to listOf(POTENT_CANTRIP)))

/** The Cleric's Life Domain: Disciple of Life, then Life Domain Spells, at level 3. Preserve Life plays nothing yet. */
val LIFE_DOMAIN = Subclass(mapOf(Level.of(3) to listOf(DISCIPLE_OF_LIFE, LIFE_DOMAIN_SPELLS)))
