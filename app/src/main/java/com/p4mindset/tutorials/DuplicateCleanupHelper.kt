package com.p4mindset.tutorials

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DuplicateCleanupHelper {

    private const val TAG = "DuplicateCleanup"

    suspend fun cleanupDuplicates(context: Context) = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context).appDao()

        Log.d(TAG, "Starting duplicate cleanup...")

        // Clean up duplicate teachers (keep first occurrence)
        val teachersDeleted = cleanupDuplicateTeachers(dao)
        Log.d(TAG, "Cleaned up $teachersDeleted duplicate teachers")

        // Clean up duplicate batches (keep first occurrence)
        val batchesDeleted = cleanupDuplicateBatches(dao)
        Log.d(TAG, "Cleaned up $batchesDeleted duplicate batches")

        // Clean up duplicate students (keep first occurrence based on roll number)
        val studentsDeleted = cleanupDuplicateStudents(dao)
        Log.d(TAG, "Cleaned up $studentsDeleted duplicate students")

        Log.d(TAG, "Cleanup complete. Total removed: ${teachersDeleted + batchesDeleted + studentsDeleted}")
    }

    private suspend fun cleanupDuplicateTeachers(dao: AppDao): Int {
        val allTeachers = dao.getAllTeachers()
        val seen = mutableSetOf<String>()
        val duplicates = mutableListOf<Teacher>()

        for (teacher in allTeachers) {
            val key = "${teacher.name}_${teacher.contactNumber}"
            if (seen.contains(key)) {
                // This is a duplicate
                Log.d(TAG, "Found duplicate teacher: ${teacher.name} (ID: ${teacher.id})")
                duplicates.add(teacher)
            } else {
                seen.add(key)
            }
        }

        // Soft delete duplicates
        for (duplicate in duplicates) {
            dao.softDeleteTeacher(duplicate.id, System.currentTimeMillis())
        }

        return duplicates.size
    }

    private suspend fun cleanupDuplicateBatches(dao: AppDao): Int {
        val allBatches = dao.getAllBatches()
        val seen = mutableSetOf<String>()
        val duplicates = mutableListOf<Batch>()

        for (batch in allBatches) {
            val key = batch.name
            if (seen.contains(key)) {
                // This is a duplicate
                Log.d(TAG, "Found duplicate batch: ${batch.name} (ID: ${batch.id})")
                duplicates.add(batch)
            } else {
                seen.add(key)
            }
        }

        // Soft delete duplicates
        for (duplicate in duplicates) {
            dao.softDeleteBatch(duplicate.id, System.currentTimeMillis())
        }

        return duplicates.size
    }

    private suspend fun cleanupDuplicateStudents(dao: AppDao): Int {
        val allStudents = dao.getAllStudents()
        val seen = mutableSetOf<String>()
        val duplicates = mutableListOf<Student>()

        for (student in allStudents) {
            val key = student.rollNumber
            if (seen.contains(key)) {
                // This is a duplicate
                Log.d(TAG, "Found duplicate student: ${student.name} (ID: ${student.id})")
                duplicates.add(student)
            } else {
                seen.add(key)
            }
        }

        // Soft delete duplicates
        for (duplicate in duplicates) {
            dao.softDeleteStudent(duplicate.id, System.currentTimeMillis(), "Duplicate record cleanup")
        }

        return duplicates.size
    }

    suspend fun getCleanupStats(context: Context): CleanupStats {
        val dao = AppDatabase.getDatabase(context).appDao()

        val allTeachers = dao.getAllTeachers()
        val teacherDupes = allTeachers.groupBy { "${it.name}_${it.contactNumber}" }
            .filter { it.value.size > 1 }.size

        val allBatches = dao.getAllBatches()
        val batchDupes = allBatches.groupBy { it.name }
            .filter { it.value.size > 1 }.size

        val allStudents = dao.getAllStudents()
        val studentDupes = allStudents.groupBy { it.rollNumber }
            .filter { it.value.size > 1 }.size

        return CleanupStats(teacherDupes, batchDupes, studentDupes)
    }

    data class CleanupStats(
        val duplicateTeachers: Int,
        val duplicateBatches: Int,
        val duplicateStudents: Int
    ) {
        val hasDuplicates: Boolean
            get() = duplicateTeachers > 0 || duplicateBatches > 0 || duplicateStudents > 0
    }
}
