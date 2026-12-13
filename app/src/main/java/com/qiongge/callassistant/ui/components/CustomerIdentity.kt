package com.qiongge.callassistant.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qiongge.callassistant.data.local.entity.ContactStatus
import com.qiongge.callassistant.ui.theme.DialNumberTypography
import com.qiongge.callassistant.ui.theme.G2CornerShape
import kotlinx.coroutines.delay

/** Format only unambiguous bare mobile numbers. Never change the dial/copy target. */
internal fun phoneLabel(raw: String): String =
    if (raw.length == 11 && raw[0] == '1' && raw[1] in '3'..'9' && raw.all { it in '0'..'9' }) {
        "${raw.take(3)} ${raw.substring(3, 7)} ${raw.takeLast(4)}"
    } else raw

internal fun monogram(name: String): String {
    val text = name.trim()
    return if (text.isEmpty()) "客" else text.substring(0, text.offsetByCodePoints(0, 1))
}

@Composable
internal fun CustomerMark(name: String) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(46.dp).background(colors.primaryContainer, G2CornerShape(16.dp))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(monogram(name), style = MaterialTheme.typography.headlineSmall, color = colors.onPrimaryContainer, maxLines = 1)
    }
}

@Composable
internal fun StatusMark(status: ContactStatus, label: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        when (status) {
            ContactStatus.DO_NOT_CONTACT -> colors.error
            ContactStatus.NOT_CONTACTED, ContactStatus.NOT_INTERESTED -> colors.onSurfaceVariant
            ContactStatus.CUSTOM, ContactStatus.UNREACHED -> colors.secondary
            else -> colors.primary
        }, label = "contactStatus",
    )
    Row(
        modifier.background(color.copy(alpha = 0.1f), G2CornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.size(6.dp)) { drawCircle(color) }
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun PhoneReadout(phone: String, enabled: Boolean) {
    val context = LocalContext.current
    val feedback = LocalAppHaptics.current
    var copied by remember(phone) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, G2CornerShape(16.dp))
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(phoneLabel(phone), Modifier.weight(1f), style = DialNumberTypography)
        IconButton(
            enabled = enabled,
            modifier = Modifier.semantics {
                contentDescription = if (copied) "号码已复制" else "复制电话号码"
                liveRegion = LiveRegionMode.Polite
            },
            onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return@IconButton
                val clip = ClipData.newPlainText("电话号码", phone)
                if (Build.VERSION.SDK_INT >= 33) {
                    clip.description.extras = PersistableBundle().apply {
                        putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
                clipboard.setPrimaryClip(clip)
                copied = true
                feedback.play(Pulse.Confirm)
            },
        ) {
            val tint = MaterialTheme.colorScheme.primary
            Crossfade(copied, label = "copyNumber") { done ->
                Canvas(Modifier.size(22.dp)) {
                    val u = size.width / 22f
                    val stroke = 1.8f * u
                    if (done) {
                        val elbow = Offset(9 * u, 16 * u)
                        drawLine(tint, Offset(4 * u, 11 * u), elbow, stroke, StrokeCap.Round)
                        drawLine(tint, elbow, Offset(19 * u, 6 * u), stroke, StrokeCap.Round)
                    } else {
                        drawRoundRect(tint, Offset(7*u, 7*u), Size(12*u, 13*u), CornerRadius(3*u), Stroke(stroke))
                        drawLine(tint, Offset(3*u, 14*u), Offset(3*u, 3*u), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(3*u, 3*u), Offset(14*u, 3*u), stroke, StrokeCap.Round)
                    }
                }
            }
        }
    }
}
