package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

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
