package pro.junjie.kiwipocket.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pro.junjie.kiwipocket.data.repository.DefaultInstanceRepository
import pro.junjie.kiwipocket.data.repository.DefaultVpsControlRepository
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import pro.junjie.kiwipocket.domain.repository.VpsControlRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindInstanceRepository(impl: DefaultInstanceRepository): InstanceRepository

    @Binds
    abstract fun bindVpsControlRepository(impl: DefaultVpsControlRepository): VpsControlRepository
}