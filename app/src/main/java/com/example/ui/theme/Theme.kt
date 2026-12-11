package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZemeniDarkColorScheme = darkColorScheme(
    primary = ZemeniGold,
    onPrimary = ZemeniOnGold,
    primaryContainer = ZemeniGoldSoft,
    onPrimaryContainer = ZemeniGoldLight,
    secondary = ZemeniCyan,
    onSecondary = ZemeniOnGold,
    secondaryContainer = ZemeniCyanSoft,
    onSecondaryContainer = ZemeniCyanLight,
    tertiary = ZemeniGoldBright,
    onTertiary = ZemeniOnGold,
    background = ZemeniBgDeep,
    onBackground = ZemeniTextMain,
    surface = ZemeniBgSurface,
    onSurface = ZemeniTextMain,
    surfaceVariant = ZemeniBgCard,
    onSurfaceVariant = ZemeniTextMuted,
    surfaceContainerHigh = ZemeniBgElevated,
    outline = ZemeniBorder,
    outlineVariant = ZemeniGoldBorder,
    error = ZemeniDanger,
    onError = ZemeniTextMain,
)

val ZemeniShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ZemeniTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ZemeniDarkColorScheme,
        typography = ZemeniTypography,
        shapes = ZemeniShapes,
        content = content,
    )
}
