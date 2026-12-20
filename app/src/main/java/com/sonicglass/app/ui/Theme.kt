package com.sonicglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Deep, cool palette: luminous accents over a near-black glass canvas.
val Ink = Color(0xFF050B0D)
val Emerald = Color(0xFF55E6B0)
val Mint = Color(0xFFB5FFE0)
val DeepEmerald = Color(0xFF087B61)
val Muted = Color(0xFF91AAA3)
val PanelSolid = Color(0xFF132321)

@Composable
fun SonicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Emerald,
            onPrimary = Ink,
            secondary = Mint,
            onSecondary = Ink,
            background = Ink,
            onBackground = Color.White,
            surface = PanelSolid,
            onSurface = Color.White,
            surfaceVariant = Color(0xFF1B302E),
            onSurfaceVariant = Mint,
            error = Color(0xFFFF7777),
        ),
        content = content,
    )
}

/** Dark atmospheric canvas with restrained emerald and cool-white light blooms. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF102824), Color(0xFF071211), Ink, Color(0xFF030708))
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF62F5C0).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(900f, 0f),
                        radius = 980f,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(DeepEmerald.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(0f, 2000f),
                        radius = 1150f,
                    )
                )
        )
        content()
    }
}

/**
 * Lightweight liquid-glass surface. Uses layered translucent gradients and a fine rim
 * instead of real-time blur, keeping scrolling and animations smooth on mid-range phones.
 */
fun Modifier.glass(shape: Shape = RoundedCornerShape(22.dp)): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFBFFFF0).copy(alpha = 0.13f),
                0.18f to Color(0xFF3A8F78).copy(alpha = 0.22f),
                0.58f to Color(0xFF15352F).copy(alpha = 0.72f),
                1.0f to Color(0xFF081613).copy(alpha = 0.88f),
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 1200f),
        )
    )
    .border(
        1.dp,
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color(0xFF8FFFD7).copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.045f),
            ),
            start = Offset(0f, 0f),
            end = Offset(700f, 900f),
        ),
        shape,
    )

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.glass(RoundedCornerShape(24.dp)).padding(16.dp), content = content)
}
