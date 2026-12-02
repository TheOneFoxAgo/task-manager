package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
data class MemberCreateRequest(
    val name: String
)
