package cc.eu.iamcwt.img2bin.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import cc.eu.iamcwt.img2bin.core.BinHeaderInfo
import cc.eu.iamcwt.img2bin.core.HexByteRole
import cc.eu.iamcwt.img2bin.core.HexFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HexInspectorSheet(
    header: BinHeaderInfo,
    rawBytes: ByteArray?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val hexItems = remember(rawBytes) {
        rawBytes?.let { HexFormatter.formatHexDump(it, 32) }.orEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "文件头与 Hex 检视",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${HexFormatter.formatBytes(header.totalBytes.toLong())} (${header.totalBytes} B)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hexItems.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(hexItems.joinToString(" ") { it.hex }))
                            copied = true
                        },
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "已复制" else "复制 Hex")
                    }
                }
            }

            // Metadata grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderStatCard(
                        label = "Magic (0..3)",
                        value = "${header.magic} (${HexFormatter.formatHex32(header.magic)})",
                        modifier = Modifier.weight(1f),
                    )
                    HeaderStatCard(
                        label = "Size Word (4..7)",
                        value = HexFormatter.formatHex32(header.sizeWord),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeaderStatCard(
                        label = "输出分辨率",
                        value = "${header.width} × ${header.height}",
                        modifier = Modifier.weight(1f),
                    )
                    HeaderStatCard(
                        label = "结构拆分",
                        value = "8 B + ${HexFormatter.formatBytes(header.pixelBytes.toLong())}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (hexItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "前 ${hexItems.size} 字节（8B Header + 首批 BGRA 像素）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hexItems.forEach { item ->
                                val (bg, fg) = roleColors(item.role)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                ) {
                                    Text(
                                        text = item.hex,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            HexByteRole.entries.forEach { role ->
                                val (_, fg) = roleColors(role)
                                Text(
                                    text = "● ${role.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun HeaderStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun roleColors(role: HexByteRole): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    return when (role) {
        HexByteRole.MAGIC -> cs.primaryContainer to cs.onPrimaryContainer
        HexByteRole.SIZE -> cs.secondaryContainer to cs.onSecondaryContainer
        HexByteRole.B -> cs.primary.copy(alpha = 0.14f) to cs.primary
        HexByteRole.G -> cs.tertiary.copy(alpha = 0.18f) to cs.tertiary
        HexByteRole.R -> cs.error.copy(alpha = 0.14f) to cs.error
        HexByteRole.A -> cs.surfaceContainerHighest to cs.onSurfaceVariant
    }
}
