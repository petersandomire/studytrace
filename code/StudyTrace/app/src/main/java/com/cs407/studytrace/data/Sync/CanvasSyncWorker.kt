package com.cs407.studytrace.data.Sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cs407.studytrace.data.repository.CalenderRepository
import com.google.firebase.auth.FirebaseAuth
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class CanvasSyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    // Background job: re-downloads the signed-in user's Canvas feed; retries network errors up to 3 times.
    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val repository = CalenderRepository.create(applicationContext)
        runCatching { repository.restoreFeedUrl(uid) }.getOrNull() ?: return Result.success()
        return try {
            repository.sync(uid)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}