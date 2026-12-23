package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/** A printed section's [title], in small capitals over a rule. */
@Composable
internal fun SectionHeading(title: String, look: Printed) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = look.heading)
        Box(Modifier.padding(top = Printed.NEAR / 2).fillMaxWidth().height(Printed.HAIRLINE * 2).background(Printed.INK))
    }
}
