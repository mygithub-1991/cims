package com.p4mindset.tutorials.data.repository

import android.content.Context
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Expense
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Expense data operations
 */
class ExpenseRepository(
    private val dao: AppDao,
    private val context: Context
) {

    suspend fun getAllExpenses(): ResultWrapper<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getAllExpenses())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getExpenseById(id: Int): ResultWrapper<Expense?> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getExpenseById(id))
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getTotalExpenses(): ResultWrapper<Double> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getTotalExpenses() ?: 0.0)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun saveExpense(expense: Expense): ResultWrapper<SaveResult> = withContext(Dispatchers.IO) {
        try {
            val result = ApiFirstSaveStrategy.saveExpense(context, expense)
            ResultWrapper.Success(result)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun updateExpense(expense: Expense): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.updateExpense(expense.copy(
                updatedAt = System.currentTimeMillis(),
                syncPending = true
            ))
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun deleteExpense(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.softDeleteExpense(id, System.currentTimeMillis())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun restoreExpense(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.restoreExpense(id)
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getDeletedExpenses(): ResultWrapper<List<Expense>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getDeletedExpenses())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }
}
