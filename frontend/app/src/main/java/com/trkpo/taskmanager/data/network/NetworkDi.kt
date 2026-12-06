package com.trkpo.taskmanager.data.network

import com.trkpo.taskmanager.data.local.RoomAuthService
import com.trkpo.taskmanager.data.local.RoomNotificationService
import com.trkpo.taskmanager.data.local.RoomTasksService
import com.trkpo.taskmanager.data.local.RoomTeamsService
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.network.services.NotificationService
import com.trkpo.taskmanager.data.network.services.TasksService
import com.trkpo.taskmanager.data.network.services.TeamsService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkDi {
    @Binds
    @Singleton
    abstract fun bindAuthService(impl: RoomAuthService): AuthService

    @Binds
    @Singleton
    abstract fun bindNotificationService(impl: RoomNotificationService): NotificationService

    @Binds
    @Singleton
    abstract fun bindTasksService(impl: RoomTasksService): TasksService

    @Binds
    @Singleton
    abstract fun bindTeamsService(impl: RoomTeamsService): TeamsService
}
