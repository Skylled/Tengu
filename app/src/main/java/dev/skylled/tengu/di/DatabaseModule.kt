package dev.skylled.tengu.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.skylled.tengu.data.local.RepoDao
import dev.skylled.tengu.data.local.TenguDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TenguDatabase =
        Room.databaseBuilder(context, TenguDatabase::class.java, TenguDatabase.NAME)
            .build()

    @Provides
    fun provideRepoDao(database: TenguDatabase): RepoDao = database.repoDao()
}
