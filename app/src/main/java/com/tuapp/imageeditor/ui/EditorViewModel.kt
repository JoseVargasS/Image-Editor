package com.tuapp.imageeditor.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tuapp.imageeditor.data.ImageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ImageRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun loadImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
            runCatching { repository.loadBitmap(uri) }
                .onSuccess { bitmap ->
                    _uiState.update {
                        it.copy(image = bitmap, ocrText = null, isProcessing = false)
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isProcessing = false, errorMessage = e.message ?: "No se pudo abrir la imagen")
                    }
                }
        }
    }

    fun eraseObject(mask: Bitmap) = process { repository.eraseObject(it, mask) }

    fun upscaleImage() = process { repository.upscaleImage(it) }

    fun enhance() = process { repository.enhance(it) }

    fun recognizeText() {
        val image = _uiState.value.image ?: return
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
            runCatching { repository.recognizeText(image) }
                .onSuccess { text ->
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            ocrText = text.trim().ifBlank { "No se encontró texto en la imagen" }
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isProcessing = false, errorMessage = e.message ?: "No se pudo reconocer el texto")
                    }
                }
        }
    }

    private fun process(operation: suspend (Bitmap) -> Bitmap) {
        val image = _uiState.value.image ?: return
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
            runCatching { operation(image) }
                .onSuccess { result ->
                    _uiState.update { it.copy(image = result, isProcessing = false) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isProcessing = false, errorMessage = e.message ?: "La operación falló")
                    }
                }
        }
    }

    fun clearOcr() {
        _uiState.update { it.copy(ocrText = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    data class UiState(
        val image: Bitmap? = null,
        val ocrText: String? = null,
        val isProcessing: Boolean = false,
        val errorMessage: String? = null
    )
}
