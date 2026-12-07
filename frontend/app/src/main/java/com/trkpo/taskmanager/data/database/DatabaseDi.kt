package com.trkpo.taskmanager.data.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.dao.TaskDao
import com.trkpo.taskmanager.data.database.dao.TeamDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseDi {
    private val creatorSessionMigration = object : Migration(1, 2) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE sessions ADD COLUMN adminLogin TEXT")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context) =
        Room.databaseBuilder<Database>(context, name = "database")
            .setDriver(AndroidSQLiteDriver())
            .addMigrations(creatorSessionMigration)
            .build()

    @Provides
    @Singleton
    fun provideAdminDao(database: Database): AdminDao = database.adminDao()

    @Provides
    @Singleton
    fun provideServerDao(database: Database): ServerDao = database.serverDao()

    @Provides
    @Singleton
    fun provideSessionDao(database: Database): SessionDao = database.sessionDao()

    @Provides
    @Singleton
    fun provideTaskDao(database: Database): TaskDao = database.taskDao()

    @Provides
    @Singleton
    fun provideTeamDao(database: Database): TeamDao = database.teamDao()
}
