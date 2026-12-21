// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tanzir71.khela.contracts.BindingStore
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.TouchLayoutStore
import io.github.tanzir71.khela.data.db.GameDao
import io.github.tanzir71.khela.data.db.KhelaDatabase
import io.github.tanzir71.khela.data.input.DataStoreBindingStore
import io.github.tanzir71.khela.data.input.DataStoreTouchLayoutStore
import io.github.tanzir71.khela.data.repository.RoomLibraryRepository
import io.github.tanzir71.khela.data.saves.FileSaveStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidersModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KhelaDatabase =
        Room.databaseBuilder(context, KhelaDatabase::class.java, "khela.db")
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides
    fun provideGameDao(database: KhelaDatabase): GameDao = database.gameDao()

    @Provides
    @Singleton
    fun provideFileSaveStore(@ApplicationContext context: Context): FileSaveStore =
        FileSaveStore(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: RoomLibraryRepository): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindSaveStore(impl: FileSaveStore): SaveStore

    @Binds
    @Singleton
    abstract fun bindBindingStore(impl: DataStoreBindingStore): BindingStore

    @Binds
    @Singleton
    abstract fun bindTouchLayoutStore(impl: DataStoreTouchLayoutStore): TouchLayoutStore
}
