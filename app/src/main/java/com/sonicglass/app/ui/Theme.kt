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

// Emerald Glass palette
val Ink = Color(0xFF07130F)
val Emerald = Color(0xFF21D18B)
val Mint = Color(0xFF9AF4C9)
val DeepEmerald = Color(0xFF075B3C)
val Muted = Color(0xFF8FA89D)
val PanelSolid = Color(0xFF14251E)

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
            surfaceVariant = Color(0xFF1B3128),
            onSurfaceVariant = Mint,
            error = Color(0xFFFF6B6B),
        ),
        content = content,
    )
}

/** Full-screen emerald gradient with soft light glows behind the glass panels. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF123B2C), Ink, Color(0xFF050B08))))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Emerald.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(900f, 0f),
                        radius = 900f,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(DeepEmerald.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(0f, 2000f),
                        radius = 1100f,
                    )
                )
        )
        content()
    }
}

/** Translucent frosted-glass surface with a light rim. */
fun Modifier.glass(shape: Shape = RoundedCornerShape(22.dp)): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            listOf(Color(0xFF1F4437).copy(alpha = 0.70f), Color(0xFF0E1D17).copy(alpha = 0.82f))
        )
    )
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.03f))),
        shape,
    )

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.glass().padding(16.dp), content = content)
}
