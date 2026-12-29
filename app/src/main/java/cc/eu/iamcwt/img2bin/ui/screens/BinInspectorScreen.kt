package cc.eu.iamcwt.img2bin.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import cc.eu.iamcwt.img2bin.core.HexFormatter
import cc.eu.iamcwt.img2bin.data.ShareHelper
import cc.eu.iamcwt.img2bin.ui.components.CheckerboardPreview
import cc.eu.iamcwt.img2bin.ui.components.HexInspectorSheet
import cc.eu.iamcwt.img2bin.viewmodel.InspectorViewModel
import kotlinx.coroutines.launch

@Composable
fun BinInspectorScreen(
    viewModel: InspectorViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fitToView by remember { mutableStateOf(true) }
    var showHexSheet by remember { mutableStateOf(false) }
    var pendingPngBytes by remember { mutableStateOf<ByteArray?>(null) }

    val openBinLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.loadBin(uri)
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        val bytes = pendingPngBytes
        pendingPngBytes = null
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("无法写入 PNG")
            }.onSuccess { viewModel.setStatus("已导出 PNG 文件") }
                .onFailure { viewModel.setError(it.message ?: "导出 PNG 失败") }
        }
    }

    val parsed = state.result
    if (showHexSheet && parsed?.header != null) {
        HexInspectorSheet(
            header = parsed.header,
            rawBytes = parsed.rawBytes,
            onDismiss = { showHexSheet = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = ".bin 反向预览与校验",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "读取任意 .bin 文件，自动校验 8 字节头部（Magic=256、宽高）与 BGRA 像素长度，并还原为可视图像或导出 PNG。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
                Button(
                    onClick = { openBinLauncher.launch(arrayOf("*/*")) },
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (parsed == null) "选择 .bin 文件" else "选择其他 .bin 文件")
                }
            }
        }

        if (parsed != null) {
            val isValid = parsed.ok
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isValid) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (isValid) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                        contentDescription = null,
                        tint = if (isValid) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.fileName ?: "file.bin"} · ${if (isValid) "校验通过" else "校验未通过"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isValid) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isValid && parsed.header != null) {
                                "${parsed.header.width}×${parsed.header.height} px · ${
                                    HexFormatter.formatBytes(parsed.header.totalBytes.toLong())
                                } · 符合 lite-image2bin 格式"
                            } else {
                                parsed.error ?: "未知错误"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isValid) {
                                MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                            },
                        )
                    }
                }
            }

            if (isValid && state.decodedBitmap != null) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "还原预览",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalIconButton(onClick = { fitToView = !fitToView }) {
                                    Icon(
                                        imageVector = if (fitToView) Icons.Rounded.ZoomIn else Icons.Rounded.FitScreen,
                                        contentDescription = "切换缩放",
                                    )
                                }
                                FilledTonalIconButton(onClick = { showHexSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DataObject,
                                        contentDescription = "查看 Hex Dump",
                                    )
                                }
                            }
                        }

                        CheckerboardPreview(
                            bitmap = state.decodedBitmap!!,
                            fitToView = fitToView,
                            canDragCrop = false,
                            cropOffsetX = 0f,
                            cropOffsetY = 0f,
                            onDragCropOffset = { _, _ -> },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val exported = viewModel.exportPngBytes() ?: return@launch
                                        pendingPngBytes = exported.second
                                        savePngLauncher.launch(exported.first)
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("导出 PNG")
                            }
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        val exported = viewModel.exportPngBytes() ?: return@launch
                                        ShareHelper.shareBytes(
                                            context = context,
                                            bytes = exported.second,
                                            fileName = exported.first,
                                            mimeType = "image/png",
                                            chooserTitle = "分享还原的 PNG",
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "分享 PNG", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else if (parsed.header != null) {
                FilledTonalButton(
                    onClick = { showHexSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.DataObject, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("查看已解析的头部字节")
                }
            }
        }
    }
}
