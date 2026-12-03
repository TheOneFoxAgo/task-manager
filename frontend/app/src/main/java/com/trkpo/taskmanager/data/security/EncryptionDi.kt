package com.trkpo.taskmanager.data.security

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.security.KeyStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class EncryptionDi {
    companion object {
        @Provides
        @Singleton
        fun provideKeyStore(): KeyStore =
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    }

    @Binds
    @Singleton
    abstract fun bindEncryptionRepository(impl: EncryptionRepositoryImpl): EncryptionRepository
}
