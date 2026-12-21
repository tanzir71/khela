// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.art

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoverArtRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val libraryRepository: LibraryRepository,
    private val preferences: KhelaPreferences,
) {
    val networkArtEnabled: Flow<Boolean> = preferences.fetchCoverArt

    /**
     * Resolves the image model passed to Coil:
     * 1. Explicit local/user override (`game.coverUri`)
     * 2. Remote libretro-thumbnails URL if network art is enabled
     * 3. Null (triggers system placeholder card)
     */
    fun resolveArtModel(game: Game, allowNetwork: Boolean): String? {
        if (!game.coverUri.isNullOrBlank()) return game.coverUri
        if (!allowNetwork) return null
        val lookupName = buildLookupName(game)
        return LibretroThumbnailUrlBuilder.buildBoxArtUrl(game.system, lookupName)
    }

    /**
     * Copies a user-picked cover image (from Android photo picker) into app-private storage
     * so it remains readable across restarts without needing persistable picker grants.
     */
    suspend fun applyCoverOverride(gameId: GameId, pickedUri: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val coversDir = File(context.filesDir, "cover-overrides").apply { mkdirs() }
            val dest = File(coversDir, "game_${gameId.value}.img")
            val uri = Uri.parse(pickedUri)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Unable to read picked cover URI")
            val storedUri = Uri.fromFile(dest).toString()
            libraryRepository.setCoverOverride(gameId, storedUri)
            storedUri
        }
    }

    suspend fun clearCoverOverride(gameId: GameId) {
        withContext(Dispatchers.IO) {
            File(context.filesDir, "cover-overrides/game_${gameId.value}.img").delete()
        }
        libraryRepository.setCoverOverride(gameId, null)
    }

    private fun buildLookupName(game: Game): String {
        val region = game.region
        return if (!region.isNullOrBlank() && !game.title.contains("($region)", ignoreCase = true)) {
            "${game.title} ($region)"
        } else {
            game.title
        }
    }
}
