package com.trkpo.taskmanager.data.database

import com.trkpo.taskmanager.data.database.dao.LocalDao
import com.trkpo.taskmanager.data.database.model.LocalTaskTeam
import com.trkpo.taskmanager.data.database.model.LocalAdmin
import com.trkpo.taskmanager.data.database.model.LocalMember
import com.trkpo.taskmanager.data.database.model.LocalInvite
import com.trkpo.taskmanager.data.database.model.LocalNotification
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
        LocalAdmin::class, LocalMember::class, LocalInvite::class, LocalNotification::class,
        Admin::class,
        Server::class,
        Session::class,
        Task::class,
        LocalTaskTeam::class,
        Team::class,
    ],
    exportSchema = false,
    version = 3
)
@ColumnTypeConverters(Converter::class)
abstract class Database : RoomDatabase() {
    abstract fun localDao(): LocalDao
    abstract fun adminDao(): AdminDao
    abstract fun serverDao(): ServerDao
    abstract fun sessionDao(): SessionDao
    abstract fun taskDao(): TaskDao
    abstract fun teamDao(): TeamDao
}
