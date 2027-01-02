package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.InPlay
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * Content that names its entries by [names] and gives its entries' rules [texts], how much of each feature is in play
 * ([inPlay]), each species' [sizes], how each spell is cast ([castings]), each item's [weights] and the picture of each
 * monster's token ([tokens]), each by the entry's id, and its pictures under the adventure's folder [root], none without one;
 * the picture of a hero of a class and species, by both ids, the species null where none is asked ([classPictures]); the
 * fighters in [borrowingNone] show no picture borrowed from their monster; and the face in each of those pictures ([faces]).
 */
class WordsOf(
    private val names: Map<String, String>,
    private val texts: Map<String, String> = emptyMap(),
    private val inPlay: Map<String, InPlay> = emptyMap(),
    private val sizes: Map<String, String> = emptyMap(),
    private val castings: Map<String, ContentWords.Casting> = emptyMap(),
    private val weights: Map<String, Double> = emptyMap(),
    private val tokens: Map<String, String> = emptyMap(),
    private val portraits: Map<String, String> = emptyMap(),
    private val root: String? = null,
    private val classPictures: Map<Pair<String, String?>, String> = emptyMap(),
    private val borrowingNone: Set<ActorId> = emptySet(),
    private val faces: Map<String, Likeness.Face> = emptyMap(),
) : ContentWords {
    override fun name(entry: ContentId): String? = names[entry.toString()]

    override fun text(entry: ContentId): String? = texts[entry.toString()]

    override fun inPlay(entry: ContentId): InPlay? = inPlay[entry.toString()]

    override fun size(entry: ContentId): String? = sizes[entry.toString()]

    override fun weight(entry: ContentId): Double? = weights[entry.toString()]

    override fun casting(entry: ContentId): ContentWords.Casting? = castings[entry.toString()]

    override fun sections(entry: ContentId): List<String> = emptyList()

    override fun token(monster: ContentId): Likeness? = tokens[monster.toString()]?.let(::shown)

    override fun borrowsNoPicture(fighter: ActorId): Boolean = fighter in borrowingNone

    override fun portrait(person: ContentId): Likeness? = portraits[person.toString()]?.let(::shown)

    override fun classPicture(characterClass: ContentId, species: ContentId?): Likeness? =
        classPictures[characterClass.toString() to species?.toString()]?.let(::shown)

    private fun shown(picture: String) = Likeness(PicturePath.of(picture), faces[picture])

    override fun picture(image: String): PicturePath? = root?.let { PicturePath.parse("$it/$image") }
}

/** The tokens the goblin ambush's art index draws its monsters with, as the index names them. */
val SHIPPED_TOKENS = mapOf(
    "srd52:monster/goblin-warrior" to "plugins/adventures/goblin-ambush/assets/goblin-warrior.webp",
    "goblin-ambush:monster/chief" to "plugins/adventures/goblin-ambush/assets/goblin-chief.webp",
)

/** The names the shipped SRD rules and the goblin ambush give the entries the tests read, as their files print them. */
val SHIPPED_NAMES = mapOf(
    "srd52:background/acolyte" to "Acolyte",
    "srd52:background/criminal" to "Criminal",
    "srd52:background/sage" to "Sage",
    "srd52:background/soldier" to "Soldier",
    "srd52:class/cleric" to "Cleric",
    "srd52:class/fighter" to "Fighter",
    "srd52:class/rogue" to "Rogue",
    "srd52:class/wizard" to "Wizard",
    "srd52:feat/magic-initiate-cleric" to "Magic Initiate (Cleric)",
    "srd52:feat/skilled" to "Skilled",
    "srd52:feat/two-weapon-fighting" to "Two-Weapon Fighting",
    "srd52:feature/rage" to "Rage",
    "srd52:feature/innate-sorcery" to "Innate Sorcery",
    "srd52:feature/second-wind" to "Second Wind",
    "srd52:item/blowgun" to "Blowgun",
    "srd52:item/chain-mail" to "Chain Mail",
    "srd52:item/club" to "Club",
    "srd52:item/dagger" to "Dagger",
    "srd52:item/heavy-crossbow" to "Heavy Crossbow",
    "srd52:item/leather-armor" to "Leather Armor",
    "srd52:item/longsword" to "Longsword",
    "srd52:item/mace" to "Mace",
    "srd52:item/potion-of-healing" to "Potion of Healing",
    "srd52:item/spell-scroll-magic-missile" to "Spell Scroll (Magic Missile)",
    "srd52:item/ring-of-protection" to "Ring of Protection",
    "srd52:item/scale-mail" to "Scale Mail",
    "srd52:item/shield" to "Shield",
    "srd52:item/shortbow" to "Shortbow",
    "srd52:item/shortsword" to "Shortsword",
    "srd52:item/thieves-tools" to "Thieves' Tools",
    "srd52:disease/sight-rot" to "Sight Rot",
    "goblin-ambush:monster/chief" to "Goblin Chief",
    "srd52:monster/goblin-warrior" to "Goblin Warrior",
    "srd52:species/elf" to "Elf",
    "srd52:species/halfling" to "Halfling",
    "srd52:species/human" to "Human",
    "srd52:species/orc" to "Orc",
    "srd52:spell/acid-arrow" to "Acid Arrow",
    "srd52:spell/aid" to "Aid",
    "srd52:spell/bless" to "Bless",
    "srd52:spell/guidance" to "Guidance",
    "srd52:spell/cure-wounds" to "Cure Wounds",
    "srd52:spell/entangle" to "Entangle",
    "srd52:spell/fire-bolt" to "Fire Bolt",
    "srd52:spell/guiding-bolt" to "Guiding Bolt",
    "srd52:spell/healing-word" to "Healing Word",
    "srd52:spell/lesser-restoration" to "Lesser Restoration",
    "srd52:spell/mage-armor" to "Mage Armor",
    "srd52:spell/mage-hand" to "Mage Hand",
    "srd52:spell/magic-missile" to "Magic Missile",
    "srd52:spell/ray-of-frost" to "Ray of Frost",
    "srd52:spell/sacred-flame" to "Sacred Flame",
    "srd52:spell/hellish-rebuke" to "Hellish Rebuke",
    "test:feature/second-chance" to "Second Chance",
    "srd52:feature/uncanny-dodge" to "Uncanny Dodge",
    "srd52:feature/deflect-attacks" to "Deflect Attacks",
    "srd52:feature/goliath-fire-giant-ancestry" to "Fire’s Burn",
    "srd52:feature/goliath-hill-giant-ancestry" to "Hill’s Tumble",
    "srd52:spell/shield" to "Shield",
    "srd52:spell/shield-of-faith" to "Shield of Faith",
    "srd52:spell/sleep" to "Sleep",
)

/** The shipped content's words. */
val ShippedWords = WordsOf(SHIPPED_NAMES, SHIPPED_TEXTS, tokens = SHIPPED_TOKENS)
