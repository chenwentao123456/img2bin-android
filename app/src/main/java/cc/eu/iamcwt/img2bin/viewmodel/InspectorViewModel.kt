package cc.eu.iamcwt.img2bin.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cc.eu.iamcwt.img2bin.core.BinCodec
import cc.eu.iamcwt.img2bin.core.BitmapProcessor
import cc.eu.iamcwt.img2bin.core.ParsedBinResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class InspectorUiState(
    val fileName: String? = null,
    val result: ParsedBinResult? = null,
    val decodedBitmap: Bitmap? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class InspectorViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(InspectorUiState())
    val uiState: StateFlow<InspectorUiState> = _uiState.asStateFlow()

    fun loadBin(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            val ctx = getApplication<Application>()
            runCatching {
                withContext(Dispatchers.IO) {
                    val name = BitmapProcessor.queryDisplayName(ctx, uri)
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取所选 .bin 文件")
                    val parsed = BinCodec.parseBin(bytes)
                    val bitmap = if (parsed.ok && parsed.header != null && parsed.argbPixels != null) {
                        BitmapProcessor.argbPixelsToBitmap(
                            parsed.argbPixels,
                            parsed.header.width,
                            parsed.header.height,
                        )
                    } else {
                        null
                    }
                    Triple(name, parsed, bitmap)
                }
            }.onSuccess { (name, parsed, bitmap) ->
                _uiState.update {
                    it.copy(
                        fileName = name,
                        result = parsed,
                        decodedBitmap = bitmap,
                        isBusy = false,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "读取 .bin 文件失败",
                    )
                }
            }
        }
    }

    suspend fun exportPngBytes(): Pair<String, ByteArray>? = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val bitmap = state.decodedBitmap ?: return@withContext null
        val outName = (state.fileName ?: "preview.bin").replace(Regex("\\.bin$", RegexOption.IGNORE_CASE), "") + ".png"
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
        outName to baos.toByteArray()
    }

    fun setStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun setError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
