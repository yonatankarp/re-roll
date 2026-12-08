package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.roundToInt

/**
 * What the player hears, in the Sound drawer: the volume of everything, from 0 to 100 in steps of one, then the
 * ambience, the music, the effects and the narration, each on or off by a box pressed with its label. A change is
 * sent up at once ([onSound]) and heard at once. A note says where narration is heard. Each control with the keyboard's
 * focus wears the ring a plain button wears.
 */
@Composable
fun SoundPanel(sound: SoundSettings, onSound: (SoundSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        val percent = (sound.volume * PERCENT).roundToInt()
        Text("Volume", style = MaterialTheme.typography.labelLarge)
        val sliding = remember { MutableInteractionSource() }
        val volume = remember { SliderState(percent.toFloat(), CONTINUOUS, 0f..PERCENT) }
        // The slider stands where the settings say, however they came to change.
        SideEffect { volume.value = percent.toFloat() }
        Slider(
            state = volume,
            onValueChange = { onSound(sound.copy(volume = it.roundToInt() / PERCENT)) },
            modifier = Modifier.fillMaxWidth().ringed(sliding).semantics {
                contentDescription = "Volume"
                stateDescription = "$percent percent"
            },
            colors = SliderDefaults.colors(
                thumbColor = Palette.accent,
                activeTrackColor = Palette.accent,
                inactiveTrackColor = Palette.gold,
            ),
            interactionSource = sliding,
        )
        Toggle("Ambience", sound.ambience) { onSound(sound.copy(ambience = it)) }
        Toggle("Music", sound.music) { onSound(sound.copy(music = it)) }
        Toggle("Effects", sound.effects) { onSound(sound.copy(effects = it)) }
        Toggle("Narration", sound.narration) { onSound(sound.copy(narration = it)) }
        Text(
            "Narration reads each scene aloud where its adventure has a recording of it, and is quiet where it has none.",
            color = Palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** A sound on or off by its box, which the whole row, [label] and all, presses, at least a fingertip tall. */
@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val presses = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Sizes.fingertip).ringed(presses)
            .toggleable(on, presses, indication = null, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            on,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = Palette.accent, uncheckedColor = Palette.edge, checkmarkColor = Palette.accentInk),
        )
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** This control, ringed while it has the keyboard's focus, as [presses] tell. */
@Composable
private fun Modifier.ringed(presses: MutableInteractionSource): Modifier {
    val focused by presses.collectIsFocusedAsState()
    return if (focused) border(Sizes.ring, ButtonLook.Plain.ring, MaterialTheme.shapes.small) else this
}

/** The volume's whole, as the slider counts it. */
private const val PERCENT = 100f

/** No marked steps along the slider: it slides freely, its value rounded to a whole percent. */
private const val CONTINUOUS = 0
