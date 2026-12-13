package com.qiongge.callassistant.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import com.qiongge.callassistant.ui.components.LocalAppHaptics
import com.qiongge.callassistant.ui.components.StretchToggle
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qiongge.callassistant.data.preferences.ThemeMode
import com.qiongge.callassistant.domain.calling.DialSim
import com.qiongge.callassistant.domain.calling.PhoneDialing
import com.qiongge.callassistant.ui.theme.AppMotion
import com.qiongge.callassistant.ui.theme.AppSpacing
import com.qiongge.callassistant.ui.theme.G2CornerShape
import com.qiongge.callassistant.ui.theme.cardSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun SettingsDialog(
    themeMode: ThemeMode,
    hapticsEnabled: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    preferredDialSim: String?,
    onPreferredDialSimChange: (String?) -> Unit,
    ocrEnabled: Boolean,
    modelBusy: Boolean,
    importBusy: Boolean,
    modelMessage: String?,
    onUpdateModels: (Uri?) -> Unit,
    directoryLabel: String?,
    directoryMessage: String?,
    onThemeChange: (ThemeMode) -> Unit,
    onChooseDirectory: () -> Unit,
    onClearDirectory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val feedback = LocalAppHaptics.current
    val context = LocalContext.current
    val dialing = remember(context) { PhoneDialing(context) }
    var showSims by rememberSaveable { mutableStateOf(false) }
    var simDenied by rememberSaveable { mutableStateOf(false) }
    var sims by remember { mutableStateOf(emptyList<DialSim>()) }
    LaunchedEffect(showSims, preferredDialSim) {
        if (showSims || preferredDialSim != null) {
            sims = withContext(Dispatchers.IO) { dialing.availableSims() }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        simDenied = !granted
        showSims = granted
    }
    val choosePack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onUpdateModels(uri)
    }
    val rowColors = ListItemDefaults.colors(containerColor = Color.Transparent)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsSectionTitle("外观")
                    Spacer(Modifier.weight(1f))
                    DayNightMark(themeMode)
                }
                ThemeSelector(themeMode, onThemeChange)
                ListItem(
                    headlineContent = { Text("触感反馈") },
                    supportingContent = { Text("跟随系统触感设置") },
                    trailingContent = { StretchToggle(hapticsEnabled) },
                    colors = rowColors,
                    modifier = Modifier.toggleable(
                        value = hapticsEnabled, role = Role.Switch, onValueChange = onHapticsChange,
                    ),
                )
                HorizontalDivider()
                SettingsSectionTitle("拨号")
                ListItem(
                    headlineContent = { Text("默认拨号卡") },
                    supportingContent = {
                        Text(if (preferredDialSim == null) "跟随系统默认" else
                            sims.firstOrNull { it.key == preferredDialSim }?.label ?: "原号卡不可用，请重新选择")
                    },
                    colors = rowColors,
                    modifier = Modifier.clickable(role = Role.Button) {
                        feedback.play()
                        if (dialing.hasPhoneStatePermission()) {
                            simDenied = false
                            showSims = true
                        } else permission.launch(Manifest.permission.READ_PHONE_STATE)
                    },
                )
                if (simDenied) Text("选择号卡需要电话状态权限。", color = MaterialTheme.colorScheme.error)
                if (preferredDialSim != null) {
                    TextButton(onClick = { feedback.play(); onPreferredDialSimChange(null) }) { Text("恢复系统默认") }
                }
                HorizontalDivider()
                SettingsSectionTitle("导入")
                val enabled = !modelBusy && !importBusy
                ListItem(
                    headlineContent = { Text("离线图片识别") },
                    supportingContent = {
                        Text(
                            when {
                                modelBusy -> "正在处理模型…"
                                importBusy -> "请等待当前导入操作完成"
                                ocrEnabled -> "关闭将删除本机模型，保留名单和草稿。"
                                else -> "开启时选择 libreCRM-ocr-v1.zip，安装后约占 38 MB。"
                            },
                        )
                    },
                    trailingContent = { StretchToggle(ocrEnabled, enabled) },
                    colors = rowColors,
                    modifier = Modifier.animateContentSize().toggleable(
                        value = ocrEnabled, role = Role.Switch, enabled = enabled,
                    ) { turnOn ->
                        feedback.play()
                        if (turnOn) choosePack.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                        else onUpdateModels(null)
                    },
                )
                if (modelBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (modelMessage != null) Text(modelMessage, color = MaterialTheme.colorScheme.error)
                HorizontalDivider()
                SettingsSectionTitle("导出")
                ListItem(
                    headlineContent = { Text("CSV 默认保存目录") },
                    supportingContent = { Text(directoryLabel ?: "每次导出时选择位置") },
                    colors = rowColors,
                    modifier = Modifier.clickable(role = Role.Button) { feedback.play(); onChooseDirectory() },
                )
                if (directoryLabel != null) {
                    TextButton(onClick = { feedback.play(); onClearDirectory() }) { Text("取消默认目录") }
                }
                if (directoryMessage != null) Text(directoryMessage, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        containerColor = MaterialTheme.colorScheme.cardSurface,
    )
    if (showSims) {
        PreferredDialSimDialog(sims, preferredDialSim, onDismiss = { showSims = false }) {
            onPreferredDialSimChange(it)
            showSims = false
        }
    }
}

@Composable
private fun DayNightMark(mode: ThemeMode) {
    val dark = mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    val night by animateFloatAsState(if (dark) 1f else 0f, AppMotion.selection(), label = "dayNight")
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.padding(top = 8.dp).size(24.dp)) {
        val radius = size.minDimension * (0.23f + night * 0.17f)
        drawCircle(scheme.primary, radius)
        repeat(8) {
            val angle = it * Math.PI / 4.0
            val v = Offset(kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat())
            drawLine(scheme.primary, center + v * size.width * 0.33f, center + v * size.width * 0.46f,
                strokeWidth = 1.6.dp.toPx(), alpha = 1f - night)
        }
        drawCircle(scheme.cardSurface, radius, center + Offset(radius, -radius) * (2f - 1.44f * night))
    }
}

@Composable
private fun ThemeSelector(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val feedback = LocalAppHaptics.current
    val colors = MaterialTheme.colorScheme
    val modes = ThemeMode.entries
    val position by animateFloatAsState(mode.ordinal.toFloat(), AppMotion.selection(), label = "themePosition")
    Row(
        Modifier.fillMaxWidth().selectableGroup()
            .background(colors.surfaceContainerHighest, G2CornerShape(18.dp)).padding(AppSpacing.xs)
            .drawBehind {
                val unit = size.width / modes.size
                val x = if (layoutDirection == LayoutDirection.Rtl) modes.lastIndex - position else position
                val stretch = kotlin.math.abs(x - kotlin.math.round(x)) * 0.22f
                drawRoundRect(
                    colors.cardSurface, Offset((x - stretch) * unit, 0f),
                    Size(unit * (1f + 2 * stretch), size.height), CornerRadius(14.dp.toPx()),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        modes.forEach { option ->
            val selected = mode == option
            Box(
                Modifier.weight(1f).clip(G2CornerShape(14.dp))
                    .selectable(selected, role = Role.RadioButton) {
                        if (!selected) { feedback.play(); onChange(option) }
                    }
                    .heightIn(min = AppSpacing.touchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option.label, color = if (selected) colors.primary else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(top = AppSpacing.md, bottom = AppSpacing.xs),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}
