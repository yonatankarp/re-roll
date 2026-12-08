package com.yonatankarp.reroll.ui.moment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * [items] laid out in rows, as many to a row as [width] has room for (one on a phone, two on the right page of a
 * tablet's or desktop's book), each drawn by [item] as wide as the others and as tall as the tallest in its row.
 */
@Composable
fun <T> SideBySide(items: List<T>, width: WidthClass, item: @Composable (T, Modifier) -> Unit) {
    val columns = when (width) {
        WidthClass.Phone -> 1
        WidthClass.Tablet, WidthClass.Desktop -> 2
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                row.forEach { Box(Modifier.weight(1f)) { item(it, Modifier.fillMaxSize()) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
