package com.yonatankarp.reroll.importer.dnd.srd

/**
 * A table whose cells the text set out of the SRD's order past what the readers can put back, as the SRD prints it:
 * its [caption], a line [before] its rows where the SRD has one over some columns, its [rows], the header first, and
 * the paragraph [after] it that the text ran into its last row.
 * It stands for the table read from the text only where it holds the same letters and digits, each as often, as that
 * table and the labels the text says again ([saidAgain]) do, so it moves the text's words and never adds one.
 */
internal class TableMend(
    val caption: String?,
    val rows: List<List<String>>,
    val before: String? = null,
    val saidAgain: List<String> = emptyList(),
    val after: String? = null,
) {
    /** The letters and digits of the table the text holds, in order. */
    val letters: String = lettersOf(listOfNotNull(caption, before, after) + rows.flatten() + saidAgain)
}

/** The mend for the table read as [rows] under [caption], or null where none holds its letters. */
internal fun mendOf(caption: String?, rows: List<List<String>>): TableMend? {
    val letters = lettersOf(listOfNotNull(caption) + rows.flatten())
    return TABLE_MENDS.firstOrNull { it.letters == letters }
}

private fun lettersOf(cells: List<String>): String = cells.joinToString("").filter { it.isLetterOrDigit() }.toList().sorted().joinToString("")

