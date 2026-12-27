package com.yonatankarp.reroll.importer.dnd.srd

import com.yonatankarp.reroll.importer.library.LibraryKind

/**
 * A chapter of the SRD 5.2.1 as its text is kept, one file of `sources/srd52/text`: its [file], its [title], the
 * [kind] of its sections, and the [entry] its entries' second line matches (a spell's level and school, a monster's
 * size and type), which says the line before it names an entry; null where it has no run of entries.
 */
enum class SrdChapter(val file: String, val title: String, val kind: LibraryKind, val entry: Regex?) {
    PlayingTheGame("01-playing-the-game.txt", "Playing the Game", LibraryKind.Rules, null),
    CharacterCreation("02-character-creation.txt", "Character Creation", LibraryKind.Rules, null),
    Classes("03-classes.txt", "Classes", LibraryKind.Rules, null),
    CharacterOrigins("04-character-origins.txt", "Character Origins", LibraryKind.Rules, null),
    Feats("05-feats.txt", "Feats", LibraryKind.Rules, Regex("""^(Origin|General|Fighting Style|Epic Boon) Feat\b""")),
    Equipment("06-equipment.txt", "Equipment", LibraryKind.Item, null),
    Spells("07-spells.txt", "Spells", LibraryKind.Spell, Regex("""(?U)^(Level \d \w+ \(|\w+ Cantrip \()""")),
    RulesGlossary("08-rules-glossary.txt", "Rules Glossary", LibraryKind.Rules, null),
    GameplayToolbox("09-gameplay-toolbox.txt", "Gameplay Toolbox", LibraryKind.Rules, null),
    MagicItems(
        "10-magic-items.txt",
        "Magic Items",
        LibraryKind.Item,
        Regex(
            """(?U)^(Armor|Weapon|Wondrous Item|Potion|Ring|Rod|Scroll|Staff|Wand)\b[^,(]*(?:\([^)]*\))?, """ +
                "(Common|Uncommon|Rare|Very Rare|Legendary|Artifact|Rarity Varies|Rarity varies|rarity varies)",
        ),
    ),
    Monsters("11-monsters-and-animals.txt", "Monsters", LibraryKind.Monster, CREATURE),
}

/** A creature's size, type and alignment, the line under its name in a stat block. */
internal val CREATURE = Regex("""(?U)^(Tiny|Small|Medium|Large|Huge|Gargantuan)\b[^,]*\b[A-Z][a-z]+( \([^)]*\))?, """)
