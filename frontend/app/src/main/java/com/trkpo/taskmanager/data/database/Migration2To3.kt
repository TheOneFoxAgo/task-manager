package com.trkpo.taskmanager.data.database

import androidx.room3.migration.Migration
import androidx.sqlite.executeSQL

val MIGRATION_2_3 = Migration(2, 3) { db ->
    db.executeSQL("ALTER TABLE tasks RENAME TO tasks_v2")
    db.executeSQL("""CREATE TABLE tasks (
        id TEXT NOT NULL PRIMARY KEY, teamId TEXT NOT NULL, title TEXT NOT NULL,
        description TEXT, isOpen INTEGER NOT NULL, creatorId TEXT NOT NULL,
        assigneesIds TEXT NOT NULL, executorId TEXT, updatedAt TEXT NOT NULL
    )""")
    db.executeSQL("""INSERT INTO tasks (id, teamId, title, description, isOpen, creatorId, assigneesIds, executorId, updatedAt)
        SELECT id, teamId, title, description, isOpen, creatorId, assigneesIds, executorId, updatedAt FROM tasks_v2""")
    db.executeSQL("""CREATE TABLE local_task_teams (
        taskId TEXT NOT NULL PRIMARY KEY REFERENCES tasks(id) ON DELETE CASCADE,
        teamId INTEGER NOT NULL REFERENCES teams(id) ON DELETE CASCADE
    )""")
    db.executeSQL("CREATE INDEX index_local_task_teams_teamId ON local_task_teams(teamId)")
    db.executeSQL("""INSERT INTO local_task_teams (taskId, teamId)
        SELECT t.id, g.id FROM tasks_v2 t JOIN teams g ON g.id = t.localTeamId""")
    db.executeSQL("DROP TABLE tasks_v2")
}
