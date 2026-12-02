package com.p4mindset.tutorials.di

import android.content.Context
import com.p4mindset.tutorials.AppDao
import com.p4mindset.tutorials.data.repository.BatchRepository
import com.p4mindset.tutorials.data.repository.ExpenseRepository
import com.p4mindset.tutorials.data.repository.StudentRepository
import com.p4mindset.tutorials.data.repository.TeacherRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for providing repository dependencies
 *
 * Repositories are singletons to ensure consistent data access
 * throughout the application lifecycle
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideStudentRepository(
        dao: AppDao,
        @ApplicationContext context: Context
    ): StudentRepository {
        return StudentRepository(dao, context)
    }

    @Provides
    @Singleton
    fun provideTeacherRepository(
        dao: AppDao,
        @ApplicationContext context: Context
    ): TeacherRepository {
        return TeacherRepository(dao, context)
    }

    @Provides
    @Singleton
    fun provideBatchRepository(
        dao: AppDao,
        @ApplicationContext context: Context
    ): BatchRepository {
        return BatchRepository(dao, context)
    }

    @Provides
    @Singleton
    fun provideExpenseRepository(
        dao: AppDao,
        @ApplicationContext context: Context
    ): ExpenseRepository {
        return ExpenseRepository(dao, context)
    }
}