/** The mends, one for each table the text scrambled so. */
internal val TABLE_MENDS: List<TableMend> = listOf(
    TableMend(
        "Cover",
        listOf(
            listOf("Degree", "Benefit to Target", "Offered By …"),
            listOf("Half", "+2 bonus to AC and Dexterity saving throws", "Another creature or an object that covers at least half of the target"),
            listOf("Three-Quarters", "+5 bonus to AC and Dexterity saving throws", "An object that covers at least three-quarters of the target"),
            listOf("Total", "Can’t be targeted directly", "An object that covers the whole target"),
        ),
    ),
    TableMend(
        "Influence Checks",
        listOf(
            listOf("Ability Check", "Interaction"),
            listOf("Charisma (Deception)", "Deceiving a monster that understands you"),
            listOf("Charisma (Intimidation)", "Intimidating a monster"),
            listOf("Charisma (Performance)", "Amusing a monster"),
            listOf("Charisma (Persuasion)", "Persuading a monster that understands you"),
            listOf("Wisdom (Animal Handling)", "Gently coaxing a Beast or Monstrosity"),
        ),
    ),
    TableMend(
        "Travel Pace",
        listOf(
            listOf("Pace", "Minute", "Hour", "Day"),
            listOf("Fast", "400 feet", "4 miles", "30 miles"),
            listOf("Normal", "300 feet", "3 miles", "24 miles"),
            listOf("Slow", "200 feet", "2 miles", "18 miles"),
        ),
        before = "Distance Traveled Per …",
    ),
    TableMend(
        null,
        listOf(
            listOf("Potion", "HP Regained", "Rarity"),
            listOf("Potion of Healing", "2d4 + 2", "Common"),
            listOf("Potion of Healing (greater)", "4d4 + 4", "Uncommon"),
            listOf("Potion of Healing (superior)", "8d4 + 8", "Rare"),
            listOf("Potion of Healing (supreme)", "10d4 + 20", "Very Rare"),
        ),
    ),
    TableMend(
        "Experience Points by Challenge Rating",
        listOf(listOf("CR", "XP")) + listOf(
            "0" to "0 or 10", "1/8" to "25", "1/4" to "50", "1/2" to "100", "1" to "200", "2" to "450", "3" to "700",
            "4" to "1,100", "5" to "1,800", "6" to "2,300", "7" to "2,900", "8" to "3,900", "9" to "5,000", "10" to "5,900",
            "11" to "7,200", "12" to "8,400", "13" to "10,000", "14" to "11,500", "15" to "13,000", "16" to "15,000",
            "17" to "18,000", "18" to "20,000", "19" to "22,000", "20" to "25,000", "21" to "33,000", "22" to "41,000",
            "23" to "50,000", "24" to "62,000", "25" to "75,000", "26" to "90,000", "27" to "105,000", "28" to "120,000",
            "29" to "135,000", "30" to "155,000",
        ).map { (cr, xp) -> listOf(cr, xp) },
        saidAgain = listOf("CR", "XP", "CR", "XP", "CR", "XP"),
    ),
    TableMend(
        null,
        listOf(
            listOf("1d100", "Horn Type", "Spirits", "Requirement"),
            listOf("01–40", "Silver", "2", "None"),
            listOf("41–75", "Brass", "3", "Proficiency with all Simple weapons"),
            listOf("76–90", "Bronze", "4", "Training with all Medium armor"),
            listOf("91–00", "Iron", "5", "Proficiency with all Martial weapons"),
        ),
    ),
    TableMend(
        null,
        listOf(
            listOf("1d20", "Golem", "Time", "Cost"),
            listOf("1–5", "Clay Golem", "30 days", "65,000 GP"),
            listOf("6–17", "Flesh Golem", "60 days", "50,000 GP"),
            listOf("18", "Iron Golem", "120 days", "100,000 GP"),
            listOf("19–20", "Stone Golem", "90 days", "80,000 GP"),
        ),
    ),
    TableMend(
        "Food Needs per Day",
        listOf(
            listOf("Size", "Food"),
            listOf("Tiny", "1/4 pound"),
            listOf("Small", "1 pound"),
            listOf("Medium", "1 pound"),
            listOf("Large", "4 pounds"),
            listOf("Huge", "16 pounds"),
            listOf("Gargantuan", "64 pounds"),
        ),
    ),
    TableMend(
        "Tack, Harness, and Drawn Vehicles",
        listOf(
            listOf("Item", "Weight", "Cost"),
            listOf("Carriage", "600 lb.", "100 GP"),
            listOf("Cart", "200 lb.", "15 GP"),
            listOf("Chariot", "100 lb.", "250 GP"),
            listOf("Feed per day", "10 lb.", "5 CP"),
            listOf("Saddle", "", ""),
            listOf("Exotic", "40 lb.", "60 GP"),
            listOf("Military", "30 lb.", "20 GP"),
            listOf("Riding", "25 lb.", "10 GP"),
            listOf("Sled", "300 lb.", "20 GP"),
            listOf("Stabling per day", "—", "5 SP"),
            listOf("Wagon", "400 lb.", "35 GP"),
        ),
    ),
    TableMend(
        "Teleportation Outcome",
        listOf(
            listOf("Familiarity", "Mishap", "Similar Area", "Off Target", "On Target"),
            listOf("Permanent circle", "—", "—", "—", "01–00"),
            listOf("Linked object", "—", "—", "—", "01–00"),
            listOf("Very familiar", "01–05", "06–13", "14–24", "25–00"),
            listOf("Seen casually", "01–33", "34–43", "44–53", "54–00"),
            listOf("Viewed once or described", "01–43", "44–53", "54–73", "74–00"),
            listOf("False destination", "01–50", "51–00", "—", "—"),
        ),
        after = "Familiarity. Here are the meanings of the terms in the table’s Familiarity column:",
    ),
    TableMend(
        null,
        listOf(
            listOf("1d20", "Bead", "Spell"),
            listOf("1–6", "Bead of Blessing", "Bless"),
            listOf("7–12", "Bead of Curing", "Cure Wounds (level 2 version)"),
            listOf("13–16", "Bead of Favor", "Greater Restoration"),
            listOf("17–18", "Bead of Smiting", "Shining Smite"),
            listOf("19", "Bead of Summons", "Guardian of Faith"),
            listOf("20", "Bead of Wind Walking", "Wind Walk"),
        ),
    ),
    TableMend(
        "Sample Mental Stress Effects",
        listOf(
            listOf("Example", "Save DC", "Psychic Damage"),
            listOf("A character ingests a hallucinogenic substance that distorts the character’s perception of reality.", "10", "1d6"),
            listOf("A character touches a fiendish idol that tears at the character’s mind, threatening to shatter it.", "15", "3d6"),
            listOf("A magical trap flings a character into the Far Realm until the end of that character’s next turn.", "20", "9d6"),
        ),
    ),
    TableMend(
        "Mysterious Deck",
        listOf(
            listOf("1d100 (13-Card Deck)", "1d100 (22-Card Deck)", "Card"),
            listOf("—", "01–05", "Balance"),
            listOf("—", "06–10", "Comet"),
            listOf("—", "11–14", "Donjon"),
            listOf("01–08", "15–18", "Euryale"),
            listOf("—", "19–23", "Fates"),
            listOf("09–16", "24–27", "Flames"),
            listOf("—", "28–31", "Fool"),
            listOf("—", "32–36", "Gem"),
            listOf("17–24", "37–41", "Jester"),
            listOf("25–32", "42–46", "Key"),
            listOf("33–40", "47–51", "Knight"),
            listOf("41–48", "52–56", "Moon"),
            listOf("—", "57–60", "Puzzle"),
            listOf("49–56", "61–64", "Rogue"),
            listOf("57–64", "65–68", "Ruin"),
            listOf("—", "69–73", "Sage"),
            listOf("65–72", "74–77", "Skull"),
            listOf("73–80", "78–82", "Star"),
            listOf("81–88", "83–87", "Sun"),
            listOf("—", "88–91", "Talons"),
            listOf("89–96", "92–96", "Throne"),
            listOf("97–00", "97–00", "Void"),
        ),
        saidAgain = listOf("1d100 (13-Card Deck)", "1d100 (22-Card Deck)", "Card"),
    ),
    TableMend(
        "Holy Symbols",
        listOf(
            listOf("Symbol", "Weight", "Cost"),
            listOf("Amulet (worn or held)", "1 lb.", "5 GP"),
            listOf("Emblem (borne on fabric or a Shield)", "—", "5 GP"),
            listOf("Reliquary (held)", "2 lb.", "5 GP"),
        ),
    ),
    // The abbreviations, which the SRD sets in alphabetical order down two columns, under no header.
    TableMend(
        null,
        listOf(
            listOf("AC", "Armor Class"),
            listOf("C", "Concentration"),
            listOf("CE", "Chaotic Evil"),
            listOf("CG", "Chaotic Good"),
            listOf("Cha.", "Charisma"),
            listOf("CN", "Chaotic Neutral"),
            listOf("Con.", "Constitution"),
            listOf("CP", "Copper Piece(s)"),
            listOf("CR", "Challenge Rating"),
            listOf("DC", "Difficulty Class"),
            listOf("Dex.", "Dexterity"),
            listOf("EP", "Electrum Piece(s)"),
            listOf("GM", "Game Master"),
            listOf("GP", "Gold Piece(s)"),
            listOf("HP", "Hit Point(s)"),
            listOf("Int.", "Intelligence"),
            listOf("LE", "Lawful Evil"),
            listOf("LG", "Lawful Good"),
            listOf("LN", "Lawful Neutral"),
            listOf("M", "Material component"),
            listOf("N", "Neutral"),
            listOf("NE", "Neutral Evil"),
            listOf("NG", "Neutral Good"),
            listOf("NPC", "Nonplayer character"),
            listOf("PB", "Proficiency Bonus"),
            listOf("PP", "Platinum Piece(s)"),
            listOf("R", "Ritual"),
            listOf("S", "Somatic component"),
            listOf("SP", "Silver Piece(s)"),
            listOf("Str.", "Strength"),
            listOf("V", "Verbal component"),
            listOf("Wis.", "Wisdom"),
            listOf("XP", "Experience Point(s)"),
        ),
    ),
)
