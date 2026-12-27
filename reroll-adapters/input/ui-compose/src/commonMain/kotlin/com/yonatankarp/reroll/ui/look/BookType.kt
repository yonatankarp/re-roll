package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The book's type, four sizes ([TypeScale]) in ink: labels and small print in the sans face, what is read and the
 * buttons' words in the book face, sections' and screens' titles in the title face, a phone's screen title a step down.
 * Each role sits in one of Material's slots, so its components use them:
 * - the scene's or page's title, one to a page: a desktop's ([Typography.headlineLarge]) and a phone's
 *   ([Typography.headlineSmall]);
 * - a folio's, a letter's or a screen's heading ([Typography.headlineMedium]);
 * - the game's name on the leather ([Typography.titleLarge]);
 * - a tile's, a card's or a row's name ([Typography.titleMedium]), in bold;
 * - a group's label, an event line, an actor's name ([Typography.titleSmall], [Typography.labelMedium]), in bold sans;
 * - a scene's prose, on a desktop ([Typography.displayLarge]) and on a phone ([Typography.displayMedium]);
 * - a choice, a letter's body, what a folio reads ([Typography.bodyLarge]);
 * - a hint, a stat line, small print ([Typography.bodyMedium], [Typography.bodySmall]);
 * - a button's words ([Typography.labelLarge]), and a mark on a token ([Typography.labelSmall]);
 * - the scene's first letter, two lines tall ([Typography.displaySmall]).
 * The title face is never set under a section's size. Sizes are at the game's own text size; the text size and the
 * system's scale them.
 */
fun bookType(faces: Faces, scheme: Scheme): Typography = Typography(
    headlineLarge = TextStyle(fontFamily = faces.title, fontSize = TypeScale.SCREEN, lineHeight = 52.sp, letterSpacing = TITLE, color = scheme.ink),
    headlineSmall = TextStyle(fontFamily = faces.title, fontSize = TypeScale.PHONE_SCREEN, lineHeight = 40.sp, letterSpacing = TITLE, color = scheme.ink),
    headlineMedium = TextStyle(fontFamily = faces.title, fontSize = TypeScale.SECTION, lineHeight = 32.sp, letterSpacing = TITLE, color = scheme.ink),
    titleLarge = TextStyle(fontFamily = faces.title, fontSize = TypeScale.SECTION, lineHeight = 32.sp, letterSpacing = TITLE, color = scheme.leatherInk),
    titleMedium = TextStyle(fontFamily = faces.body, fontWeight = FontWeight.Bold, fontSize = TypeScale.READ, lineHeight = 24.sp, color = scheme.ink),
    titleSmall = label(faces, scheme),
    displayLarge = TextStyle(fontFamily = faces.body, fontSize = TypeScale.READ, lineHeight = 28.sp, color = scheme.ink),
    displayMedium = TextStyle(fontFamily = faces.body, fontSize = TypeScale.READ, lineHeight = 26.sp, color = scheme.ink),
    bodyLarge = TextStyle(fontFamily = faces.body, fontSize = TypeScale.READ, lineHeight = 26.sp, color = scheme.ink),
    bodyMedium = small(faces, scheme),
    bodySmall = small(faces, scheme),
    labelLarge = TextStyle(fontFamily = faces.body, fontSize = TypeScale.READ, lineHeight = 24.sp),
    labelMedium = label(faces, scheme),
    labelSmall = label(faces, scheme),
    displaySmall = TextStyle(fontFamily = faces.title, fontSize = TypeScale.SCREEN, lineHeight = TypeScale.SCREEN, color = scheme.ink),
)

/** Small print: a hint, a stat line. */
private fun small(faces: Faces, scheme: Scheme) = TextStyle(fontFamily = faces.face, fontSize = TypeScale.LABEL, lineHeight = 20.sp, color = scheme.muted)

/** A label in bold sans, in sentence case. */
private fun label(faces: Faces, scheme: Scheme) =
    TextStyle(fontFamily = faces.face, fontWeight = FontWeight.Bold, fontSize = TypeScale.LABEL, lineHeight = 20.sp, letterSpacing = 0.01.em, color = scheme.ink)

/** The book's four sizes of type, and a phone's screen title a step down from the largest. */
internal object TypeScale {
    val LABEL = 14.sp
    val READ = 18.sp
    val SECTION = 28.sp
    val SCREEN = 48.sp
    val PHONE_SCREEN = 36.sp

    /** Every size the book sets type in. */
    val all = listOf(LABEL, READ, SECTION, SCREEN, PHONE_SCREEN)
}

/** The tracking of the title face's roles. */
private val TITLE = 0.01.em
