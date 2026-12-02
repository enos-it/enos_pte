package com.enos.enospte.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/** Nevsiljivo, programsko izrisano ozadje; brez slikovne datoteke. */
@Composable
fun EnosBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(EnosBackground)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waves = listOf(
                Triple(0.79f, 0.07f, Color(0x225FAD91)),
                Triple(0.86f, -0.05f, Color(0x2296C7A0)),
                Triple(0.92f, 0.06f, Color(0x3394D5BF))
            )
            waves.forEach { (start, bend, tint) ->
                val path = Path().apply {
                    moveTo(0f, h * start)
                    cubicTo(w * .30f, h * (start + bend), w * .68f, h * (start - bend), w, h * (start - .025f))
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path, tint)
            }
        }
        content()
    }
}
