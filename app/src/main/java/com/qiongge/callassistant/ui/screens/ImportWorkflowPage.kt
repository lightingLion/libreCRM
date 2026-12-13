package com.qiongge.callassistant.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.qiongge.callassistant.data.local.entity.CustomerEntity
import com.qiongge.callassistant.data.local.entity.ImportDraftImageEntity
import com.qiongge.callassistant.data.local.entity.ImportDraftRowEntity
import com.qiongge.callassistant.data.local.entity.ImportSkipReason
import com.qiongge.callassistant.data.repository.ImportDraftRules
import com.qiongge.callassistant.domain.importing.PhoneRecognition
import com.qiongge.callassistant.ocr.layout.OcrSourceCellCodec
import com.qiongge.callassistant.ocr.engine.LocalPaddleOcrEngine.Companion.MAX_IMAGES
import com.qiongge.callassistant.ui.MainUiState
import com.qiongge.callassistant.ui.components.CardMotionProfile
import com.qiongge.callassistant.ui.components.EditorialButton
import com.qiongge.callassistant.ui.components.RollingCount
import com.qiongge.callassistant.ui.components.DisclosureButton
import com.qiongge.callassistant.ui.components.LocalAppHaptics
import com.qiongge.callassistant.ui.components.Pulse
import com.qiongge.callassistant.ui.components.InsetPill
import com.qiongge.callassistant.ui.components.InsetSurface
import com.qiongge.callassistant.ui.components.RaisedCard
import com.qiongge.callassistant.ui.theme.G2CornerShape
import com.qiongge.callassistant.ui.theme.CountTypography
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ImportListPage(
    state: MainUiState,
    onAddImages: (List<Uri>, List<File>) -> Unit,
    onAddTabularFile: (Uri) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onAddManualRow: () -> Unit,
    onUpdateRow: (ImportDraftRowEntity) -> Unit,
    onDeleteRow: (Long) -> Unit,
    onRetryImage: (Long) -> Unit,
    onApplyFieldMapping: (Long, Int, Int) -> Unit,
    onApplyFileFieldMapping: (String, Int, Int) -> Unit,
    onDiscardDraft: () -> Unit,
    onCommitDraft: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalAppHaptics.current
    val context = LocalContext.current
    val snapshot = state.importDraft
    val imageSlotsRemaining = (MAX_IMAGES - (snapshot?.images?.size ?: 0)).coerceAtLeast(0)
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var previewImage by remember { mutableStateOf<ImportDraftImageEntity?>(null) }
    var fieldMappingImage by remember { mutableStateOf<ImportDraftImageEntity?>(null) }
    var fieldMappingFileName by remember { mutableStateOf<String?>(null) }
    var showDiscardConfirmation by remember { mutableStateOf(false) }
    var localMessage by remember { mutableStateOf<String?>(null) }

    val ocrEnabled = state.ocrEnabled && !state.modelBusy
    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && ocrEnabled) onAddImages(listOf(uri), emptyList())
    }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = imageSlotsRemaining.coerceAtLeast(2)),
    ) { uris ->
        if (ocrEnabled && uris.isNotEmpty()) onAddImages(uris, emptyList())
    }
    val chooseImages: () -> Unit = {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (imageSlotsRemaining == 1) singlePicker.launch(request)
        else if (imageSlotsRemaining > 1) imagePicker.launch(request)
    }
    val tabularFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onAddTabularFile)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val file = pendingCaptureFile
        val uri = pendingCaptureUri
        pendingCaptureFile = null
        pendingCaptureUri = null
        if (saved && file != null && uri != null) onAddImages(listOf(uri), listOf(file)) else file?.delete()
    }
    val launchCamera: () -> Unit = {
        var createdFile: File? = null
        try {
            val directory = File(context.cacheDir, "ocr-camera")
            if (!directory.exists() && !directory.mkdirs()) error("无法创建临时拍照目录")
            val file = File.createTempFile("capture-", ".jpg", directory)
            createdFile = file
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            pendingCaptureFile = file
            pendingCaptureUri = uri
            camera.launch(uri)
        } catch (_: Exception) {
            createdFile?.delete()
            pendingCaptureFile = null
            pendingCaptureUri = null
            localMessage = "相机暂时无法打开，请从相册选择图片。"
        }
    }

    var title by remember(snapshot?.draft?.id) { mutableStateOf(snapshot?.draft?.title.orEmpty()) }
    var showActiveRows by remember(snapshot?.draft?.id) { mutableStateOf(false) }
    var showSkippedRows by remember(snapshot?.draft?.id) { mutableStateOf(false) }
    val preview = remember(snapshot?.rows) { ImportPreviewIndex(snapshot?.rows.orEmpty()) }
    val activeRows = preview.active
    val skippedRows = preview.skipped
    val customersByPhone = remember(state.allCustomers, activeRows.isEmpty()) {
        if (activeRows.isEmpty()) emptyMap() else state.allCustomers.mapNotNull { customer ->
            PhoneRecognition.comparableDigits(customer.phone)?.let { it to customer }
        }.groupBy({ it.first }, { it.second })
    }
    val reusedCount = remember(activeRows, customersByPhone) {
        activeRows.count { row ->
            row.duplicateMode != LocalOcrImportMode.CREATE_NEW &&
                PhoneRecognition.comparableDigits(row.phone)?.let(customersByPhone::containsKey) == true
        }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        overscrollEffect = rememberOverscrollEffect(),
    ) {
        item(key = "import-intro") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("导入名单", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
                Text(
                    if (ocrEnabled) "导入图片、CSV 或 Excel；缺项、无效和重复号码自动跳过。"
                    else "导入 CSV 或 Excel；缺项、无效和重复号码自动跳过。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        state.importMessage?.let { message ->
            item(key = "import-message") {
                InsetSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onDismissMessage) { Text("关闭") }
                    }
                }
            }
        }

        if (snapshot == null) {
            item(key = "ocr-method") {
                RaisedCard(modifier = Modifier.fillMaxWidth(), motionProfile = CardMotionProfile.Large) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("选择名单", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            InsetPill("完全离线")
                        }
                        Text(
                            if (ocrEnabled) "选择名单照片或表格文件。客户信息只保存在本机。" else "客户信息只保存在本机。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (ocrEnabled) {
                            EditorialButton(
                                label = "从相册选择图片",
                                onClick = chooseImages,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isOcrProcessing && !state.isImportCommitting && imageSlotsRemaining > 0,
                            )
                            OutlinedButton(
                                onClick = launchCamera,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isOcrProcessing && !state.isImportCommitting && imageSlotsRemaining > 0,
                            ) {
                                Text("拍摄名单")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                tabularFilePicker.launch(
                                    arrayOf(
                                        "text/*",
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-excel",
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isOcrProcessing,
                        ) {
                            Text("选择 CSV / Excel 文件")
                        }
                    }
                }
            }
            item(key = "import-privacy") {
                Text("导入前可核对名单，点击导入后才创建客户和名单。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            item(key = "draft-title") {
                RaisedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("导入草稿", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            InsetPill("自动保存")
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(60)
                                onUpdateTitle(title)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("名单名称") },
                            singleLine = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ImportCount("待导入", activeRows.size, Modifier.weight(1f))
                            ImportCount("已跳过", skippedRows.size, Modifier.weight(1f))
                        }
                        Text(
                            "缺项、无效和重复号码自动跳过；$reusedCount 条将关联已有客户。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        EditorialButton(
                            label = if (state.isImportCommitting) "正在保存…" else "导入并开始联系",
                            onClick = onCommitDraft,
                            busy = state.isImportCommitting,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isOcrProcessing && !state.isImportCommitting && activeRows.isNotEmpty(),
                        )
                        if (ocrEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = chooseImages,
                                    modifier = Modifier.weight(1f),
                                    enabled = !state.isOcrProcessing && !state.isImportCommitting && imageSlotsRemaining > 0,
                                ) { Text("继续选图") }
                                OutlinedButton(
                                    onClick = launchCamera,
                                    modifier = Modifier.weight(1f),
                                    enabled = !state.isOcrProcessing && !state.isImportCommitting && imageSlotsRemaining > 0,
                                ) { Text("拍照") }
                            }
                        }
                        OutlinedButton(
                            onClick = { showActiveRows = true; onAddManualRow() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isOcrProcessing && !state.isImportCommitting,
                        ) { Text("手动补一位客户") }
                    }
                }
            }

            if (state.isOcrProcessing) {
                item(key = "ocr-progress") {
                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val progress = state.ocrProgress
                                Text(
                                    if (progress == null) "正在处理导入草稿" else "正在本机识别",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    if (progress == null) state.importMessage ?: "正在整理导入草稿…" else "图片 ${progress.currentImage}/${progress.totalImages}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (ocrEnabled && snapshot.images.isNotEmpty()) {
                item(key = "source-images-heading") {
                    Text("来源图片", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
                }
                items(snapshot.images, key = { "image-${it.id}" }) { image ->
                    val imageRows = preview.byImage[image.id].orEmpty()
                    val mappingAvailable = imageRows.any { (OcrSourceCellCodec.decode(it.sourceCells)?.size ?: 0) >= 2 }
                    SourceImageCard(
                        image = image,
                        rowCount = imageRows.size,
                        fieldMappingAvailable = mappingAvailable,
                        busy = state.isOcrProcessing || state.isImportCommitting,
                        onPreview = { previewImage = image },
                        onRetry = { onRetryImage(image.id) },
                        onMapFields = { fieldMappingImage = image },
                    )
                }
            }

            val tabularFiles = preview.byFile.keys.toList()
            if (tabularFiles.isNotEmpty()) {
                item(key = "source-files-heading") {
                    Text("来源文件", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
                }
                items(tabularFiles, key = { "source-file-$it" }) { fileName ->
                    val fileRows = preview.byFile.getValue(fileName)
                    val mappingAvailable = fileRows.any { (OcrSourceCellCodec.decode(it.sourceCells)?.size ?: 0) >= 2 }
                    SourceFileCard(
                        fileName = fileName,
                        rowCount = fileRows.size,
                        fieldMappingAvailable = mappingAvailable,
                        busy = state.isOcrProcessing || state.isImportCommitting,
                        onMapFields = { fieldMappingFileName = fileName },
                    )
                }
            }

            item(key = "recognized-rows-heading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("导入预览", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    InsetPill("完整行可导入")
                }
            }
            if (snapshot.rows.isEmpty()) {
                item(key = "empty-rows") {
                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("还没有名单行", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (ocrEnabled) "可以重试来源图片，或手动补充客户。" else "可以手动补充客户。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "active-rows-toggle") {
                    RaisedCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${activeRows.size} 条未跳过记录，可批量导入", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "缺项、无效和后续重复号码已跳过。$reusedCount 条将关联已有客户，保留原有资料和联系记录。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            DisclosureButton(showActiveRows, if (showActiveRows) "收起完整记录" else "抽查完整记录") {
                                showActiveRows = !showActiveRows
                            }
                        }
                    }
                }
                if (showActiveRows) {
                    items(activeRows, key = { "row-${it.id}" }) { row ->
                        val currentPhone = PhoneRecognition.comparableDigits(row.phone)
                        val samePhoneCount = preview.phoneCounts[currentPhone] ?: 0
                        val matches = currentPhone?.let(customersByPhone::get).orEmpty()
                        ImportReviewRowCard(
                            row = row,
                            samePhoneCount = samePhoneCount,
                            matchingCustomers = matches,
                            enabled = !state.isOcrProcessing && !state.isImportCommitting,
                            onUpdate = onUpdateRow,
                            onDelete = { onDeleteRow(row.id) },
                        )
                    }
                }
                if (skippedRows.isNotEmpty()) {
                    item(key = "skipped-rows-toggle") {
                        DisclosureButton(
                            showSkippedRows,
                            if (showSkippedRows) "收起已跳过的 ${skippedRows.size} 行" else "查看已跳过的 ${skippedRows.size} 行",
                        ) { showSkippedRows = !showSkippedRows }
                    }
                    if (showSkippedRows) {
                        items(skippedRows, key = { "row-${it.id}" }) { row ->
                            ImportReviewRowCard(
                                row = row,
                                samePhoneCount = 0,
                                matchingCustomers = emptyList(),
                                enabled = !state.isOcrProcessing && !state.isImportCommitting,
                                onUpdate = onUpdateRow,
                                onDelete = { onDeleteRow(row.id) },
                            )
                        }
                    }
                }
            }

            localMessage?.let { message ->
                item(key = "local-message") {
                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { localMessage = null }) { Text("关闭") }
                        }
                    }
                }
            }

            item(key = "draft-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(
                        onClick = { feedback.play(Pulse.Warning); showDiscardConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isOcrProcessing && !state.isImportCommitting,
                    ) { Text(if (snapshot.images.isEmpty()) "删除这份草稿" else "删除这份草稿和图片") }
                }
            }
        }
    }

    previewImage?.let { image ->
        SourceImageDialog(image, onDismiss = { previewImage = null })
    }
    fieldMappingImage?.let { image ->
        val sourceCells = remember(preview, image.id) {
            preview.byImage[image.id].orEmpty().mapNotNull { OcrSourceCellCodec.decode(it.sourceCells) }
        }
        FieldMappingDialog(
            sourceTitle = image.displayName,
            scopeDescription = "只应用到这张表的所有识别行。",
            sourceCells = sourceCells,
            onDismiss = { fieldMappingImage = null },
            onApply = { nameColumn, phoneColumn ->
                fieldMappingImage = null
                onApplyFieldMapping(image.id, nameColumn, phoneColumn)
            },
        )
    }
    fieldMappingFileName?.let { fileName ->
        val sourceCells = remember(preview, fileName) {
            preview.byFile[fileName].orEmpty().mapNotNull { OcrSourceCellCodec.decode(it.sourceCells) }
        }
        FieldMappingDialog(
            sourceTitle = fileName,
            scopeDescription = "只应用到这个文件的所有识别行。",
            sourceCells = sourceCells,
            onDismiss = { fieldMappingFileName = null },
            onApply = { nameColumn, phoneColumn ->
                fieldMappingFileName = null
                onApplyFileFieldMapping(fileName, nameColumn, phoneColumn)
            },
        )
    }
    if (showDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmation = false },
            title = { Text("删除这份导入草稿？") },
            text = {
                Text(if (snapshot?.images.isNullOrEmpty()) "将删除草稿中的名单行，已保存的客户资料不会被改动。"
                    else "将删除草稿和应用内的图片副本，已保存的客户资料不会被改动。")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirmation = false
                    onDiscardDraft()
                }) { Text("删除草稿") }
            },
            dismissButton = { TextButton(onClick = { showDiscardConfirmation = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun ImportCount(label: String, count: Int, modifier: Modifier = Modifier) {
    InsetSurface(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            RollingCount(count, style = CountTypography)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SourceImageCard(
    image: ImportDraftImageEntity,
    rowCount: Int,
    fieldMappingAvailable: Boolean,
    busy: Boolean,
    onPreview: () -> Unit,
    onRetry: () -> Unit,
    onMapFields: () -> Unit,
) {
    RaisedCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("图片 ${image.sortOrder + 1}", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                InsetPill(if (rowCount == 0) "未识别" else "$rowCount 行")
            }
            Text(
                "${image.displayName} · ${image.width} × ${image.height}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onPreview, modifier = Modifier.weight(1f)) { Text("查看原图") }
                OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f), enabled = !busy) { Text("重新识别") }
            }
            if (fieldMappingAvailable) {
                TextButton(onClick = onMapFields, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                    Text("手动选择字段（可选）")
                }
            }
        }
    }
}

@Composable
private fun SourceFileCard(
    fileName: String,
    rowCount: Int,
    fieldMappingAvailable: Boolean,
    busy: Boolean,
    onMapFields: () -> Unit,
) {
    RaisedCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fileName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                InsetPill("$rowCount 行")
            }
            Text("只读取本地文件，内容尚未写入客户资料。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (fieldMappingAvailable) {
                TextButton(onClick = onMapFields, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                    Text("手动选择字段（可选）")
                }
            }
        }
    }
}

