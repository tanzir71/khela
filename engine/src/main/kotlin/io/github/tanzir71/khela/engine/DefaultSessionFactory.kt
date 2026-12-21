// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.swordfish.libretrodroid.ShaderConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.contracts.EngineSurface
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.SessionFactory
import io.github.tanzir71.khela.data.engine.EngineSurfaceFactory
import io.github.tanzir71.khela.data.engine.SessionControls
import io.github.tanzir71.khela.data.prefs.DisplayShader
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.data.saves.FileSaveStore
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultSessionFactory @Inject constructor(
    private val launcher: LibretroSessionLauncher,
    private val libraryRepository: LibraryRepository,
    private val coreRegistry: CoreRegistry,
    private val biosRepository: BiosRepository,
    private val saveStore: SaveStore,
    private val fileSaveStore: FileSaveStore,
    private val runCacheManager: RunCacheManager,
    private val preferences: KhelaPreferences,
) : SessionFactory {

    override suspend fun open(
        gameId: GameId,
        surface: EngineSurface,
        resume: Boolean,
    ): EmulationSession {
        require(surface is KhelaEngineSurface) {
            "Expected KhelaEngineSurface, got ${surface::class.java.name}"
        }
        val lifecycleOwner = surface.findViewTreeLifecycleOwner()
            ?: (surface.context as? LifecycleOwner)
            ?: throw IllegalStateException("EngineSurface is not attached to a LifecycleOwner")

        val game = libraryRepository.game(gameId).first()
            ?: throw IllegalArgumentException("Game not found: ${gameId.value}")

        val core = coreRegistry.selected(game.system).first()
        val preset = coreRegistry.preset(game.system).first()
        val variables = coreRegistry.variables(core, preset)
        val corePath = coreRegistry.corePath(core)
        val appSettings = preferences.settings.first()

        val stagedFile = runCacheManager.stageGame(game)

        val shouldResume = ResumePolicy.shouldLoadAutoState(
            userRequestedResume = resume,
            autoStateTimestamp = fileSaveStore.autoStateLastModified(game),
            sramTimestamp = fileSaveStore.sramLastModified(game),
        )

        val shader = when (appSettings.displayShader) {
            DisplayShader.SHARP -> ShaderConfig.Sharp
            DisplayShader.LCD -> ShaderConfig.LCD
            DisplayShader.CRT -> ShaderConfig.CRT
            DisplayShader.DEFAULT -> ShaderConfig.Default
        }

        return launcher.openFromPath(
            game = game,
            core = core,
            corePath = corePath,
            gameFilePath = stagedFile.absolutePath,
            surface = surface,
            lifecycleOwner = lifecycleOwner,
            systemDirectory = biosRepository.systemDirectory,
            variables = variables,
            shader = shader,
            saveStore = saveStore,
            resume = shouldResume,
            preferLowLatencyAudio = appSettings.lowLatencyAudio,
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
object EngineProvidersModule {
    @Provides
    @Singleton
    fun provideSessionLauncher(@ApplicationContext context: Context): LibretroSessionLauncher =
        LibretroSessionLauncher(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class EngineBindingsModule {
    @Binds
    @Singleton
    abstract fun bindCoreRegistry(impl: JsonCoreRegistry): CoreRegistry

    @Binds
    @Singleton
    abstract fun bindBiosRepository(impl: JsonBiosRepository): BiosRepository

    @Binds
    @Singleton
    abstract fun bindSessionFactory(impl: DefaultSessionFactory): SessionFactory

    @Binds
    @Singleton
    abstract fun bindEngineSurfaceFactory(impl: DefaultEngineSurfaceFactory): EngineSurfaceFactory

    @Binds
    @Singleton
    abstract fun bindSessionControls(impl: DefaultSessionControls): SessionControls
}
