package com.trkpo.taskmanager.data.repositories

import com.trkpo.taskmanager.data.database.model.Team
import kotlinx.coroutines.flow.Flow

class TeamsRepository {
    suspend fun listTeams(): Flow<Team> {
        TODO()
    }

    suspend fun addTeam(
        server: String,
        name: String,
        description: String,
        creator: String,
        members: List<String>
    ) {
        TODO()
    }

    suspend fun renameMember(memberId: Int) {
        TODO()
    }
}
