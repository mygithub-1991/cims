package com.p4mindset.tutorials.data.repository

import android.content.Context
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Batch
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Batch data operations
 */
class BatchRepository(
    private val dao: AppDao,
    private val context: Context
) {

    suspend fun getAllBatches(): ResultWrapper<List<Batch>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getAllBatches())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getBatchById(id: Int): ResultWrapper<Batch?> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getBatchById(id))
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun saveBatch(batch: Batch): ResultWrapper<SaveResult> = withContext(Dispatchers.IO) {
        try {
            val result = ApiFirstSaveStrategy.saveBatch(context, batch)
            ResultWrapper.Success(result)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun updateBatch(batch: Batch): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.updateBatch(batch.copy(
                updatedAt = System.currentTimeMillis(),
                syncPending = true
            ))
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun deleteBatch(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.softDeleteBatch(id, System.currentTimeMillis())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun restoreBatch(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.restoreBatch(id)
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getDeletedBatches(): ResultWrapper<List<Batch>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getDeletedBatches())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }
}
