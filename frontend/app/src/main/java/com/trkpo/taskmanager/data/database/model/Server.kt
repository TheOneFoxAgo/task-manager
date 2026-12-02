package com.trkpo.taskmanager.data.database.model

import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "servers",
    indices = [
        Index("link", unique = true)
    ]
)
data class Server(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val link: String,
)
