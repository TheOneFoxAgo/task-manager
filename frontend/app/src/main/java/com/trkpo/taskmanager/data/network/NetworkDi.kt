package com.trkpo.taskmanager.data.network

import com.trkpo.taskmanager.data.network.impls.AuthServiceImpl
import com.trkpo.taskmanager.data.network.impls.NotificationServiceImpl
import com.trkpo.taskmanager.data.network.impls.TasksServiceImpl
import com.trkpo.taskmanager.data.network.impls.TeamsServiceImpl
import com.trkpo.taskmanager.data.network.services.AuthService
import com.trkpo.taskmanager.data.network.services.NotificationService
import com.trkpo.taskmanager.data.network.services.TasksService
import com.trkpo.taskmanager.data.network.services.TeamsService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkDi {
    @Binds
    @Singleton
    abstract fun bindAuthService(impl: AuthServiceImpl): AuthService

    @Binds
    @Singleton
    abstract fun bindNotificationService(impl: NotificationServiceImpl): NotificationService

    @Binds
    @Singleton
    abstract fun bindTasksService(impl: TasksServiceImpl): TasksService

    @Binds
    @Singleton
    abstract fun bindTeamsService(impl: TeamsServiceImpl): TeamsService

    companion object {
        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient {
            val logger = HttpLoggingInterceptor().apply {
                setLevel(HttpLoggingInterceptor.Level.BASIC)
                redactHeader("Authorization")
                redactHeader("Cookie")
            }
            return OkHttpClient.Builder().addInterceptor { chain ->
                // Invitation tokens are part of the URL and must stay out of request logs.
                if ("invite" in chain.request().url.pathSegments) chain.proceed(chain.request())
                else logger.intercept(chain)
            }.build()
        }
    }
}
