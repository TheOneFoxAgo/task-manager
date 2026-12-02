package com.trkpo.taskmanager.data.network.requests

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class TaskListRequest(
    val updatedAfter: LocalDate?,
)
