package com.trkpo.taskmanager

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
object Inbox : NavKey

sealed interface TeamsCategory
sealed interface DoneCategory
sealed interface ServersCategory
sealed interface InProgressCategory

@Serializable
object Init : NavKey, ServersCategory

@Serializable
object LoginByLink : NavKey, ServersCategory

@Serializable
object AdminLogin : NavKey, ServersCategory

@Serializable
data class NewTask(val sessionId: Long) : NavKey, TeamsCategory

@Serializable
object Teams : NavKey, TeamsCategory

@Serializable
object NewTeam : NavKey, TeamsCategory

@Serializable
data class Tasks(val sessionId: Long) : NavKey, TeamsCategory

@Serializable
data class TeamInfo(val sessionId: Long) : NavKey, TeamsCategory

@Serializable
object Servers : NavKey, ServersCategory

@Serializable
object Done : NavKey, DoneCategory

@Serializable
object InProgress : NavKey, InProgressCategory
