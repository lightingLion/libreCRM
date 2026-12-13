package com.qiongge.callassistant.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.qiongge.callassistant.ui.theme.AppMotion
import com.qiongge.callassistant.ui.theme.NumberTypography

internal fun fraction(value: Int, total: Int): Float =
    if (total <= 0) 0f else (value.toFloat() / total).coerceIn(0f, 1f)

internal fun percent(value: Int, total: Int): Int =
    if (total <= 0) 0 else (value.coerceIn(0, total) * 100L / total).toInt()

@Composable
internal fun RollingCount(value: Int, style: TextStyle = NumberTypography) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(tween(165)) { it * direction } + fadeIn(tween(120)))
                .togetherWith(slideOutVertically(tween(165)) { -it * direction } + fadeOut(tween(100)))
        },
        modifier = Modifier.clearAndSetSemantics { contentDescription = value.toString() },
        label = "count",
    ) { Text(it.toString(), style = style) }
}

/** Passive indicator; the parent row owns a single accessible switch action. */
@Composable
internal fun StretchToggle(checked: Boolean, enabled: Boolean = true) {
    val position by animateFloatAsState(if (checked) 1f else 0f, AppMotion.selection(), label = "toggle")
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.size(48.dp, 28.dp).graphicsLayer { alpha = if (enabled) 1f else 0.45f }) {
        val t = position.coerceIn(0f, 1f)
        val x = if (layoutDirection == LayoutDirection.Rtl) 1f - t else t
        val track = lerp(scheme.outline, scheme.primary, t)
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val inset = 4.dp.toPx()
        val diameter = size.height - inset * 2
        val width = diameter + 28.dp.toPx() * x * (1f - x)
        val left = inset + x * (size.width - width - 2 * inset)
        drawRoundRect(lerp(scheme.surface, scheme.onPrimary, t), Offset(left, inset), Size(width, diameter), radius)
        if (t > 0.5f) {
            val c = Offset(left + width / 2, center.y)
            val len = 5.dp.toPx() * (2 * t - 1)
            val joint = c + Offset(-len * 0.25f, len * 0.55f)
            drawLine(track, c - Offset(len, len * 0.1f), joint, 2.dp.toPx(), StrokeCap.Round)
            drawLine(track, joint, c + Offset(len, -len * 0.65f), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
internal fun TaskMeter(done: Int, total: Int) {
    val target = fraction(done, total)
    val progress by animateFloatAsState(target, AppMotion.selection(), label = "taskMeter")
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.weight(1f).height(9.dp).progressSemantics(target)) {
            val count = total.coerceIn(1, 16)
            val gap = 2.dp.toPx().coerceAtMost(size.width / (count * 2f))
            val width = (size.width - gap * (count - 1)) / count
            val radius = CornerRadius(2.dp.toPx())
            repeat(count) { index ->
                val part = (progress * count - index).coerceIn(0f, 1f)
                val rtl = layoutDirection == LayoutDirection.Rtl
                val start = (if (rtl) count - index - 1 else index) * (width + gap)
                drawRoundRect(colors.surfaceVariant, Offset(start, 0f), Size(width, size.height), radius)
                if (part > 0f) {
                    val left = if (rtl) start + width * (1f - part) else start
                    drawRoundRect(colors.primary, Offset(left, 0f), Size(width * part, size.height), radius)
                }
            }
        }
        Text("${percent(done, total)}%", style = MaterialTheme.typography.labelLarge, color = colors.primary)
    }
}

@Composable
internal fun CountdownRing(seconds: Int, total: Int) {
    val remaining by animateFloatAsState(fraction(seconds, total), tween(210), label = "remaining")
    Box(Modifier.sizeIn(minWidth = 42.dp, minHeight = 42.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { remaining }, modifier = Modifier.matchParentSize().clearAndSetSemantics {},
            strokeWidth = 3.dp, trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Box(Modifier.padding(8.dp)) { RollingCount(seconds) }
    }
}

@Composable
internal fun DisclosureButton(expanded: Boolean, label: String, onClick: () -> Unit) {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, AppMotion.selection(), label = "disclosure")
    val feedback = LocalAppHaptics.current
    TextButton(
        onClick = { feedback.play(); onClick() },
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "已展开" else "已收起" },
    ) {
        Text(label)
        Spacer(Modifier.width(8.dp))
        val color = LocalContentColor.current
        Canvas(Modifier.size(16.dp).graphicsLayer { rotationZ = angle }) {
            val tip = Offset(center.x, size.height * 0.66f)
            for (x in listOf(0.18f, 0.82f)) {
                drawLine(color, Offset(x * size.width, size.height * 0.34f), tip, 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
