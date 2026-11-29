package bg.uni_plovdiv.fmi.mobileapps.di

import android.content.Context
import androidx.room.Room
import bg.uni_plovdiv.fmi.mobileapps.data.BookRepository
import bg.uni_plovdiv.fmi.mobileapps.data.local.AppDatabase
import bg.uni_plovdiv.fmi.mobileapps.data.local.BookDao
import bg.uni_plovdiv.fmi.mobileapps.data.remote.BookRemoteDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Replaces [DatabaseModule] in every Hilt UI test: the app gets a fresh in-memory
 * database for each test, so tests start empty and never touch the user's books.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

    @Provides
    fun provideBookDao(database: AppDatabase): BookDao = database.bookDao()

    @Provides
    @Singleton
    fun provideBookRepository(bookDao: BookDao, remote: BookRemoteDataSource): BookRepository =
        BookRepository(bookDao, remote)
}
