package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.BookSlider
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.SwitchRow
import kotlin.math.roundToInt

/**
 * What the player hears, in the Menu's Sound & text: the volume of everything on a slider, from 0 to 100, its share
 * printed, the arrows moving it five at a time, then the ambience, the music, the effects and the narration, each a row
 * that is a switch, on hairlines. A change is sent up at once ([onSound]) and heard at once. A note says where
 * narration is heard.
 */
@Composable
fun SoundPanel(sound: SoundSettings, onSound: (SoundSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
        val percent = (sound.volume * PERCENT).roundToInt()
        BookSlider(
            "Volume",
            percent.toFloat(),
            0f..PERCENT,
            keyStep = VOLUME_STEP,
            printed = "$percent%",
            said = "$percent percent",
            onChange = { onSound(sound.copy(volume = it.roundToInt() / PERCENT)) },
            low = { End(Glyph.Quiet) },
            high = { End(Glyph.Loud) },
        )
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        SwitchRow("Ambience", sound.ambience, Glyph.Ambience, { onSound(sound.copy(ambience = it)) })
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        SwitchRow("Music", sound.music, Glyph.Music, { onSound(sound.copy(music = it)) })
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        SwitchRow("Effects", sound.effects, Glyph.Effects, { onSound(sound.copy(effects = it)) })
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        SwitchRow("Narration", sound.narration, Glyph.Narration, { onSound(sound.copy(narration = it)) })
        HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
        Text(
            "Narration reads each scene aloud where its adventure has a recording of it, and is quiet where it has none.",
            color = Palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** What stands at an end of the volume's slider: a speaker, not read out. */
@Composable
private fun End(glyph: Glyph) {
    Icon(glyph.vector, null, Modifier.size(Sizes.icon), tint = Palette.accent)
}

/** The volume's whole, as the slider counts it. */
private const val PERCENT = 100f

/** How far an arrow key moves the volume. */
private const val VOLUME_STEP = 5f
