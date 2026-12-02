package com.p4mindset.tutorials.data.repository

import android.content.Context
import com.p4mindset.tutorials.data.ResultWrapper
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.Teacher
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy
import com.p4mindset.tutorials.sync.ApiFirstSaveStrategy.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Teacher data operations
 */
class TeacherRepository(
    private val dao: AppDao,
    private val context: Context
) {

    suspend fun getAllTeachers(): ResultWrapper<List<Teacher>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getAllTeachers())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getTeacherById(id: Int): ResultWrapper<Teacher?> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getTeacherById(id))
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun saveTeacher(teacher: Teacher): ResultWrapper<SaveResult> = withContext(Dispatchers.IO) {
        try {
            val result = ApiFirstSaveStrategy.saveTeacher(context, teacher)
            ResultWrapper.Success(result)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun updateTeacher(teacher: Teacher): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.updateTeacher(teacher.copy(
                updatedAt = System.currentTimeMillis(),
                syncPending = true
            ))
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun deleteTeacher(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.softDeleteTeacher(id, System.currentTimeMillis())
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun restoreTeacher(id: Int): ResultWrapper<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.restoreTeacher(id)
            ResultWrapper.Success(Unit)
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }

    suspend fun getDeletedTeachers(): ResultWrapper<List<Teacher>> = withContext(Dispatchers.IO) {
        try {
            ResultWrapper.Success(dao.getDeletedTeachers())
        } catch (e: Exception) {
            ResultWrapper.Failure(e)
        }
    }
}
