package dev.tripmory.core.data.security

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    @Singleton
    abstract fun bindSecretKeyProvider(impl: AndroidSecretKeyProvider): SecretKeyProvider

    @Binds
    @Singleton
    abstract fun bindSecretCipher(impl: AesGcmSecretCipher): SecretCipher

    @Binds
    @Singleton
    abstract fun bindSecretStorage(impl: DataStoreSecretStorage): SecretStorage

    @Binds
    @Singleton
    abstract fun bindSecretStore(impl: EncryptedSecretStore): SecretStore
}
