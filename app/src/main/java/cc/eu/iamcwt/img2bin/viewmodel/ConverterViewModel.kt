package cc.eu.iamcwt.img2bin.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.eu.iamcwt.img2bin.core.Anchor9
import cc.eu.iamcwt.img2bin.core.BinCodec
import cc.eu.iamcwt.img2bin.core.BinHeaderInfo
import cc.eu.iamcwt.img2bin.core.BitmapProcessor
import cc.eu.iamcwt.img2bin.core.ConversionConfig
import cc.eu.iamcwt.img2bin.core.FitMode
import cc.eu.iamcwt.img2bin.core.ImageQueueItem
import cc.eu.iamcwt.img2bin.core.ImageTransformMath
import cc.eu.iamcwt.img2bin.core.ImageTransformState
import cc.eu.iamcwt.img2bin.core.SizeMode
import cc.eu.iamcwt.img2bin.core.ZipExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ConverterUiState(
    val items: List<ImageQueueItem> = emptyList(),
    val selectedId: String? = null,
    val config: ConversionConfig = ConversionConfig(),
    val previewBitmap: Bitmap? = null,
    val previewHeader: BinHeaderInfo? = null,
    val previewBinBytes: ByteArray? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val selectedItem: ImageQueueItem?
        get() = items.firstOrNull { it.id == selectedId } ?: items.firstOrNull()
}

class ConverterViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ConverterUiState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    private val sourceCache = mutableMapOf<String, Bitmap>()

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val ctx = getApplication<Application>()
            val added = mutableListOf<ImageQueueItem>()
            val failed = mutableListOf<String>()

            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    runCatching {
                        val name = BitmapProcessor.queryDisplayName(ctx, uri)
                        val bitmap = BitmapProcessor.decodeBitmap(ctx, uri)
                        val id = UUID.randomUUID().toString()
                        sourceCache[id] = bitmap
                        ImageQueueItem(
                            id = id,
                            uri = uri,
                            name = name,
                            outputName = BinCodec.replaceExtensionWithBin(name),
                            srcWidth = bitmap.width,
                            srcHeight = bitmap.height,
                        )
                    }.onSuccess { added.add(it) }
                        .onFailure { failed.add(uri.lastPathSegment ?: "unknown") }
                }
            }

            _uiState.update { state ->
                val newItems = state.items + added
                val newSelectedId = state.selectedId ?: added.firstOrNull()?.id
                state.copy(
                    items = newItems,
                    selectedId = newSelectedId,
                    isBusy = false,
                    errorMessage = if (failed.isNotEmpty()) {
                        "有 ${failed.size} 张图片无法解码"
                    } else {
                        null
                    },
                    statusMessage = if (added.isNotEmpty()) "已添加 ${added.size} 张图片" else null,
                )
            }
            refreshPreview()
        }
    }

    fun selectItem(id: String) {
        if (_uiState.value.selectedId == id) return
        _uiState.update { it.copy(selectedId = id, errorMessage = null) }
        refreshPreview()
    }

    fun removeItem(id: String) {
        sourceCache.remove(id)?.recycle()
        _uiState.update { state ->
            val nextItems = state.items.filterNot { it.id == id }
            val nextSelected = if (state.selectedId == id) {
                nextItems.firstOrNull()?.id
            } else {
                state.selectedId
            }
            state.copy(
                items = nextItems,
                selectedId = nextSelected,
                previewBitmap = if (nextItems.isEmpty()) null else state.previewBitmap,
                previewHeader = if (nextItems.isEmpty()) null else state.previewHeader,
                previewBinBytes = if (nextItems.isEmpty()) null else state.previewBinBytes,
            )
        }
        refreshPreview()
    }

    fun clearAll() {
        sourceCache.values.forEach { it.recycle() }
        sourceCache.clear()
        _uiState.update {
            ConverterUiState(config = it.config)
        }
    }

    fun updateSizeMode(mode: SizeMode) {
        _uiState.update { state ->
            val nextConfig = when (mode) {
                SizeMode.ORIGINAL -> state.config.copy(mode = mode)
                SizeMode.PRESET_336X480 -> state.config.copy(mode = mode, width = 336, height = 480)
                SizeMode.CUSTOM -> {
                    val cur = state.selectedItem
                    state.config.copy(
                        mode = mode,
                        width = if (state.config.width > 0) state.config.width else (cur?.srcWidth ?: 336),
                        height = if (state.config.height > 0) state.config.height else (cur?.srcHeight ?: 480),
                    )
                }
            }
            state.copy(config = nextConfig)
        }
        refreshPreview()
    }

    fun swapTargetDimensions() {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    width = state.config.height.coerceAtLeast(1),
                    height = state.config.width.coerceAtLeast(1),
                ),
            )
        }
        refreshPreview()
    }

    fun updateWidth(raw: String) {
        val value = raw.toIntOrNull()?.coerceIn(1, BinCodec.MAX_DIMENSION) ?: return
        _uiState.update { state ->
            val cur = state.selectedItem
            val nextHeight = if (state.config.lockAspect && cur != null && cur.srcWidth > 0) {
                val (rw, rh) = ImageTransformMath.roundedRotatedSize(
                    cur.srcWidth,
                    cur.srcHeight,
                    cur.transform.totalAngleDeg,
                )
                ((value.toFloat() * rh) / rw).toInt().coerceIn(1, BinCodec.MAX_DIMENSION)
            } else {
                state.config.height
            }
            state.copy(config = state.config.copy(mode = SizeMode.CUSTOM, width = value, height = nextHeight))
        }
        refreshPreview()
    }

    fun updateHeight(raw: String) {
        val value = raw.toIntOrNull()?.coerceIn(1, BinCodec.MAX_DIMENSION) ?: return
        _uiState.update { state ->
            val cur = state.selectedItem
            val nextWidth = if (state.config.lockAspect && cur != null && cur.srcHeight > 0) {
                val (rw, rh) = ImageTransformMath.roundedRotatedSize(
                    cur.srcWidth,
                    cur.srcHeight,
                    cur.transform.totalAngleDeg,
                )
                ((value.toFloat() * rw) / rh).toInt().coerceIn(1, BinCodec.MAX_DIMENSION)
            } else {
                state.config.width
            }
            state.copy(config = state.config.copy(mode = SizeMode.CUSTOM, width = nextWidth, height = value))
        }
        refreshPreview()
    }

    fun toggleLockAspect() {
        _uiState.update { it.copy(config = it.config.copy(lockAspect = !it.config.lockAspect)) }
    }

    fun updateFitMode(fitMode: FitMode) {
        _uiState.update { it.copy(config = it.config.copy(fitMode = fitMode)) }
        refreshPreview()
    }

    fun updateAnchor(anchor: Anchor9) {
        _uiState.update { it.copy(config = it.config.copy(anchor = anchor)) }
        refreshPreview()
    }

    fun updatePadColor(argb: Int?) {
        _uiState.update { it.copy(config = it.config.copy(padColorArgb = argb)) }
        refreshPreview()
    }

    // --- Rotation & Flip ---
    fun rotateQuarterTurns(delta: Int) {
        updateSelectedTransform { t ->
            val next = ((t.rotationQuarterTurns + delta) % 4 + 4) % 4
            t.copy(rotationQuarterTurns = next)
        }
    }

    fun updateFineAngle(angleDeg: Float) {
        updateSelectedTransform { t ->
            t.copy(fineAngleDeg = angleDeg.coerceIn(-45f, 45f))
        }
    }

    fun toggleFlipHorizontal() {
        updateSelectedTransform { t -> t.copy(flipHorizontal = !t.flipHorizontal) }
    }

    fun toggleFlipVertical() {
        updateSelectedTransform { t -> t.copy(flipVertical = !t.flipVertical) }
    }

    fun resetCurrentRotation() {
        updateSelectedTransform { it.resetRotation() }
    }

    fun updateCropOffset(offsetX: Float, offsetY: Float) {
        updateSelectedTransform { t ->
            t.copy(
                cropOffsetX = offsetX.coerceIn(-1f, 1f),
                cropOffsetY = offsetY.coerceIn(-1f, 1f),
                hasCustomOffset = true,
            )
        }
    }

    fun resetCurrentCropOffset() {
        updateSelectedTransform { it.resetCropOffset() }
    }

    fun resetAllCropOffsets() {
        _uiState.update { state ->
            state.copy(items = state.items.map { it.copy(transform = it.transform.resetCropOffset()) })
        }
        refreshPreview()
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun setStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun setError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    suspend fun exportSelectedBin(): Pair<String, ByteArray>? = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val item = state.selectedItem ?: return@withContext null
        val src = sourceCache[item.id] ?: return@withContext null
        val rendered = BitmapProcessor.renderOutputBitmap(src, item.transform, state.config)
        val bytes = BitmapProcessor.bitmapToBin(rendered)
        rendered.recycle()
        item.outputName to bytes
    }

    suspend fun exportAllAsZip(): Pair<String, ByteArray>? = withContext(Dispatchers.IO) {
        val state = _uiState.value
        if (state.items.isEmpty()) return@withContext null
        val entries = mutableListOf<Pair<String, ByteArray>>()
        for (item in state.items) {
            val src = sourceCache[item.id] ?: continue
            val rendered = BitmapProcessor.renderOutputBitmap(src, item.transform, state.config)
            val bytes = BitmapProcessor.bitmapToBin(rendered)
            rendered.recycle()
            entries.add(item.outputName to bytes)
        }
        if (entries.isEmpty()) return@withContext null
        "img2bin-${entries.size}.zip" to ZipExporter.createZip(entries)
    }

    private fun updateSelectedTransform(block: (ImageTransformState) -> ImageTransformState) {
        _uiState.update { state ->
            val targetId = state.selectedItem?.id ?: return@update state
            state.copy(
                items = state.items.map { item ->
                    if (item.id == targetId) item.copy(transform = block(item.transform)) else item
                },
            )
        }
        refreshPreview()
    }

    private fun refreshPreview() {
        val state = _uiState.value
        val item = state.selectedItem ?: return
        val src = sourceCache[item.id] ?: return
        val config = state.config

        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    val bitmap = BitmapProcessor.renderOutputBitmap(src, item.transform, config)
                    val binBytes = BitmapProcessor.bitmapToBin(bitmap)
                    val header = BinCodec.buildHeaderInfo(bitmap.width, bitmap.height, binBytes.size)
                    Triple(bitmap, header, binBytes)
                }
            }.onSuccess { (bitmap, header, binBytes) ->
                _uiState.update { current ->
                    current.copy(
                        previewBitmap = bitmap,
                        previewHeader = header,
                        previewBinBytes = binBytes,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "渲染预览失败") }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sourceCache.values.forEach { it.recycle() }
        sourceCache.clear()
    }
}
