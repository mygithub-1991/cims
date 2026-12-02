package com.p4mindset.tutorials.presentation.batch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.data.repository.BatchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI States for Batch List
 */
sealed class BatchListUiState {
    object Loading : BatchListUiState()
    object Success : BatchListUiState()
    object Empty : BatchListUiState()
    data class Error(val message: String) : BatchListUiState()
}

/**
 * ViewModel for BatchListActivity
 *
 * Manages:
 * - Loading batch list
 * - Search/filter operations
 * - Delete operations
 * - UI state (Loading, Success, Empty, Error)
 */
@HiltViewModel
class BatchListViewModel @Inject constructor(
    private val batchRepository: BatchRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<BatchListUiState>()
    val uiState: LiveData<BatchListUiState> = _uiState

    private val _batches = MutableLiveData<List<Batch>>()
    val batches: LiveData<List<Batch>> = _batches

    private var allBatches: List<Batch> = emptyList()
    private var currentQuery: String = ""

    private var isInitialLoadDone = false

    /**
     * Load all batches from repository
     */
    fun loadBatches() {
        viewModelScope.launch {
            _uiState.value = BatchListUiState.Loading

            when (val result = batchRepository.getAllBatches()) {
                is ResultWrapper.Success -> {
                    allBatches = result.data
                    applyFilter(currentQuery)
                    isInitialLoadDone = true
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = BatchListUiState.Error(
                        result.exception.message ?: "Failed to load batches"
                    )
                }
            }
        }
    }

    /**
     * Ensure data is loaded (call from Activity)
     */
    fun ensureDataLoaded() {
        if (!isInitialLoadDone) {
            loadBatches()
        }
    }

    /**
     * Search batches by name
     */
    fun searchBatches(query: String) {
        currentQuery = query
        applyFilter(query)
    }

    private fun applyFilter(query: String) {
        val filtered = if (query.isEmpty()) {
            allBatches
        } else {
            allBatches.filter {
                it.name.contains(query, ignoreCase = true)
            }
        }

        _batches.value = filtered
        _uiState.value = if (filtered.isEmpty()) {
            BatchListUiState.Empty
        } else {
            BatchListUiState.Success
        }
    }

    /**
     * Soft delete a batch
     */
    fun deleteBatch(batchId: Int) {
        viewModelScope.launch {
            when (batchRepository.deleteBatch(batchId)) {
                is ResultWrapper.Success -> {
                    // loadBatches() -- Now called explicitly from Activity // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = BatchListUiState.Error("Failed to delete batch")
                }
            }
        }
    }

    /**
     * Restore a soft-deleted batch
     */
    fun restoreBatch(batchId: Int) {
        viewModelScope.launch {
            when (batchRepository.restoreBatch(batchId)) {
                is ResultWrapper.Success -> {
                    // loadBatches() -- Now called explicitly from Activity // Reload list
                }
                is ResultWrapper.Failure -> {
                    _uiState.value = BatchListUiState.Error("Failed to restore batch")
                }
            }
        }
    }

    /**
     * Refresh data (for pull-to-refresh)
     */
    fun refresh() {
        // loadBatches() -- Now called explicitly from Activity
    }
}
