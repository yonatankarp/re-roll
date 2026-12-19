package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The book's type roles, in Material's slots so its components use them, each in its colour of [scheme]:
 * - the scene's or page's title, one to a page, in the title face: a desktop's ([Typography.headlineLarge]) and a
 *   phone's, a size smaller ([Typography.headlineSmall]);
 * - a folio's, a letter's or a screen's heading ([Typography.headlineMedium]);
 * - the game's name on the leather ([Typography.titleLarge]);
 * - a tile's, a card's or a row's name, and a section's heading ([Typography.titleMedium]);
 * - an event line, a running head, an actor's name, in small capitals ([Typography.titleSmall]);
 * - a scene's prose, on a desktop ([Typography.displayLarge]) and on a phone ([Typography.displayMedium]);
 * - a choice, a letter's body, what a folio reads ([Typography.bodyLarge]);
 * - a hint, a stat line, small print ([Typography.bodyMedium]);
 * - a button's label ([Typography.labelLarge]) and a group's label ([Typography.labelMedium]), in bold capitals;
 * - the scene's first letter, two lines tall ([Typography.displaySmall]).
 * The title face is never set under 20. Sizes are at the game's own text size; the text size and the system's scale them.
 */
fun bookType(faces: Faces, scheme: Scheme): Typography = Typography(
    headlineLarge = TextStyle(fontFamily = faces.title, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = TITLE, color = scheme.accent),
    headlineSmall = TextStyle(fontFamily = faces.title, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = TITLE, color = scheme.accent),
    headlineMedium = TextStyle(fontFamily = faces.title, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = TITLE, color = scheme.accent),
    titleLarge = TextStyle(fontFamily = faces.title, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = TITLE, color = scheme.leatherInk),
    titleMedium = TextStyle(fontFamily = faces.title, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.02.em, color = scheme.accent),
    titleSmall = TextStyle(fontFamily = faces.heading, fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.02.em, color = scheme.ink),
    displayLarge = TextStyle(fontFamily = faces.body, fontSize = 19.sp, lineHeight = 30.sp, color = scheme.ink),
    displayMedium = TextStyle(fontFamily = faces.body, fontSize = 17.sp, lineHeight = 26.sp, color = scheme.ink),
    bodyLarge = TextStyle(fontFamily = faces.body, fontSize = 17.sp, lineHeight = 24.sp, color = scheme.ink),
    bodyMedium = TextStyle(fontFamily = faces.face, fontSize = 15.sp, lineHeight = 20.sp, color = scheme.muted),
    labelLarge = TextStyle(fontFamily = faces.caps, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = LABEL),
    labelMedium = TextStyle(fontFamily = faces.caps, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = LABEL, color = scheme.label),
    displaySmall = TextStyle(fontFamily = faces.title, fontSize = 50.sp, lineHeight = 50.sp, color = scheme.accent),
)

/** The tracking of the title face's roles. */
private val TITLE = 0.01.em

/** The tracking of bold capitals. */
private val LABEL = 0.06.em
