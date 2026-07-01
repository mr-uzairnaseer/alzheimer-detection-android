package com.uzairnaseer.alzheimer.ui.screens.upload

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uzairnaseer.alzheimer.domain.classifier.AlzheimerClassifier
import com.uzairnaseer.alzheimer.domain.classifier.toStorageString
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UploadViewModel @Inject constructor(
    private val classifier: AlzheimerClassifier,
    private val predictionDao: com.uzairnaseer.alzheimer.data.local.PredictionDao
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun uploadImage(context: Context, uri: Uri, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val bitmap = getBitmapFromUri(context, uri)
                if (bitmap == null) {
                    _error.value = "Could not load image"
                    return@launch
                }

                // Run Local Inference
                val result = classifier.classify(bitmap)

                if (!result.isValidInput) {
                    _error.value = result.rejectionReason
                        ?: "Please upload a brain MRI scan, not a regular photo."
                    return@launch
                }
                
                // Save to Local DB
                val entity = com.uzairnaseer.alzheimer.data.local.PredictionEntity(
                    predictedClass = result.label,
                    confidence = result.score.toDouble(),
                    classProbabilities = result.allScores.toStorageString()
                )
                val id = predictionDao.insertPrediction(entity)
                
                onSuccess(id.toString())
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun getBitmapFromUri(context: Context, uri: Uri): android.graphics.Bitmap? {
        return try {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            android.graphics.ImageDecoder.decodeBitmap(source).copy(android.graphics.Bitmap.Config.ARGB_8888, true)
        } catch (e: Exception) {
            null
        }
    }
}
