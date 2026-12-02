package com.trkpo.taskmanager.data.network.requests

import kotlinx.serialization.Serializable

@Serializable
class MemberChangeNameRequest(
    val name: String
)
