package dev.skriva.image

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import dev.skriva.editor.SkrivaBlockScope

@Composable
internal fun SkrivaBlockScope.ImageBlock(images: SkrivaImages) {
    val image = SkrivaImage.from(block) ?: return
    val labels = images.labels
    val upload = images.uploadOf(image.src)
    var selected by remember { mutableStateOf(false) }
    var loaded by remember(image.src) { mutableStateOf(false) }
    val editor = state
    val reordering = editor?.reorderMode == true
    val ratio = image.width?.let { width -> image.height?.takeIf { width > 0 && it > 0 }?.let { width.toFloat() / it } }
    val shape = RoundedCornerShape(8.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(colors.surface)) {
        AsyncImage(
            model = image.src,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth()
                .then(if (ratio != null) Modifier.aspectRatio(ratio) else Modifier)
                .alpha(if (upload == ImageUpload.Uploading) 0.5f else 1f),
            contentScale = if (ratio != null) ContentScale.Crop else ContentScale.FillWidth,
            onState = { loaded = it is AsyncImagePainter.State.Success },
        )
        if (ratio == null && !loaded) Spacer(Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        Box(
            Modifier.matchParentSize()
                .clickable(enabled = editor != null && !reordering) { selected = !selected }
                .semantics {
                    contentDescription = image.alt ?: labels.image
                    role = Role.Image
                },
        )
        when (upload) {
            ImageUpload.Uploading -> Box(
                Modifier.align(Alignment.Center)
                    .size(48.dp)
                    .background(colors.surface.copy(alpha = 0.85f), CircleShape)
                    .semantics { contentDescription = labels.uploading },
                contentAlignment = Alignment.Center,
            ) {
                Spinner(colors.accent, Modifier.size(28.dp))
            }
            ImageUpload.Failed -> if (editor != null) Column(
                Modifier.align(Alignment.Center).background(colors.surface.copy(alpha = 0.92f), shape).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(labels.uploadFailed, style = textStyle)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action(labels.retry) { images.retry(editor, image.src) }
                    Action(labels.remove) { remove() }
                }
            }
            null -> Unit
        }
        if (selected && editor != null && !reordering) {
            Box(Modifier.matchParentSize().border(2.dp, colors.accent, shape))
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(role = Role.Button) { remove() }
                    .semantics { contentDescription = labels.removeImage },
                contentAlignment = Alignment.Center,
            ) {
                Image(ImageIcons.Close, contentDescription = null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(Color.White))
            }
        }
    }
}

@Composable
private fun SkrivaBlockScope.Action(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        style = textStyle.copy(color = colors.accent, fontWeight = FontWeight.Medium),
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun Spinner(color: Color, modifier: Modifier) {
    val angle by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
    )
    Canvas(modifier) {
        val stroke = 3.dp.toPx()
        drawArc(color, angle, 270f, useCenter = false, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
