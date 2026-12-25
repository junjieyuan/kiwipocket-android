package pro.junjie.kiwipocket.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import pro.junjie.kiwipocket.data.local.db.AppDatabase
import pro.junjie.kiwipocket.data.local.db.InstanceDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME).build()

    @Provides
    fun provideInstanceDao(database: AppDatabase): InstanceDao = database.instanceDao()

    private const val DATABASE_NAME = "kiwipocket.db"
}