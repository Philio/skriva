package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp

internal fun Modifier.drawnLoupe(center: () -> Offset, background: Color, border: Color): Modifier = composed {
    val layer = rememberGraphicsLayer()
    drawWithContent {
        val point = center()
        if (!point.isSpecified) {
            drawContent()
            return@drawWithContent
        }
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
        drawLoupe(layer, point, background, border)
    }
}

private fun DrawScope.drawLoupe(layer: GraphicsLayer, point: Offset, background: Color, border: Color) {
    val width = LoupeWidth.toPx()
    val height = LoupeHeight.toPx()
    val left = (point.x - width / 2).coerceIn(0f, (size.width - width).coerceAtLeast(0f))
    val top = (point.y - LoupeLift.toPx() - height).coerceAtLeast(0f)
    val corner = CornerRadius(height / 2)
    val outline = Path().apply { addRoundRect(RoundRect(left, top, left + width, top + height, corner)) }
    clipPath(outline) {
        drawRect(background, Offset(left, top), Size(width, height))
        withTransform({
            translate(left + width / 2 - point.x * LoupeZoom, top + height / 2 - point.y * LoupeZoom)
            scale(LoupeZoom, LoupeZoom, pivot = Offset.Zero)
        }) {
            drawLayer(layer)
        }
    }
    drawRoundRect(border, Offset(left, top), Size(width, height), corner, style = Stroke(1.dp.toPx()))
}

private val LoupeWidth = 120.dp
private val LoupeHeight = 44.dp
private val LoupeLift = 12.dp
private const val LoupeZoom = 1.4f
