package pro.junjie.kiwipocket.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pro.junjie.kiwipocket.data.local.crypto.AesGcmCredentialCipher
import pro.junjie.kiwipocket.data.local.crypto.AndroidKeystoreMasterKeyProvider
import pro.junjie.kiwipocket.data.local.crypto.CredentialCipher
import pro.junjie.kiwipocket.data.local.crypto.MasterKeyProvider

@Module
@InstallIn(SingletonComponent::class)
abstract class CryptoModule {

    @Binds
    abstract fun bindMasterKeyProvider(impl: AndroidKeystoreMasterKeyProvider): MasterKeyProvider

    @Binds
    abstract fun bindCredentialCipher(impl: AesGcmCredentialCipher): CredentialCipher
}