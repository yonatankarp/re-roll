package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.yonatankarp.reroll.ui.look.resources.Res
import com.yonatankarp.reroll.ui.look.resources.bookinsanity
import com.yonatankarp.reroll.ui.look.resources.bookinsanity_bold
import com.yonatankarp.reroll.ui.look.resources.bookinsanity_bold_italic
import com.yonatankarp.reroll.ui.look.resources.bookinsanity_italic
import com.yonatankarp.reroll.ui.look.resources.mr_eaves_small_caps
import com.yonatankarp.reroll.ui.look.resources.nodesto_caps_condensed
import com.yonatankarp.reroll.ui.look.resources.scaly_sans
import com.yonatankarp.reroll.ui.look.resources.scaly_sans_bold
import com.yonatankarp.reroll.ui.look.resources.scaly_sans_caps
import com.yonatankarp.reroll.ui.look.resources.scaly_sans_caps_bold
import org.jetbrains.compose.resources.Font

/**
 * The book's typefaces, Solbera's recreations under CC BY-SA 4.0 (credited in About): [body] for what is read
 * and for buttons, [title] for titles, [face] for labels and small print; [heading] and [caps], small capitals, set
 * the printed sheet's headings and labels alone.
 */
class Faces(
    val body: FontFamily,
    val heading: FontFamily,
    val title: FontFamily,
    val face: FontFamily,
    val caps: FontFamily,
) {
    companion object {
        /** The faces, read from the module's font resources. */
        @Composable
        fun read(): Faces = Faces(
            body = FontFamily(
                Font(Res.font.bookinsanity),
                Font(Res.font.bookinsanity_bold, FontWeight.Bold),
                Font(Res.font.bookinsanity_italic, style = FontStyle.Italic),
                Font(Res.font.bookinsanity_bold_italic, FontWeight.Bold, FontStyle.Italic),
            ),
            heading = FontFamily(Font(Res.font.mr_eaves_small_caps)),
            title = FontFamily(Font(Res.font.nodesto_caps_condensed)),
            face = FontFamily(Font(Res.font.scaly_sans), Font(Res.font.scaly_sans_bold, FontWeight.Bold)),
            caps = FontFamily(Font(Res.font.scaly_sans_caps), Font(Res.font.scaly_sans_caps_bold, FontWeight.Bold)),
        )
    }
}
