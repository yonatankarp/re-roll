package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.staticCompositionLocalOf

/** Whether a choice's odds are written in words beside it, as the player's Odds in words switch has it: on unless turned off. */
val LocalOddsInWords = staticCompositionLocalOf { true }
