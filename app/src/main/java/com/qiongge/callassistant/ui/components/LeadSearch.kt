package com.qiongge.callassistant.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qiongge.callassistant.ui.theme.AppMotion
import com.qiongge.callassistant.ui.theme.G2CornerShape

@Composable
internal fun LeadSearch(query: String, onChange: (String) -> Unit) {
    val feedback = LocalAppHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus by animateFloatAsState(if (focused) 1f else 0f, AppMotion.selection(), label = "searchFocus")
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = 0.98f + 0.02f * focus },
        interactionSource = interaction,
        singleLine = true,
        label = { Text("搜索姓名或电话号码") },
        shape = G2CornerShape(18.dp),
        leadingIcon = {
            val color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = -12f * focus }) {
                val u = size.width / 22f
                drawCircle(color, 6.5f * u, Offset(9*u, 9*u), style = Stroke(2*u))
                drawLine(color, Offset(14*u, 14*u), Offset(20*u, 20*u), 2*u, StrokeCap.Round)
            }
        },
        trailingIcon = {
            AnimatedVisibility(query.isNotEmpty()) {
                IconButton(
                    modifier = Modifier.semantics { contentDescription = "清空搜索" },
                    onClick = { feedback.play(); onChange("") },
                ) { Text("×", style = MaterialTheme.typography.headlineSmall) }
            }
        },
    )
}

@Composable
internal fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val feedback = LocalAppHaptics.current
    FilterChip(
        selected = selected,
        onClick = { feedback.play(); onClick() },
        label = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AnimatedVisibility(selected) {
                    val tint = LocalContentColor.current
                    Canvas(Modifier.padding(end = 5.dp).size(14.dp)) {
                        val u = size.width / 14f
                        val elbow = Offset(5*u, 10*u)
                        drawLine(tint, Offset(2*u, 7*u), elbow, 2*u, StrokeCap.Round)
                        drawLine(tint, elbow, Offset(12*u, 3*u), 2*u, StrokeCap.Round)
                    }
                }
                Text(label)
            }
        },
        shape = G2CornerShape(50.dp),
    )
}
