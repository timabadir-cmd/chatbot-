package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZemeniBgDeep
import com.example.ui.theme.ZemeniCyan
import com.example.ui.theme.ZemeniCyanLight
import com.example.ui.theme.ZemeniGold
import com.example.ui.theme.ZemeniGoldBright
import com.example.ui.theme.ZemeniGoldDeep
import com.example.ui.theme.ZemeniGoldLight

@Composable
fun ZemeniAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZemeniBgDeep)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1822D3EE), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.10f),
                        radius = size.maxDimension * 0.45f,
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.12f, size.height * 0.10f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1CF59E0B), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.85f),
                        radius = size.maxDimension * 0.50f,
                    ),
                    radius = size.maxDimension * 0.50f,
                    center = Offset(size.width * 0.88f, size.height * 0.85f),
                )
            },
        content = content,
    )
}

@Composable
fun ZemeniPrismBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.25f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0B132B), Color(0xFF1E293B))
                )
            )
            .border(
                width = 1.2.dp,
                color = ZemeniGold.copy(alpha = 0.55f),
                shape = shape,
            )
            .padding(size * 0.12f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Outer Cyan Diamond
            val outerDiamond = Path().apply {
                moveTo(cx, h * 0.08f)
                lineTo(w * 0.92f, cy)
                lineTo(cx, h * 0.92f)
                lineTo(w * 0.08f, cy)
                close()
            }
            drawPath(
                path = outerDiamond,
                brush = Brush.linearGradient(listOf(ZemeniCyan, ZemeniCyanLight)),
                style = Stroke(width = w * 0.04f, join = StrokeJoin.Round),
                alpha = 0.85f,
            )

            // Inner Gold Diamond
            val innerDiamond = Path().apply {
                moveTo(cx, h * 0.20f)
                lineTo(w * 0.80f, cy)
                lineTo(cx, h * 0.80f)
                lineTo(w * 0.20f, cy)
                close()
            }
            drawPath(
                path = innerDiamond,
                brush = Brush.linearGradient(listOf(ZemeniGoldLight, ZemeniGold)),
                style = Stroke(width = w * 0.032f, join = StrokeJoin.Round),
                alpha = 0.92f,
            )

            // Bold Gold Z Prism Stroke
            val zPath = Path().apply {
                moveTo(w * 0.30f, h * 0.33f)
                lineTo(w * 0.70f, h * 0.33f)
                lineTo(w * 0.32f, h * 0.67f)
                lineTo(w * 0.70f, h * 0.67f)
            }
            drawPath(
                path = zPath,
                brush = Brush.linearGradient(
                    listOf(ZemeniGoldLight, ZemeniGoldBright, ZemeniGoldDeep)
                ),
                style = Stroke(
                    width = w * 0.095f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // 4 Cardinal Corner Nodes
            val r = w * 0.042f
            drawCircle(color = ZemeniCyanLight, radius = r, center = Offset(cx, h * 0.08f))
            drawCircle(color = ZemeniGold, radius = r, center = Offset(cx, h * 0.92f))
            drawCircle(color = ZemeniGold, radius = r * 0.85f, center = Offset(w * 0.08f, cy))
            drawCircle(color = ZemeniCyanLight, radius = r * 0.85f, center = Offset(w * 0.92f, cy))
        }
    }
}
