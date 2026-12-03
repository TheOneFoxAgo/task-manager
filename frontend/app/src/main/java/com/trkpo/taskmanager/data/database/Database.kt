package com.trkpo.taskmanager.data.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.trkpo.taskmanager.data.database.dao.AdminDao
import com.trkpo.taskmanager.data.database.dao.ServerDao
import com.trkpo.taskmanager.data.database.dao.SessionDao
import com.trkpo.taskmanager.data.database.dao.TaskDao
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.model.Admin
import com.trkpo.taskmanager.data.database.model.Server
import com.trkpo.taskmanager.data.database.model.Session
import com.trkpo.taskmanager.data.database.model.Task
import com.trkpo.taskmanager.data.database.model.Team

@Database(
    entities = [
        Admin::class,
        Server::class,
        Session::class,
        Task::class,
        Team::class,
    ],
    exportSchema = false,
    version = 1
)
@ColumnTypeConverters(Converter::class)
abstract class Database : RoomDatabase() {
    abstract fun adminDao(): AdminDao
    abstract fun serverDao(): ServerDao
    abstract fun sessionDao(): SessionDao
    abstract fun taskDao(): TaskDao
    abstract fun teamDao(): TeamDao
}
