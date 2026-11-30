package com.trkpo.taskmanager.data.database.model

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class Member(
    val name: String,
)
