package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The book's drawn icons, of one family: lines of one [weight] with round caps and joins on a grid of [width] by
 * [height], and a filled shape only where the ornament is one. Each is tinted where it is drawn.
 */
enum class Glyph(
    private val width: Float,
    private val height: Float,
    private val weight: Float,
    private val lines: List<String>,
    private val shapes: List<String>,
) {
    /** A check: something done, such as the game saved. */
    Check(24f, 24f, 1.75f, listOf("M5 12.5l4.5 4.5L19 7.5"), emptyList()),

    /** A padlock: a store's token kept. */
    Lock(24f, 24f, 1.75f, listOf("M7.5 10.5V7.75a4.5 4.5 0 0 1 9 0v2.75M5.5 10.5h13v10h-13zM12 14.25v2.5"), emptyList()),

    /** A ringed i: something to know, such as a store that couldn't be read. */
    Info(24f, 24f, 1.75f, listOf("M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z", "M12 11v5.5M12 7.5v.25"), emptyList()),

    /** A printer: a sheet put on paper. */
    Print(
        24f, 24f, 1.75f,
        listOf(
            "M7 9V3.5h10V9M7 17H5a2 2 0 0 1-2-2v-4a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2h-2",
            "M8 13.5h8a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1z",
        ),
        listOf("M16.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"),
    ),

    /** A written page with its corner folded: the rule system's own sheet, filled in. */
    Document(24f, 24f, 1.75f, listOf("M6.5 3h8l4 4v12a2 2 0 0 1-2 2h-10a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM14.5 3v4h4M8 11.5h8M8 15h8M8 18.5h5"), emptyList()),

    /** A bin: what deletes a save. */
    Trash(24f, 24f, 1.75f, listOf("M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13M10.25 10.5v6.5M13.75 10.5v6.5"), emptyList()),

    /** A heart cracked through: a fighter down and dying. */
    Dying(24f, 24f, 1.75f, listOf("M12 19.5s-7.5-4.6-7.5-10.2A4.1 4.1 0 0 1 12 7a4.1 4.1 0 0 1 7.5 2.3c0 5.6-7.5 10.2-7.5 10.2zM12 7l-1.5 3.75 3 2.25L12 19.5"), emptyList()),

    /** A chevron pointing back: the way back. */
    Back(24f, 24f, 1.75f, listOf("M14.5 5.5 8 12l6.5 6.5"), emptyList()),

    /** The minus key, struck into the eleventh seal. */
    Minus(24f, 24f, 1.75f, listOf("M5 12h14"), emptyList()),

    /** The equals key, struck into the twelfth seal. */
    Equals(24f, 24f, 1.75f, listOf("M5 9h14M5 15h14"), emptyList()),

    /** A plus: what raises a number. */
    Plus(24f, 24f, 1.75f, listOf("M12 5v14M5 12h14"), emptyList()),

    /** A star: the pick suggested. */
    Star(24f, 24f, 1.75f, listOf("M12 3.1 L14.41 9.28 L21.04 9.66 L15.9 13.87 L17.58 20.29 L12 16.7 L6.42 20.29 L8.1 13.87 L2.96 9.66 L9.59 9.28Z"), emptyList()),

    /** A chevron pointing on: a row that goes to what it names. */
    Onward(24f, 24f, 1.75f, listOf("M9.5 5.5 16 12l-6.5 6.5"), emptyList()),

    /** A chevron pointing down: what unfolds. */
    Unfold(24f, 24f, 1.75f, listOf("M5.5 9.5 12 16l6.5-6.5"), emptyList()),

    /** The arrow keys, on the keycaps that tell how to move between tiles or rows. */
    ArrowLeft(24f, 24f, 1.75f, listOf("M19 12H5M10.5 6.5 5 12l5.5 5.5"), emptyList()),
    ArrowRight(24f, 24f, 1.75f, listOf("M5 12h14M13.5 6.5 19 12l-5.5 5.5"), emptyList()),
    ArrowUp(24f, 24f, 1.75f, listOf("M12 19V5M6.5 10.5 12 5l5.5 5.5"), emptyList()),
    ArrowDown(24f, 24f, 1.75f, listOf("M12 5v14M6.5 13.5 12 19l5.5-5.5"), emptyList()),

    /** The Return key, on the keycap that tells what it does. */
    Return(24f, 24f, 1.75f, listOf("M19.5 5v6.5a2 2 0 0 1-2 2H5M9.5 9 5 13.5 9.5 18"), emptyList()),

    /** A campfire over crossed logs: the bar's Rest. */
    Rest(24f, 24f, 1.75f, listOf("M12 3.5c.8 2.4 4 3.9 4 7.4a4 4 0 0 1-8 0c0-1.6.8-2.6 1.7-3.4.1 1.4.8 2.3 1.8 2.5-.3-2.2-.6-4.3.5-6.5zM4.5 20.5l15-3.5M4.5 17l15 3.5"), emptyList()),

    /** Two heads and shoulders: the party's sheets. */
    Party(
        24f, 24f, 1.75f,
        listOf(
            "M6.03 8.25a2.47 2.47 0 1 0 4.94 0a2.47 2.47 0 1 0 -4.94 0z",
            "M4.23 16.09c0-2.75 1.9-4.37 4.27-4.37s4.27 1.61 4.27 4.37",
            "M14.25 5.85a2.6 2.6 0 1 1 0 4.8M16.25 12.8c2 .45 3.75 2 3.75 4.7",
        ),
        emptyList(),
    ),

    /** A head and shoulders, cut off by the disc it fills: someone whose looks no picture shows. */
    Silhouette(24f, 24f, 1.75f, emptyList(), listOf("M7.5 9.5a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0 -9 0z", "M3.5 24v-1c0-4.6 3.8-7.5 8.5-7.5s8.5 2.9 8.5 7.5v1z")),

    /** A bound book with a ribbon: the journal. */
    Journal(24f, 24f, 1.75f, listOf("M6 3.5h11.5a1.5 1.5 0 0 1 1.5 1.5v15.5H7.5A2.5 2.5 0 0 1 5 18V4.5a1 1 0 0 1 1-1zM5 18a2.5 2.5 0 0 1 2.5-2.5H19M10 3.5v6.25l1.75-1.5 1.75 1.5V3.5"), emptyList()),

    /** A bookmark: the run saved. */
    Save(24f, 24f, 1.75f, listOf("M7 3.5h10v17l-5-4.25-5 4.25z"), emptyList()),

    /** Three lines: the menu of the game's other things. */
    Menu(24f, 24f, 1.75f, listOf("M4.5 7h15M4.5 12h15M4.5 17h15"), emptyList()),

    /** An arrow turning back: the last choice taken back. */
    Undo(24f, 24f, 1.75f, listOf("M8.5 13.5 4 9l4.5-4.5M4 9h10a5.5 5.5 0 0 1 0 11h-3.5"), emptyList()),

    /** An open book: the story's page, the phone's first tab. */
    Story(24f, 24f, 1.75f, listOf("M12 6.5C10 5 6.75 4.5 3.5 5v13.5c3.25-.5 6.5 0 8.5 1.5 2-1.5 5.25-2 8.5-1.5V5c-3.25-.5-6.5 0-8.5 1.5zM12 6.5V20M6 9h3.5M6 12h3.5M14.5 9H18M14.5 12H18"), emptyList()),

    /** A folded map: the phone's tab that shows a fight's board alone. */
    Map(24f, 24f, 1.75f, listOf("M3.5 6.25 9 4l6 2.25 5.5-2.25v13.75L15 20l-6-2.25-5.5 2.25zM9 4v13.75M15 6.25V20"), emptyList()),

    /** A cross: what puts a folio away, and a roll that failed. */
    Close(24f, 24f, 1.75f, listOf("M6.5 6.5l11 11M17.5 6.5l-11 11"), emptyList()),

    /** A magnifying glass: what searches. */
    Search(24f, 24f, 1.75f, listOf("M4.5 10.5a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z", "M15 15l4.5 4.5"), emptyList()),

    /** A page with its corner turned and lines on it: a ruling written elsewhere. */
    Page(24f, 24f, 1.75f, listOf("M6.5 3.5h7.5l4 4v13h-11.5zM14 3.5v4h4M9.5 12h5M9.5 15h5M9.5 18h3"), emptyList()),

    /** A speaker, quiet: the low end of the volume. */
    Quiet(24f, 24f, 1.75f, listOf("M4 9.25h3.5L12 5v14l-4.5-4.25H4zM15.5 9a4.25 4.25 0 0 1 0 6"), emptyList()),

    /** A speaker, loud: the high end of the volume. */
    Loud(24f, 24f, 1.75f, listOf("M4 9.25h3.5L12 5v14l-4.5-4.25H4zM15.5 9a4.25 4.25 0 0 1 0 6M18 6.5a8 8 0 0 1 0 11"), emptyList()),

    /** Wind: the place's ambience. */
    Ambience(24f, 24f, 1.75f, listOf("M3.5 9h10.25a2.75 2.75 0 1 0-2.75-2.75M3.5 15h13.5a2.75 2.75 0 1 1-2.75 2.75M3.5 12h7"), emptyList()),

    /** Two notes: the music. */
    Music(
        24f, 24f, 1.75f,
        listOf("M9 17.5V5.5l10-2v12", "M4.5 17.5a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z", "M14.5 15.5a2.25 2.25 0 1 0 4.5 0a2.25 2.25 0 1 0 -4.5 0z"),
        emptyList(),
    ),

    /** A bell: the moments' effects. */
    Effects(24f, 24f, 1.75f, listOf("M12 3.5a5.5 5.5 0 0 0-5.5 5.5v4.5L4.5 17h15l-2-3.5V9A5.5 5.5 0 0 0 12 3.5zM10 20a2 2 0 0 0 4 0"), emptyList()),

    /** A head speaking: the narration. */
    Narration(
        24f, 24f, 1.75f,
        listOf("M13 20.5h-5v-3H6a1.5 1.5 0 0 1-1.5-1.5v-2.5L3 12.5l1.5-2.75V9A6 6 0 0 1 10.5 3c3.3 0 5.5 2.5 5.5 5.5 0 2-.8 3.4-2 4.5v7.5M17.5 8.5a4 4 0 0 1 0 5M20 6a8 8 0 0 1 0 10"),
        emptyList(),
    ),

    /** Three dots: what more there is to do. */
    More(
        24f, 24f, 1.75f, emptyList(),
        listOf("M4 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z", "M10.5 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z", "M17 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z"),
    ),

    /** A target: an attack that struck. */
    Hit(24f, 24f, 1.75f, listOf("M3.5 12a8.5 8.5 0 1 0 17.0 0a8.5 8.5 0 1 0 -17.0 0z", "M7.75 12a4.25 4.25 0 1 0 8.5 0a4.25 4.25 0 1 0 -8.5 0z"), listOf("M10.6 12a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z")),

    /** A ball flying wide: an attack that missed. */
    Miss(24f, 24f, 1.75f, listOf("M7.5 12a6.5 6.5 0 1 0 13.0 0a6.5 6.5 0 1 0 -13.0 0z", "M3 6.5l3 3M3 17.5l3-3M2.5 12h4.5"), emptyList()),

    /** Stars: a spell cast. */
    Spell(
        24f, 24f, 1.75f,
        listOf("M12 3l1.6 5.4L19 10l-5.4 1.6L12 17l-1.6-5.4L5 10l5.4-1.6zM18.5 15.5l.6 1.9 1.9.6-1.9.6-.6 1.9-.6-1.9-1.9-.6 1.9-.6zM5.5 15.5l.5 1.5 1.5.5-1.5.5-.5 1.5-.5-1.5-1.5-.5 1.5-.5z"),
        emptyList(),
    ),

    /** A twenty-sided die. */
    D20(
        24f, 24f, 1.75f,
        listOf(
            "M12 2.25 L20.44 7.13 L20.44 16.88 L12 21.75 L3.56 16.88 L3.56 7.12Z",
            "M12 6.6 L17.2 15.3 L6.8 15.3Z",
            "M12 2.25L12 6.6M20.44 7.13L12 6.6M20.44 7.13L17.2 15.3M20.44 16.88L17.2 15.3M12 21.75L17.2 15.3M12 21.75L6.8 15.3M3.56 16.88L6.8 15.3M3.56 7.12L6.8 15.3M3.56 7.12L12 6.6",
        ),
        emptyList(),
    ),

    /** An hourglass: a short rest. */
    ShortRest(
        24f, 24f, 1.75f,
        listOf("M6.5 3.5h11M6.5 20.5h11M7.5 3.5c0 4.5 4.5 5.5 4.5 8.5s-4.5 4-4.5 8.5M16.5 3.5c0 4.5-4.5 5.5-4.5 8.5s4.5 4 4.5 8.5", "M9 6.5h6c-.75 1.25-1.75 2-3 2.75C10.75 8.5 9.75 7.75 9 6.5z"),
        emptyList(),
    ),

    /** A crescent moon and a star: a long rest. */
    LongRest(24f, 24f, 1.75f, listOf("M18.5 15A7.5 7.5 0 0 1 9 5.5a7.5 7.5 0 1 0 9.5 9.5zM16.75 4l.6 1.65 1.65.6-1.65.6-.6 1.65-.6-1.65-1.65-.6 1.65-.6z"), emptyList()),

    /** A sword: a weapon carried. */
    Weapon(24f, 24f, 1.75f, listOf("M12 2.75v12.5M10.25 4.5 12 2.75l1.75 1.75v10.75M7.5 15.25h9M12 15.25v4M10.5 20.75h3"), emptyList()),

    /** A breastplate: armour carried. */
    Armor(
        24f, 24f, 1.75f,
        listOf("M8.5 3.5 3.5 6l1 4.5H6.5v7c0 1.75 1.25 3 3 3h5c1.75 0 3-1.25 3-3v-7h2l1-4.5-5-2.5c-.75 1.5-2 2.5-3.5 2.5s-2.75-1-3.5-2.5zM12 6v14.5M6.5 13.5c3.5 1 7.5 1 11 0"),
        emptyList(),
    ),

    /** A flask: a potion carried. */
    Potion(24f, 24f, 1.75f, listOf("M10 3.5h4M10.5 3.5v4.75a6.5 6.5 0 1 0 3 0V3.5M6.25 14.5h11.5"), emptyList()),

    /** A pack: other gear carried. */
    Gear(24f, 24f, 1.75f, listOf("M8 7V5.5a4 4 0 0 1 8 0V7M5.5 7h13a1 1 0 0 1 1 1v11a1.5 1.5 0 0 1-1.5 1.5H6A1.5 1.5 0 0 1 4.5 19V8a1 1 0 0 1 1-1zM4.5 12h15M10 12v2.5h4V12"), emptyList()),

    /** Two figures standing side by side: a picture on a tile. */
    Figures(
        24f, 24f, 1.75f,
        listOf(
            "M5.5 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z",
            "M4.25 20.5V13a3.75 3.75 0 0 1 7.5 0v7.5",
            "M13.5 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0z",
            "M12.25 20.5V13a3.75 3.75 0 0 1 7.5 0v7.5",
        ),
        emptyList(),
    ),

    /** A quill: a picture on a tile. */
    Quill(24f, 24f, 1.75f, listOf("M20 3.5C13 4 8.5 8.5 7 15.5l1.5 1.5c7-1.5 11.5-6 12-13zM7 15.5l-2.5 5M10.5 11.75h4M13.5 8.25h3.5"), emptyList()),

    /** An anvil: a picture on a tile. */
    Anvil(
        24f, 24f, 1.75f,
        listOf(
            "M3.5 7.5h12.5c0 3-2.5 4.5-5 4.75V15H7v-2.75C5 12 3.5 10.5 3.5 7.5zM16 7.5h3.5c0 1.5-1.5 2.5-3.5 2.75M5.5 20.5l1.5-5.5h4l1.5 5.5zM3.5 20.5h11",
        ),
        emptyList(),
    ),

    /** A sword over a shield: a picture on a tile. */
    SwordAndShield(
        24f, 24f, 1.75f,
        listOf(
            "M20.5 3.5 13 9.25M20.5 3.5 14.75 11M11.25 7.5l5.25 5.25",
            "M9 21c-3-1.25-5-3.5-5-6.75V10.5L9 8.75l5 1.75v3.75c0 3.25-2 5.5-5 6.75z",
        ),
        emptyList(),
    ),

    /** An arrow in a target: a picture on a tile. */
    Bullseye(
        24f, 24f, 1.75f,
        listOf(
            "M8 9.5a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0z",
            "M11.75 9.5a2.75 2.75 0 1 0 5.5 0a2.75 2.75 0 1 0 -5.5 0z",
            "M14.5 9.5 4 20M4 20v-3M4 20h3M6 18l-2-.5M6 18l.5 2",
        ),
        emptyList(),
    ),

    /** A wand among sparks: a picture on a tile. */
    Wand(
        24f, 24f, 1.75f,
        listOf(
            "M4 20 14.5 9.5M16.5 2.75l.9 2.35 2.35.9-2.35.9-.9 2.35-.9-2.35-2.35-.9 2.35-.9zM20 11.5l.5 1.25 1.25.5-1.25.5-.5 1.25-.5-1.25-1.25-.5 1.25-.5zM9.5 3.5l.5 1.25 1.25.5L10 5.75l-.5 1.25L9 5.75l-1.25-.5L9 4.75z",
        ),
        emptyList(),
    ),

    /** A mask over the eyes: a picture on a tile. */
    Mask(
        24f, 24f, 1.75f,
        listOf(
            "M2.75 9.5c3-1.5 6-1.5 9.25.5 3.25-2 6.25-2 9.25-.5-.25 4-2.75 6-5.5 6-1.75 0-2.75-1-3.75-2.25-1 1.25-2 2.25-3.75 2.25-2.75 0-5.25-2-5.5-6z",
            "M6.5 11.5c.75-.5 1.75-.5 2.5 0M15 11.5c.75-.5 1.75-.5 2.5 0",
        ),
        emptyList(),
    ),

    /** A heart over an open hand: a picture on a tile. */
    HeartInHand(
        24f, 24f, 1.75f,
        listOf(
            "M12 11.5s-4-2.4-4-5.3A2.2 2.2 0 0 1 12 5a2.2 2.2 0 0 1 4 1.2c0 2.9-4 5.3-4 5.3zM2.75 15.5h3.5l3 2h4.5a1.5 1.5 0 0 0 0-3H10.5M13.75 16l4.75-2.25a1.6 1.6 0 0 1 1.75 2.6l-5.25 3.65H8L5.5 18.25H2.75",
        ),
        emptyList(),
    ),

    /** A double-headed axe: a picture on a tile. */
    Axe(
        24f, 24f, 1.75f,
        listOf("M12 2.5v19M12 6.5Q8.5 6 4.5 3.5Q2.5 9 4.5 14.5Q8.5 12 12 11.5M12 6.5Q15.5 6 19.5 3.5Q21.5 9 19.5 14.5Q15.5 12 12 11.5"),
        emptyList(),
    ),

    /** A lute: a picture on a tile. */
    Lute(
        24f, 24f, 1.75f,
        listOf(
            "M4.5 15.5c0-4 3.5-7 6.5-7.5l4.5 4.5c-.5 3-3.5 7-7.5 7-2.25 0-3.5-1.75-3.5-4zM13.25 10.75 19 5M18 3.5l3 1.5-1.5 1.5M6.5 16.5l1.5 1.5",
            "M8.5 14a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z",
        ),
        emptyList(),
    ),

    /** A sun: a picture on a tile. */
    Sun(
        24f, 24f, 1.75f,
        listOf(
            "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z",
            "M12 3v2.5M12 18.5V21M3 12h2.5M18.5 12H21M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M5.6 18.4l1.8-1.8M16.6 7.4l1.8-1.8",
        ),
        emptyList(),
    ),

    /** A sprout: a picture on a tile. */
    Sprout(
        24f, 24f, 1.75f,
        listOf(
            "M12 21V10M12 13.5c-3.5 0-6-2.5-6.5-6.5 4 .25 6.25 2.5 6.5 6.5zM12 10.5c0-3.5 2-6 5.5-7 .5 3.75-1.75 6.5-5.5 7zM12 17c2.75-.25 5-2 6-4.75-2.75-.25-5.25 1.5-6 4.75z",
        ),
        emptyList(),
    ),

    /** Two swords crossed: a picture on a tile. */
    CrossedSwords(
        24f, 24f, 1.75f,
        listOf(
            "M4.25 4.25 14.5 14.5M4.25 4.25l.25 2.5M4.25 4.25l2.5.25M12.25 17.25l5-5M14.5 14.5l4 4M18.5 18.5l1.75 1.75",
            "M 19.75 4.25 9.5 14.5 M 19.75 4.25 l -0.25 2.5 M 19.75 4.25 l -2.5 0.25 M 11.75 17.25 l -5 -5 M 9.5 14.5 l -4 4 M 5.5 18.5 l -1.75 1.75",
        ),
        emptyList(),
    ),

    /** A lotus: a picture on a tile. */
    Lotus(
        24f, 24f, 1.75f,
        listOf(
            "M12 19.5c-2.5-1.5-3.5-4.5-3.5-7.5S10 6 12 4.5c2 1.5 3.5 4.5 3.5 7.5s-1 6-3.5 7.5zM12 19.5c-3.5 0-6.5-1.5-8.5-5 2.25-1 4.25-1 5.75-.5M12 19.5c3.5 0 6.5-1.5 8.5-5-2.25-1-4.25-1-5.75-.5M4 20.5h16",
        ),
        emptyList(),
    ),

    /** A closed helm: a picture on a tile. */
    Helm(
        24f, 24f, 1.75f,
        listOf("M6 8c0-2.5 2.5-4 6-4s6 1.5 6 4v9l-6 3.5L6 17zM6.75 11h3.75M13.5 11h3.75M12 4v16.5M14.75 14v2M9.25 14v2"),
        emptyList(),
    ),

    /** A drawn bow: a picture on a tile. */
    Bow(
        24f, 24f, 1.75f,
        listOf("M8.5 3c6 3 6 15 0 18M8.5 3 6 12l2.5 9M3 12h17.5M20.5 12l-3-2.5M20.5 12l-3 2.5M3 12l-1-1.5M3 12l-1 1.5"),
        emptyList(),
    ),

    /** A dagger: a picture on a tile. */
    Dagger(24f, 24f, 1.75f, listOf("M20 4l-1 4.5-7.5 7.5-3-3L16 5.5zM7 11.5l5.5 5.5M9.75 14.25 6 18M6 18l-2 2.5M4.5 16.5l3 3"), emptyList()),

    /** A spiral in a ring: a picture on a tile. */
    Spiral(
        24f, 24f, 1.75f,
        listOf(
            "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0z",
            "M12 12c0-1.4 1.6-1.9 2.6-1 1.5 1.4.4 4-2.1 4-3 0-4.4-3.5-2.6-6 2.3-3.2 7.6-2.2 8.6 1.5",
        ),
        emptyList(),
    ),

    /** An eye with a slit pupil: a picture on a tile. */
    Eye(
        24f, 24f, 1.75f,
        listOf(
            "M2.75 12S6 6 12 6s9.25 6 9.25 6-3.25 6-9.25 6-9.25-6-9.25-6z",
            "M12 8.25c1 1.25 1.5 2.5 1.5 3.75S13 14.5 12 15.75c-1-1.25-1.5-2.5-1.5-3.75s.5-2.5 1.5-3.75z",
        ),
        emptyList(),
    ),

    /** A pointed hat: a picture on a tile. */
    PointedHat(
        24f, 24f, 1.75f,
        listOf(
            "M3 19.5c3 1.25 15 1.25 18 0-1.5-1.25-3-1.75-4.75-2L13 3.5c-1.25 2.75-3.75 7.5-6.25 14-1.75.25-2.5.75-3.75 2zM6.75 17.5c3.5.75 7 .75 10.5 0",
            "M13.5 10.25l.4 1 1 .4-1 .4-.4 1-.4-1-1-.4 1-.4z",
        ),
        emptyList(),
    ),

    /** A wing: a picture on a tile. */
    Wing(
        24f, 24f, 1.75f,
        listOf(
            "M4 20c0-8 4.5-14 15.5-16.5C18 7 16.5 8.5 14 9.5c2 0 3.75-.5 5-1.25-1.25 3-3.5 4.5-6.5 5 1.5.25 3 0 4.25-.75-1.5 2.75-4.5 4.25-7.75 4.25M4 20l4.5-6.5",
        ),
        emptyList(),
    ),

    /** A dragon's head: a picture on a tile. */
    DragonHead(
        24f, 24f, 1.75f,
        listOf("M4 20 6.5 10C7.5 6.75 10 5 13 5.5l7.5 3.5-3 1.5 2.5 2-6 1c-2 .5-3.5 2-4 6.5M8.5 7.25 4.5 3.5l5 2"),
        listOf("M11.9 8.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"),
    ),

    /** A braided beard: a picture on a tile. */
    Beard(
        24f, 24f, 1.75f,
        listOf(
            "M4.5 8.5c2.5-2 5-2 7.5 0 2.5-2 5-2 7.5 0M6 9.25c0 4 1.5 6.5 4 8L12 21l2-3.75c2.5-1.5 4-4 4-8M12 8.5v5.5M10 17h4M10.5 19h3",
        ),
        emptyList(),
    ),

    /** A leaf: a picture on a tile. */
    Leaf(
        24f, 24f, 1.75f,
        listOf(
            "M9 21.5c-2.5 0-4-1.5-4-3.75 0-1.25.75-2 .75-3.5S5 11.5 5 10C5 6.5 9 4 20 2c-2.5 3.5-4 7-4.75 10.5-.75 3.5-2.5 5.25-3.5 6.25-1 1-1 2.75-2.75 2.75zM8.25 15c0-3.5 2.5-6 7.75-9M8.25 15c1 .5 2 .25 2.5-.75",
        ),
        emptyList(),
    ),

    /** A mushroom: a picture on a tile. */
    Mushroom(
        24f, 24f, 1.75f,
        listOf(
            "M3.5 11.5C3.5 6.75 7.25 3.5 12 3.5s8.5 3.25 8.5 8zM3.5 11.5h17M9.5 11.5l-.75 8a1 1 0 0 0 1 1h4.5a1 1 0 0 0 1-1l-.75-8",
            "M7.75 7.5a1.25 1.25 0 1 0 2.5 0a1.25 1.25 0 1 0 -2.5 0z",
            "M14.1 7.25a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0z",
        ),
        emptyList(),
    ),

    /** A standing stone: a picture on a tile. */
    StandingStone(24f, 24f, 1.75f, listOf("M7 20.5V8.5L9.5 4h5L17 8.5v12M4 20.5h16M9.5 9l5-1M9.5 12.5l5-1M9.5 16l5-1"), emptyList()),

    /** A clover: a picture on a tile. */
    Clover(
        24f, 24f, 1.75f,
        listOf(
            "M12 12C9.5 12 7 10.5 7 8a2.75 2.75 0 0 1 5-1.5A2.75 2.75 0 0 1 17 8c0 2.5-2.5 4-5 4zM12 12c0 2.5-1.5 5-4 5a2.75 2.75 0 0 1-1.5-5A2.75 2.75 0 0 1 8 7M12 12c0 2.5 1.5 5 4 5a2.75 2.75 0 0 0 1.5-5A2.75 2.75 0 0 0 16 7M12 12v3.5c0 2.5 1 4 2.5 5",
        ),
        emptyList(),
    ),

    /** A laurel wreath: a picture on a tile. */
    Laurel(
        24f, 24f, 1.75f,
        listOf(
            "M12 20.5c-4.75-1.25-7.5-5-7.5-9.5 0-2.25.5-4.25 1.75-6M12 20.5c4.75-1.25 7.5-5 7.5-9.5 0-2.25-.5-4.25-1.75-6M10.5 21.5 12 20.5l1.5 1",
            "M5.75 16.5c-1.75.25-3-.5-3.5-2 1.75-.5 3 .25 3.5 2z",
            "M 18.25 16.5 c 1.75 0.25 3 -0.5 3.5 -2 -1.75 -0.5 -3 0.25 -3.5 2 z",
            "M4.75 12c-1.5-.5-2.25-1.75-2.25-3.25C4 9.25 4.75 10.5 4.75 12z",
            "M 19.25 12 c 1.5 -0.5 2.25 -1.75 2.25 -3.25 C 20 9.25 19.25 10.5 19.25 12 z",
            "M5.5 7.75c-.75-1.25-.75-2.75 0-4 1.25 1 1.5 2.5.5 4z",
            "M 18.5 7.75 c 0.75 -1.25 0.75 -2.75 0 -4 -1.25 1 -1.5 2.5 -0.5 4 z",
        ),
        emptyList(),
    ),

    /** A face with tusks: a picture on a tile. */
    Tusks(
        24f, 24f, 1.75f,
        listOf(
            "M5 9.5C5 5.75 8 3.5 12 3.5s7 2.25 7 6v3.75c0 4.5-3 7.25-7 7.25s-7-2.75-7-7.25zM8 10.5l2.5.75M16 10.5l-2.5.75M8.5 16c2.25 1 4.75 1 7 0M9.5 16.5 9 13.5M14.5 16.5l.5-3",
        ),
        emptyList(),
    ),

    /** A pair of horns: a picture on a tile. */
    Horns(
        24f, 24f, 1.75f,
        listOf(
            "M10 14c-4.5-.5-6.5-4.5-5.5-10 .75 3.25 3 5 6 5.5M14 14c4.5-.5 6.5-4.5 5.5-10-.75 3.25-3 5-6 5.5M10 14c0 3.5 1 5.5 2 6.5 1-1 2-3 2-6.5",
        ),
        emptyList(),
    ),

    /** The fleuron at the middle of a divider: a heart on a stem between two scrolls. */
    Fleuron(
        48f, 24f, 1.25f,
        lines = listOf(
            "M24 11.5V6.5",
            "M17.5 13.5c-3 1.6-6.4 1.2-7.6-1.1-.9-1.7.4-3.5 2.1-3.1 1.3.3 1.6 1.9.6 2.5",
            "M30.5 13.5c3 1.6 6.4 1.2 7.6-1.1.9-1.7-.4-3.5-2.1-3.1-1.3.3-1.6 1.9-.6 2.5",
        ),
        shapes = listOf(
            "M24 23c-3.2-2.6-6.4-5.4-6.4-9.2 0-2.6 1.9-4.2 3.9-4.2 1.3 0 2.1.8 2.5 1.7.4-.9 1.2-1.7 2.5-1.7 2 0 3.9 1.6 3.9 4.2 0 3.8-3.2 6.6-6.4 9.2z",
            "M22.6 5a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z",
            "M3.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
            "M42.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
        ),
    ),
    ;

    /** The icon, drawn in black for its tint to colour. */
    val vector: ImageVector by lazy {
        val builder = ImageVector.Builder(name, width.dp, height.dp, width, height)
        lines.forEach {
            builder.addPath(
                addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = weight,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
        shapes.forEach { builder.addPath(addPathNodes(it), fill = SolidColor(Color.Black)) }
        builder.build()
    }
}
