package com.trkpo.taskmanager.data.database

import androidx.room3.migration.Migration
import androidx.sqlite.executeSQL

val MIGRATION_1_2 = Migration(1, 2) { db ->
    db.executeSQL("""CREATE TABLE local_admins (server TEXT NOT NULL PRIMARY KEY, login TEXT NOT NULL,
        password BLOB NOT NULL, iv BLOB NOT NULL)""")
    db.executeSQL("""INSERT INTO local_admins SELECT s.link, a.login, a.password, a.iv
        FROM admin a JOIN servers s ON s.id = a.serverId""")
    db.executeSQL("""CREATE TABLE local_members (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        teamId INTEGER NOT NULL, name TEXT NOT NULL, password BLOB, iv BLOB)""")
    db.executeSQL("CREATE UNIQUE INDEX index_local_members_teamId_name ON local_members(teamId, name)")
    db.executeSQL("""INSERT INTO local_members(teamId,name,password,iv)
        SELECT teamId,role,password,iv FROM sessions""")
    db.prepare("SELECT id,members FROM teams WHERE members IS NOT NULL").use { teams ->
        db.prepare("INSERT OR IGNORE INTO local_members(teamId,name) VALUES (?,?)").use { insert ->
            while (teams.step()) {
                for (member in Converter.toMembers(teams.getText(1)).orEmpty()) {
                    insert.bindLong(1, teams.getLong(0))
                    insert.bindText(2, member.name)
                    insert.step()
                    insert.reset()
                }
            }
        }
    }
    db.executeSQL("""CREATE TABLE local_invites (tokenHash TEXT NOT NULL PRIMARY KEY, memberId INTEGER NOT NULL)""")
    db.executeSQL("CREATE INDEX index_local_invites_memberId ON local_invites(memberId)")
    db.executeSQL("""CREATE TABLE local_notifications (id TEXT NOT NULL PRIMARY KEY, recipientId INTEGER NOT NULL,
        type TEXT NOT NULL, taskId TEXT, taskTitle TEXT NOT NULL, actorId INTEGER NOT NULL,
        createdAt INTEGER NOT NULL, isRead INTEGER NOT NULL)""")
    db.executeSQL("CREATE INDEX index_local_notifications_recipientId ON local_notifications(recipientId)")
    db.executeSQL("ALTER TABLE tasks ADD COLUMN localTeamId INTEGER")
    // Version 1 recorded only the team name. Never assign an ambiguous cached task to another server.
    db.executeSQL("""UPDATE tasks SET localTeamId = (SELECT MIN(id) FROM teams
        WHERE teams.name = tasks.teamId GROUP BY teams.name HAVING COUNT(*) = 1)""")
}
