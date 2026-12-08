package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The book's type, in Material's slots so its components use it: the game's name on the bar ([Typography.titleLarge]),
 * a page's heading ([Typography.headlineMedium]), a section's heading over a gold rule ([Typography.titleMedium]), what
 * is read ([Typography.bodyLarge]), a hint or credit ([Typography.bodyMedium]), buttons ([Typography.labelLarge]) and
 * small labels in capitals ([Typography.labelMedium]), and the scene's first letter, two lines tall in the title face
 * ([Typography.displaySmall]), each in its colour of [scheme]. Sizes are at the game's smallest text size; the text
 * size and the system's own scale them.
 */
fun bookType(faces: Faces, scheme: Scheme): Typography = Typography(
    titleLarge = TextStyle(fontFamily = faces.title, fontSize = 32.sp, lineHeight = 32.sp, letterSpacing = 0.02.em, color = scheme.leatherInk),
    headlineMedium = TextStyle(fontFamily = faces.heading, fontSize = 29.sp, lineHeight = 32.sp, color = scheme.accent),
    titleMedium = TextStyle(fontFamily = faces.heading, fontSize = 20.sp, lineHeight = 24.sp, color = scheme.accent),
    bodyLarge = TextStyle(fontFamily = faces.body, fontSize = 17.sp, lineHeight = 25.sp, color = scheme.ink),
    bodyMedium = TextStyle(fontFamily = faces.body, fontSize = 15.sp, lineHeight = 22.sp, color = scheme.muted),
    labelLarge = TextStyle(fontFamily = faces.face, fontSize = 15.sp, lineHeight = 20.sp),
    displaySmall = TextStyle(fontFamily = faces.title, fontSize = 50.sp, lineHeight = 50.sp, color = scheme.accent),
    labelMedium = TextStyle(fontFamily = faces.caps, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.04.em, color = scheme.muted),
)
