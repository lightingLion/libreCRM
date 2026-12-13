package com.qiongge.callassistant.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
                SettingsSectionTitle("外观")
                ThemeSelector(themeMode, onThemeChange)
                SettingsSectionTitle("拨号")
                ListItem(
                    headlineContent = { Text("默认拨号卡") },
                    supportingContent = {
                        Text(if (preferredDialSim == null) "跟随系统默认" else
                            sims.firstOrNull { it.key == preferredDialSim }?.label ?: "原号卡不可用，请重新选择")
                    },
                    colors = rowColors,
                    modifier = Modifier.clickable(role = Role.Button) {
                        if (dialing.hasPhoneStatePermission()) {
                            simDenied = false
                            showSims = true
                        } else permission.launch(Manifest.permission.READ_PHONE_STATE)
                    },
                )
                if (simDenied) Text("选择号卡需要电话状态权限。", color = MaterialTheme.colorScheme.error)
                if (preferredDialSim != null) {
                    TextButton(onClick = { onPreferredDialSimChange(null) }) { Text("恢复系统默认") }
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
                    trailingContent = { Switch(checked = ocrEnabled, enabled = enabled, onCheckedChange = null) },
                    colors = rowColors,
                    modifier = Modifier.animateContentSize().toggleable(
                        value = ocrEnabled, role = Role.Switch, enabled = enabled,
                    ) { turnOn ->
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
                    modifier = Modifier.clickable(role = Role.Button, onClick = onChooseDirectory),
                )
                if (directoryLabel != null) {
                    TextButton(onClick = onClearDirectory) { Text("取消默认目录") }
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
private fun ThemeSelector(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().selectableGroup()
            .background(colors.surfaceContainerHighest, G2CornerShape(18.dp)).padding(AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeMode.entries.forEach { option ->
            val selected = mode == option
            val background by animateColorAsState(
                if (selected) colors.primary else Color.Transparent,
                animationSpec = AppMotion.selection(), label = "themeSelection",
            )
            Box(
                Modifier.weight(1f).clip(G2CornerShape(14.dp)).background(background)
                    .selectable(selected, role = Role.RadioButton) { onChange(option) }
                    .heightIn(min = AppSpacing.touchTarget),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option.label, color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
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
