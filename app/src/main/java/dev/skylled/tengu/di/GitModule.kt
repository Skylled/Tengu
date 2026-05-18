package dev.skylled.tengu.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.skylled.tengu.git.GitService
import dev.skylled.tengu.git.JGitService
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class GitModule {

    @Binds
    @Singleton
    abstract fun bindGitService(impl: JGitService): GitService
}
