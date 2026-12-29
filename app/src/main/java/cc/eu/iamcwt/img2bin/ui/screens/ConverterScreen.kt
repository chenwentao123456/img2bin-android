package cc.eu.iamcwt.img2bin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.eu.iamcwt.img2bin.core.Anchor9
import cc.eu.iamcwt.img2bin.core.ConversionConfig
import cc.eu.iamcwt.img2bin.core.FitMode
import cc.eu.iamcwt.img2bin.core.HexFormatter
import cc.eu.iamcwt.img2bin.core.ImageQueueItem
import cc.eu.iamcwt.img2bin.core.SizeMode
import cc.eu.iamcwt.img2bin.data.ShareHelper
import cc.eu.iamcwt.img2bin.ui.components.CheckerboardPreview
import cc.eu.iamcwt.img2bin.ui.components.HexInspectorSheet
import cc.eu.iamcwt.img2bin.ui.components.RotationControls
import cc.eu.iamcwt.img2bin.viewmodel.ConverterViewModel
import kotlinx.coroutines.launch

@Composable
fun ConverterScreen(
    viewModel: ConverterViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fitToView by remember { mutableStateOf(true) }
    var activeControlTab by remember { mutableIntStateOf(0) } // 0: 旋转/翻转, 1: 尺寸/裁切
    var showHexSheet by remember { mutableStateOf(false) }
    var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addImages(uris)
    }

    val saveBinLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("无法写入文件")
            }.onSuccess { viewModel.setStatus("已保存 .bin 文件") }
                .onFailure { viewModel.setError(it.message ?: "保存失败") }
        }
    }

    val saveZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("无法写入 ZIP")
            }.onSuccess { viewModel.setStatus("已保存批量 ZIP 包") }
                .onFailure { viewModel.setError(it.message ?: "保存 ZIP 失败") }
        }
    }

    if (showHexSheet && state.previewHeader != null) {
        HexInspectorSheet(
            header = state.previewHeader!!,
            rawBytes = state.previewBinBytes,
            onDismiss = { showHexSheet = false },
        )
    }

    AnimatedContent(
        targetState = state.items.isEmpty(),
        label = "converter_empty_switch",
        modifier = modifier.fillMaxSize(),
    ) { isEmpty ->
        if (isEmpty) {
            EmptyConverterState(
                isBusy = state.isBusy,
                onPickImages = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            )
        } else {
            val selected = state.selectedItem ?: return@AnimatedContent
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Queue strip
                QueueStrip(
                    items = state.items,
                    selectedId = selected.id,
                    onSelect = viewModel::selectItem,
                    onRemove = viewModel::removeItem,
                    onAdd = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onClear = viewModel::clearAll,
                )

                // Preview Card
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.outputName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val header = state.previewHeader
                                if (header != null) {
                                    Text(
                                        text = "${header.width}×${header.height} px · ${
                                            HexFormatter.formatBytes(header.totalBytes.toLong())
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalIconButton(
                                    onClick = { fitToView = !fitToView },
                                ) {
                                    Icon(
                                        imageVector = if (fitToView) Icons.Rounded.ZoomIn else Icons.Rounded.FitScreen,
                                        contentDescription = if (fitToView) "切换到 1:1 像素" else "切换到适应视图",
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { showHexSheet = true },
                                    enabled = state.previewHeader != null,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DataObject,
                                        contentDescription = "查看 Header 与 Hex",
                                    )
                                }
                            }
                        }

                        val canDragCrop = state.config.mode != SizeMode.ORIGINAL &&
                            state.config.fitMode == FitMode.COVER
                        state.previewBitmap?.let { bitmap ->
                            CheckerboardPreview(
                                bitmap = bitmap,
                                fitToView = fitToView,
                                canDragCrop = canDragCrop,
                                cropOffsetX = selected.transform.cropOffsetX,
                                cropOffsetY = selected.transform.cropOffsetY,
                                onDragCropOffset = viewModel::updateCropOffset,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } ?: Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }

                        AnimatedVisibility(visible = canDragCrop) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "在预览图上单指拖拽可微调裁切位置",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (selected.transform.hasCustomOffset) {
                                    TextButton(onClick = viewModel::resetCurrentCropOffset) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("重置")
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls Card (Rotation/Flip vs Size/Crop)
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = activeControlTab == 0,
                                onClick = { activeControlTab = 0 },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.RotateRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            ) {
                                Text("旋转与翻转")
                            }
                            SegmentedButton(
                                selected = activeControlTab == 1,
                                onClick = { activeControlTab = 1 },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = {
                                    Icon(
                                        Icons.Rounded.Crop,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            ) {
                                Text("尺寸与裁切")
                            }
                        }

                        if (activeControlTab == 0) {
                            RotationControls(
                                transform = selected.transform,
                                onRotateLeft90 = { viewModel.rotateQuarterTurns(-1) },
                                onRotateRight90 = { viewModel.rotateQuarterTurns(1) },
                                onFlipHorizontal = viewModel::toggleFlipHorizontal,
                                onFlipVertical = viewModel::toggleFlipVertical,
                                onFineAngleChange = viewModel::updateFineAngle,
                                onResetRotation = viewModel::resetCurrentRotation,
                            )
                        } else {
                            SizeAndCropControls(
                                config = state.config,
                                hasCustomOffset = selected.transform.hasCustomOffset,
                                onModeChange = viewModel::updateSizeMode,
                                onWidthChange = viewModel::updateWidth,
                                onHeightChange = viewModel::updateHeight,
                                onSwapDimensions = viewModel::swapTargetDimensions,
                                onToggleLockAspect = viewModel::toggleLockAspect,
                                onFitModeChange = viewModel::updateFitMode,
                                onAnchorChange = viewModel::updateAnchor,
                                onPadColorChange = viewModel::updatePadColor,
                                onResetAllOffsets = viewModel::resetAllCropOffsets,
                            )
                        }
                    }
                }

                // Primary Export Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val exported = viewModel.exportSelectedBin() ?: return@launch
                                pendingSaveBytes = exported.second
                                saveBinLauncher.launch(exported.first)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("保存 .bin")
                    }

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                val exported = viewModel.exportSelectedBin() ?: return@launch
                                ShareHelper.shareBytes(
                                    context = context,
                                    bytes = exported.second,
                                    fileName = exported.first,
                                    mimeType = "application/octet-stream",
                                    chooserTitle = "分享 .bin 文件",
                                )
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "分享", modifier = Modifier.size(18.dp))
                    }

                    if (state.items.size > 1) {
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val exported = viewModel.exportAllAsZip() ?: return@launch
                                    pendingSaveBytes = exported.second
                                    saveZipLauncher.launch(exported.first)
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ZIP (${state.items.size})", maxLines = 1)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun EmptyConverterState(
    isBusy: Boolean,
    onPickImages: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "图片转 BGRA .bin",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "支持多图批量转换、90°/任意角度旋转与翻转、336×480 预设、自由裁切以及 .bin 反向校验，全程本地离线处理。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onPickImages,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("选择图片（支持多选）")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "二进制格式（lite-image2bin.js）",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = """
                        0..3   Uint32 LE   Magic = 256 (0x00000100)
                        4..7   Uint32 LE   (W << 0) + (H << 16)
                        8..    Uint8[]     BGRA (4 B/px, 行优先)
                    """.trimIndent(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QueueStrip(
    items: List<ImageQueueItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items, key = { it.id }) { item ->
                val active = item.id == selectedId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(item.id) }
                        .border(
                            width = if (active) 2.dp else 1.dp,
                            color = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = RoundedCornerShape(16.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column {
                            Text(
                                text = item.name.take(14),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append("${item.srcWidth}×${item.srcHeight}")
                                    if (item.transform.hasRotationOrFlip) append(" · 旋")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onRemove(item.id) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "移除",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
        FilledTonalIconButton(onClick = onAdd) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "继续添加图片")
        }
        IconButton(onClick = onClear) {
            Icon(
                Icons.Rounded.DeleteSweep,
                contentDescription = "清空队列",
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SizeAndCropControls(
    config: ConversionConfig,
    hasCustomOffset: Boolean,
    onModeChange: (SizeMode) -> Unit,
    onWidthChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onSwapDimensions: () -> Unit,
    onToggleLockAspect: () -> Unit,
    onFitModeChange: (FitMode) -> Unit,
    onAnchorChange: (Anchor9) -> Unit,
    onPadColorChange: (Int?) -> Unit,
    onResetAllOffsets: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("输出尺寸", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = config.mode == SizeMode.ORIGINAL,
                onClick = { onModeChange(SizeMode.ORIGINAL) },
                label = { Text("原始") },
            )
            FilterChip(
                selected = config.mode == SizeMode.PRESET_336X480,
                onClick = { onModeChange(SizeMode.PRESET_336X480) },
                label = {
                    Text(
                        if (config.mode == SizeMode.PRESET_336X480 && config.width == 480 && config.height == 336) {
                            "480×336"
                        } else {
                            "336×480"
                        },
                    )
                },
            )
            FilterChip(
                selected = config.mode == SizeMode.CUSTOM,
                onClick = { onModeChange(SizeMode.CUSTOM) },
                label = { Text("自定义") },
            )
        }

        AnimatedVisibility(visible = config.mode != SizeMode.ORIGINAL) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = config.width.toString(),
                        onValueChange = onWidthChange,
                        label = { Text("宽度") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(onClick = onSwapDimensions) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "交换宽高")
                    }
                    OutlinedTextField(
                        value = config.height.toString(),
                        onValueChange = onHeightChange,
                        label = { Text("高度") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (config.mode == SizeMode.CUSTOM) {
                    FilterChip(
                        selected = config.lockAspect,
                        onClick = onToggleLockAspect,
                        label = { Text(if (config.lockAspect) "已锁定宽高比" else "自由调整宽高") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (config.lockAspect) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }

                Text("裁切与缩放", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        FitMode.COVER to "裁切",
                        FitMode.CONTAIN to "缩放",
                        FitMode.STRETCH to "拉伸",
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = config.fitMode == mode,
                            onClick = { onFitModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                        ) {
                            Text(label)
                        }
                    }
                }

                if (config.fitMode == FitMode.COVER || config.fitMode == FitMode.CONTAIN) {
                    Text(
                        text = if (config.fitMode == FitMode.COVER) "九宫格对齐（全局默认）" else "内容对齐位置",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AnchorGridPicker(
                        selected = config.anchor,
                        onSelect = onAnchorChange,
                    )
                }

                if (config.fitMode == FitMode.COVER && hasCustomOffset) {
                    OutlinedButton(
                        onClick = onResetAllOffsets,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("全部恢复为当前九宫格对齐")
                    }
                }

                if (config.fitMode == FitMode.CONTAIN) {
                    Text(
                        text = "留边填充底色",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val presets = listOf(
                        null to "透明",
                        Color.Black.toArgb() to "黑色",
                        Color.White.toArgb() to "白色",
                        Color(0xFF1F2328).toArgb() to "深灰",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { (colorInt, label) ->
                            FilterChip(
                                selected = config.padColorArgb == colorInt,
                                onClick = { onPadColorChange(colorInt) },
                                label = { Text(label) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(colorInt?.let { Color(it) } ?: Color.Transparent)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnchorGridPicker(
    selected: Anchor9,
    onSelect: (Anchor9) -> Unit,
) {
    val rows = Anchor9.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { anchor ->
                    val active = anchor == selected
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(anchor) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = anchor.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