@Composable
private fun ImportReviewRowCard(
    row: ImportDraftRowEntity,
    samePhoneCount: Int,
    matchingCustomers: List<CustomerEntity>,
    enabled: Boolean,
    onUpdate: (ImportDraftRowEntity) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(row.id) { mutableStateOf(row.name) }
    var phone by remember(row.id) { mutableStateOf(row.phone) }
    var building by remember(row.id) { mutableStateOf(row.building.orEmpty()) }
    var room by remember(row.id) { mutableStateOf(row.room.orEmpty()) }
    var editingSkipped by remember(row.id) { mutableStateOf(false) }
    fun editedRow() = row.copy(
        name = name,
        phone = phone,
        building = building.trim().ifEmpty { null },
        room = room.trim().ifEmpty { null },
        reviewed = false,
    )
    val hasPendingEdits = name != row.name || phone != row.phone ||
        building.trim() != row.building.orEmpty() || room.trim() != row.room.orEmpty()

    RaisedCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("名单行 ${row.sortOrder + 1}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                row.confidence?.let { InsetPill("识别 ${((it * 100).toInt()).coerceIn(0, 100)}%") }
            }
            row.sourceText.takeIf(String::isNotBlank)?.let {
                Text("原始内容：$it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (row.skipped) {
                val duplicatePhoneSkipped = row.skipReason == ImportSkipReason.DUPLICATE_PHONE
                val skipDescription = when (row.skipReason) {
                    ImportSkipReason.DUPLICATE_PHONE -> "手机号与前面行重复，后续行默认自动跳过。"
                    ImportSkipReason.INCOMPLETE -> "姓名或手机号为空，此行已自动跳过。"
                    ImportSkipReason.INVALID_PHONE -> "手机号格式无效，此行已自动跳过。"
                    else -> "此行已跳过，不会导入。"
                }
                Text(skipDescription, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                OutlinedButton(
                    onClick = {
                        if (row.skipReason == ImportSkipReason.INCOMPLETE || row.skipReason == ImportSkipReason.INVALID_PHONE) {
                            editingSkipped = !editingSkipped
                        } else {
                            onUpdate(
                                row.copy(
                                    skipped = false,
                                    reviewed = false,
                                    duplicateMode = if (duplicatePhoneSkipped) LocalOcrImportMode.CREATE_NEW else null,
                                    duplicateCustomerId = null,
                                    skipReason = null,
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                ) {
                    Text(
                        when {
                            duplicatePhoneSkipped -> "恢复为独立客户"
                            row.skipReason == ImportSkipReason.INCOMPLETE || row.skipReason == ImportSkipReason.INVALID_PHONE ->
                                if (editingSkipped) "收起修改" else "修改此行"
                            else -> "恢复此行"
                        },
                    )
                }
                if (editingSkipped) {
                    Text("补全有效信息后自动恢复此行。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!row.skipped || editingSkipped) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(40)
                        onUpdate(editedRow())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("客户姓名") },
                    singleLine = true,
                    enabled = enabled,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.take(32)
                        val sameNumber = PhoneRecognition.comparableDigits(phone) == PhoneRecognition.comparableDigits(row.phone)
                        onUpdate(
                            editedRow().copy(
                                duplicateMode = if (sameNumber) row.duplicateMode else null,
                                duplicateCustomerId = if (sameNumber) row.duplicateCustomerId else null,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("手机号码") },
                    singleLine = true,
                    enabled = enabled,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = building,
                        onValueChange = {
                            building = it.take(80)
                            onUpdate(editedRow())
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("栋数") },
                        singleLine = true,
                        enabled = enabled,
                    )
                    OutlinedTextField(
                        value = room,
                        onValueChange = {
                            room = it.take(80)
                            onUpdate(editedRow())
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("门牌号") },
                        singleLine = true,
                        enabled = enabled,
                    )
                }
                val valid = name.isNotBlank() && PhoneRecognition.isMainlandMobile(phone)
                InsetPill(
                    when {
                        hasPendingEdits -> "正在保存修改…"
                        row.skipped -> "此行暂未导入"
                        valid -> "姓名和手机号完整，可直接导入"
                        else -> "姓名与有效手机号需补全"
                    },
                )

                if (samePhoneCount > 1) {
                    Text(
                        "草稿中还有相同号码；同一已有客户不能重复加入同一名单，重复行请选独立客户或跳过。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (matchingCustomers.isNotEmpty()) {
                    val automaticMatch = ImportDraftRules.selectExistingCustomer(row, matchingCustomers)
                    Text("将自动关联已有客户并保留原有资料，可按需更改：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    FilterChip(
                        selected = row.duplicateMode == LocalOcrImportMode.CREATE_NEW,
                        onClick = {
                            onUpdate(row.copy(duplicateMode = LocalOcrImportMode.CREATE_NEW, duplicateCustomerId = null))
                        },
                        enabled = enabled && !hasPendingEdits,
                        label = { Text("新建独立客户") },
                    )
                    matchingCustomers.sortedWith(
                        compareBy<CustomerEntity> { it.id != automaticMatch?.id }.thenBy { it.id },
                    ).take(MAX_DUPLICATE_CHOICES).forEach { customer ->
                        FilterChip(
                            selected = row.duplicateMode != LocalOcrImportMode.CREATE_NEW && automaticMatch?.id == customer.id,
                            onClick = {
                                onUpdate(
                                    row.copy(
                                        duplicateMode = LocalOcrImportMode.REUSE_EXISTING,
                                        duplicateCustomerId = customer.id,
                                    ),
                                )
                            },
                            enabled = enabled && !hasPendingEdits,
                            label = { Text("关联 ${customer.name} · ${customer.phone}") },
                        )
                    }
                } else if (samePhoneCount > 1) {
                    Text("这份草稿中也有相同号码。要保留本行，请选为独立客户；否则跳过。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    FilterChip(
                        selected = row.duplicateMode == LocalOcrImportMode.CREATE_NEW,
                        onClick = { onUpdate(row.copy(duplicateMode = LocalOcrImportMode.CREATE_NEW, duplicateCustomerId = null)) },
                        enabled = enabled && !hasPendingEdits,
                        label = { Text("保留为独立客户") },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!row.skipped) {
                        TextButton(
                            onClick = {
                                onUpdate(
                                    row.copy(
                                        name = name,
                                        phone = phone,
                                        skipped = true,
                                        reviewed = false,
                                        duplicateMode = null,
                                        duplicateCustomerId = null,
                                        skipReason = ImportSkipReason.MANUAL,
                                    ),
                                )
                            },
                            enabled = enabled && !hasPendingEdits,
                        ) { Text("跳过此行") }
                    }
                    TextButton(onClick = onDelete, enabled = enabled) { Text("删除") }
                }
            }
        }
    }
}

@Composable
private fun SourceImageDialog(image: ImportDraftImageEntity, onDismiss: () -> Unit) {
    var bitmap by remember(image.localPath) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(image.localPath) { mutableStateOf(false) }
    LaunchedEffect(image.localPath) {
        val preview = withContext(Dispatchers.IO) { decodePreviewBitmap(image.localPath) }
        bitmap = preview
        failed = preview == null
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = G2CornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("来源图片", style = MaterialTheme.typography.titleLarge)
                Text(image.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val preview = bitmap
                when {
                    preview != null -> Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "名单来源图片",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp)
                            .aspectRatio(preview.width.toFloat() / preview.height.toFloat()),
                        contentScale = ContentScale.Fit,
                    )
                    failed -> Text("本机草稿图片已无法读取。", color = MaterialTheme.colorScheme.error)
                    else -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("关闭") }
            }
        }
    }
}

@Composable
private fun FieldMappingDialog(
    sourceTitle: String,
    scopeDescription: String,
    sourceCells: List<List<String>>,
    onDismiss: () -> Unit,
    onApply: (nameColumn: Int, phoneColumn: Int) -> Unit,
) {
    val columnCount = sourceCells.maxOfOrNull { it.size } ?: 0
    val samples = remember(sourceCells) {
        (0 until columnCount).map { column ->
            sourceCells.asSequence().mapNotNull { it.getOrNull(column)?.trim()?.takeIf(String::isNotBlank) }
                .distinct().take(3).toList()
        }
    }
    val suggestedPhoneColumn = samples.indexOfFirst { values ->
        values.any { PhoneRecognition.candidates(it).isNotEmpty() }
    }.takeIf { it >= 0 }
    val defaultPhoneColumn = suggestedPhoneColumn ?: if (columnCount > 1) 1 else 0
    val defaultNameColumn = (0 until columnCount).firstOrNull { it != defaultPhoneColumn } ?: 0
    var nameColumn by remember(sourceTitle, columnCount) { mutableIntStateOf(defaultNameColumn) }
    var phoneColumn by remember(sourceTitle, columnCount) { mutableIntStateOf(defaultPhoneColumn) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("手动指定字段") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("$sourceTitle · $scopeDescription")
                Text(
                    "识别正确时直接关闭，继续向下核对即可。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("姓名列", style = MaterialTheme.typography.titleSmall)
                samples.forEachIndexed { index, values ->
                    FieldColumnChoice(
                        column = index,
                        samples = values,
                        selected = nameColumn == index,
                        onSelect = { nameColumn = index },
                    )
                }
                Text("手机号列", style = MaterialTheme.typography.titleSmall)
                samples.forEachIndexed { index, values ->
                    FieldColumnChoice(
                        column = index,
                        samples = values,
                        selected = phoneColumn == index,
                        onSelect = { phoneColumn = index },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(nameColumn, phoneColumn) }, enabled = columnCount >= 2 && nameColumn != phoneColumn) {
                Text("应用到本表")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun FieldColumnChoice(
    column: Int,
    samples: List<String>,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val sampleLabel = if (samples.isEmpty()) "" else samples.joinToString("、", prefix = " · ")
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(
            text = "第${column + 1}列$sampleLabel",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun decodePreviewBitmap(path: String): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_PREVIEW_DIMENSION ||
                bounds.outHeight / sampleSize > MAX_PREVIEW_DIMENSION
            ) {
                sampleSize *= 2
            }
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        }
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
}

private object LocalOcrImportMode {
    const val CREATE_NEW = "CREATE_NEW"
    const val REUSE_EXISTING = "REUSE_EXISTING"
}

private const val MAX_DUPLICATE_CHOICES = 4
private const val MAX_PREVIEW_DIMENSION = 1600
