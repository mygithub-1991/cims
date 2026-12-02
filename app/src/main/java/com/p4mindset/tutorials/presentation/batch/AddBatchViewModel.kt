package com.p4mindset.tutorials.presentation.batch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.BatchRepository
import com.p4mindset.tutorials.utils.ValidationUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Add/Edit Batch
 */
sealed class AddBatchUiState {
    object Loading : AddBatchUiState()
    object Loaded : AddBatchUiState()
    object Saving : AddBatchUiState()
    data class Saved(val message: String) : AddBatchUiState()
    data class ValidationError(val message: String) : AddBatchUiState()
    data class Error(val message: String) : AddBatchUiState()
}

/**
 * ViewModel for AddBatchActivity
 *
 * Handles:
 * - Form validation
 * - Batch save/update logic
 * - Loading state management
 * - Survives configuration changes
 */
@HiltViewModel
class AddBatchViewModel @Inject constructor(
    private val batchRepository: BatchRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<AddBatchUiState>(AddBatchUiState.Loaded)
    val uiState: LiveData<AddBatchUiState> = _uiState

    private val _batchData = MutableLiveData<Batch?>()
    val batchData: LiveData<Batch?> = _batchData

    /**
     * Load existing batch for editing
     */
    fun loadBatch(batchId: Int) {
        viewModelScope.launch {
            _uiState.value = AddBatchUiState.Loading

            when (val result = batchRepository.getBatchById(batchId)) {
                is ResultWrapper.Success -> {
                    _batchData.value = result.data
                    _uiState.value = AddBatchUiState.Loaded
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = AddBatchUiState.Error(
                        result.exception.message ?: "Failed to load batch"
                    )
                }
            }
        }
    }

    /**
     * Save or update batch
     */
    fun saveBatch(
        name: String,
        time: String,
        teacherId: Int,
        existingBatch: Batch?
    ) {
        viewModelScope.launch {
            // Validate form
            val validation = ValidationUtils.FormValidator()
                .required(name, "Batch name")
                .minLength(name, 2, "Batch name")
                .maxLength(name, 100, "Batch name")
                .required(time, "Batch time")
                .minLength(time, 3, "Batch time")
                .maxLength(time, 50, "Batch time")
                .custom(teacherId != -1, "Please select a teacher")
                .validate()

            if (!validation.isValid()) {
                val errorMsg = (validation as ValidationUtils.ValidationResult.Error).messages.first()
                _uiState.value = AddBatchUiState.ValidationError(errorMsg)
                return@launch
            }

            _uiState.value = AddBatchUiState.Saving

            try {
                val batch = existingBatch?.copy(
                    name = name,
                    time = time,
                    teacherId = teacherId,
                    updatedAt = System.currentTimeMillis(),
                    syncPending = true
                ) ?: Batch(
                    name = name,
                    time = time,
                    teacherId = teacherId
                )

                val result = if (existingBatch != null) {
                    batchRepository.updateBatch(batch)
                    ResultWrapper.Success(Unit)
                } else {
                    batchRepository.saveBatch(batch)
                }

                when (result) {
                    is ResultWrapper.Success -> {
                        val message = if (existingBatch != null) "Batch Updated" else "Batch Saved"
                        _uiState.value = AddBatchUiState.Saved(message)
                    }
                    is ResultWrapper.Failure -> {
                        _uiState.value = AddBatchUiState.Error(
                            result.exception.message ?: "Failed to save batch"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.value = AddBatchUiState.Error(
                    e.message ?: "Failed to save batch"
                )
            }
        }
    }
}
