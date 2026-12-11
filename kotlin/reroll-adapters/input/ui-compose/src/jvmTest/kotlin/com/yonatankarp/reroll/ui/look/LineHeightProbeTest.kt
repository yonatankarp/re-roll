package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.TextSize
import kotlin.test.Test

// shortcut: temporary probe of each type slot's line height on each OS, removed before the branch's final commit.
@OptIn(ExperimentalTestApi::class)
class LineHeightProbeTest {
    @Test
    fun `probe line heights`() = onAPhone {
        val log = StringBuilder()
        setContent {
            BookTheme {
                for (size in listOf(TextSize.Regular, TextSize.Largest)) {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * size.percent / 100f)) {
                        val measurer = rememberTextMeasurer()
                        val t = MaterialTheme.typography
                        listOf(
                            "displayLarge" to t.displayLarge, "displayMedium" to t.displayMedium, "displaySmall" to t.displaySmall,
                            "headlineLarge" to t.headlineLarge, "headlineMedium" to t.headlineMedium, "headlineSmall" to t.headlineSmall,
                            "titleLarge" to t.titleLarge, "titleMedium" to t.titleMedium, "titleSmall" to t.titleSmall,
                            "bodyLarge" to t.bodyLarge, "bodyMedium" to t.bodyMedium, "bodySmall" to t.bodySmall,
                            "labelLarge" to t.labelLarge, "labelMedium" to t.labelMedium, "labelSmall" to t.labelSmall,
                        ).forEach { (name, style) ->
                            val m = measurer.measure("Make a hero.", style)
                            log.appendLine("PROBE os=${System.getProperty("os.name")} size=$size $name family=${style.fontFamily} fontSize=${style.fontSize} lineHeight=${style.lineHeight} measured=${m.size.height} baseline=${m.firstBaseline}")
                        }
                    }
                }
            }
        }
        waitForIdle()
        println(log)
    }
}
