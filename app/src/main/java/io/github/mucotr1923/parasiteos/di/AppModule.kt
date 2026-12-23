package io.github.mucotr1923.parasiteos.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.mucotr1923.parasiteos.data.UsageShadowRepository
import io.github.mucotr1923.parasiteos.data.db.ParasiteDatabase
import io.github.mucotr1923.parasiteos.data.prefs.PersonaPreferencesRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ParasiteDatabase =
        ParasiteDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideUsageRepository(database: ParasiteDatabase): UsageShadowRepository =
        UsageShadowRepository(database)

    @Provides
    @Singleton
    fun providePreferencesRepository(
        @ApplicationContext context: Context
    ): PersonaPreferencesRepository =
        PersonaPreferencesRepository(context)
}
