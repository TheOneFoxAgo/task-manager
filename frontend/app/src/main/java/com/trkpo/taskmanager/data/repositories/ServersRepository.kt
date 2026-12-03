package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.model.Server
import kotlinx.coroutines.flow.Flow

class ServersRepository {
    suspend fun listServers(): Flow<List<Server>> {
        TODO()
    }
}
