// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import android.content.Context
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tanzir71.khela.contracts.GameIdentifier
import io.github.tanzir71.khela.contracts.Identification
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultGameIdentifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val metadataDatabase: MetadataDatabase,
) : GameIdentifier {

    override suspend fun identify(fileUri: String, fileName: String): Identification = withContext(Dispatchers.IO) {
        val ext = RomExtensionMapper.extensionOf(fileName)
        val extSystem = RomExtensionMapper.systemFromExtension(ext)
        val pathHintSystem = RomExtensionMapper.systemFromPathHint(fileUri)

        if (RomExtensionMapper.isDiscExtension(ext)) {
            return@withContext identifyDisc(fileUri, fileName, extSystem ?: pathHintSystem)
        }

        val extracted = openStream(fileUri)?.use { stream ->
            runCatching { ArchiveCrcReader.computeCrcFromStream(stream, fileName) }.getOrNull()
        }

        val systemGuess = extracted?.detectedSystem ?: extSystem ?: pathHintSystem
        val crc32 = extracted?.crc32

        if (crc32 != null) {
            val match = metadataDatabase.findByCrc(systemGuess, crc32)
                ?: metadataDatabase.findByCrc(null, crc32)
            if (match != null) {
                return@withContext Identification(
                    system = match.system,
                    title = TitleCleaner.cleanTitle(match.name),
                    crc32 = crc32,
                    serial = null,
                    region = match.region ?: TitleCleaner.extractRegion(match.name),
                    dbMatch = true,
                )
            }
        }

        Identification(
            system = systemGuess,
            title = TitleCleaner.cleanTitle(extracted?.innerFileName ?: fileName),
            crc32 = crc32,
            serial = null,
            region = TitleCleaner.extractRegion(fileName),
            dbMatch = false,
        )
    }

    private fun identifyDisc(
        fileUri: String,
        fileName: String,
        systemHint: SystemId?,
    ): Identification {
        val headerBytes = openStream(fileUri)?.use { stream ->
            val maxScan = 2 * 1024 * 1024
            val buf = ByteArray(maxScan)
            var total = 0
            while (total < maxScan) {
                val n = stream.read(buf, total, maxScan - total)
                if (n <= 0) break
                total += n
            }
            if (total == maxScan) buf else buf.copyOf(total)
        }

        val serialResult = headerBytes?.let { DiscSerialReader.extractSerialFromDiscHeader(it) }
        val serial = serialResult?.first
        val detectedSystem = when {
            serialResult != null -> if (serialResult.second) SystemId.PSP else SystemId.PSX
            else -> systemHint
        }

        if (serial != null) {
            val match = metadataDatabase.findBySerial(detectedSystem, serial)
                ?: metadataDatabase.findBySerial(null, serial)
            if (match != null) {
                return Identification(
                    system = match.system,
                    title = TitleCleaner.cleanTitle(match.name),
                    crc32 = null,
                    serial = serial,
                    region = match.region ?: TitleCleaner.extractRegion(match.name),
                    dbMatch = true,
                )
            }
        }

        return Identification(
            system = detectedSystem,
            title = TitleCleaner.cleanTitle(fileName),
            crc32 = null,
            serial = serial,
            region = TitleCleaner.extractRegion(fileName),
            dbMatch = false,
        )
    }

    private fun openStream(fileUri: String): InputStream? = runCatching {
        val uri = Uri.parse(fileUri)
        when (uri.scheme) {
            "file" -> File(java.net.URI(fileUri)).inputStream()
            null -> File(fileUri).inputStream()
            else -> context.contentResolver.openInputStream(uri)
        }
    }.getOrNull()
}

@Module
@InstallIn(SingletonComponent::class)
object MetadataProvidersModule {
    @Provides
    @Singleton
    fun provideMetadataDatabase(@ApplicationContext context: Context): MetadataDatabase =
        MetadataDatabase.fromAssets(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MetadataBindingsModule {
    @Binds
    @Singleton
    abstract fun bindGameIdentifier(impl: DefaultGameIdentifier): GameIdentifier
}
