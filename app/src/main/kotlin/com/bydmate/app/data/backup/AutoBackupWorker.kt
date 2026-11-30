package com.bydmate.app.data.backup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bydmate.app.data.repository.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Runs one automatic backup (see [AutoBackupScheduler]). */
@HiltWorker
class AutoBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backupManager: BackupManager,
    private val settingsRepository: SettingsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val outcome = withContext(Dispatchers.IO) {
            AutoBackupRunner(backupManager, settingsRepository).run()
        }
        return when (outcome) {
            RunOutcome.SUCCESS -> Result.success()
            RunOutcome.FAILURE -> Result.failure()
        }
    }
}
