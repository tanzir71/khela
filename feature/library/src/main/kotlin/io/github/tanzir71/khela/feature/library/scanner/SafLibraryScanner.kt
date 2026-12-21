// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.scanner

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.Binds
import dagger.Module
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tanzir71.khela.contracts.LibraryScanner
import io.github.tanzir71.khela.contracts.ScanState
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanStateHolder @Inject constructor() {
    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    fun update(newState: ScanState) {
        _state.value = newState
    }
}

@HiltWorker
class LibraryScanWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val scanEngine: LibraryScanEngine,
    private val stateHolder: ScanStateHolder,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val finalState = scanEngine.runScan(onState = stateHolder::update)
        return when (finalState) {
            is ScanState.Done -> Result.success()
            is ScanState.Failed -> Result.failure()
            else -> Result.success()
        }
    }
}

@Singleton
class SafLibraryScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: KhelaPreferences,
    private val scanEngine: LibraryScanEngine,
    private val stateHolder: ScanStateHolder,
) : LibraryScanner {

    override val state: StateFlow<ScanState> = stateHolder.state

    override val rootFolder: Flow<String?> = preferences.gamesFolderUri

    override suspend fun setRootFolder(treeUri: String) {
        val uri = Uri.parse(treeUri)
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        preferences.setGamesFolderUri(treeUri)
    }

    override suspend fun hasValidPermission(): Boolean {
        val uri = preferences.gamesFolderUri.first()
        return scanEngine.hasValidTreePermission(uri)
    }

    override fun scan() {
        val request = OneTimeWorkRequestBuilder<LibraryScanWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    companion object {
        const val UNIQUE_WORK_NAME = "library-scan"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryScannerModule {
    @Binds
    @Singleton
    abstract fun bindLibraryScanner(impl: SafLibraryScanner): LibraryScanner
}
