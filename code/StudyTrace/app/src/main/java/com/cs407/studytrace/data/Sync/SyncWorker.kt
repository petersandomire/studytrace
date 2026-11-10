package com.cs407.studytrace.data.Sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cs407.studytrace.data.Session
import com.cs407.studytrace.data.localStore.SessionDatabase
import com.cs407.studytrace.data.localStore.toSession
import com.cs407.studytrace.data.localStore.toSessionEntity
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
): CoroutineWorker(appContext,params){
    private val sessionDao = SessionDatabase.getDatabase(appContext).sessionDao()
    private val firestore = FirebaseFirestore.getInstance()

    override suspend fun doWork(): Result{
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        return try{
            syncLock.withLock{
                pushPendingSessions(uid)
                pullPendingSessions(uid)
            }
            Log.d(TAG, "Sync successful")
            Result.success()
        }catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sync failed on attempt $runAttemptCount, will retry", e)
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    private suspend fun pushPendingSessions(uid:String){
        for (row in sessionDao.getPendingSessions(uid)) {
            firestore.collection("Session").document(row.sessionId)
                .set(row.toSession())
                .awaitOrTimeout()
            sessionDao.markSynced(row.sessionId, row.updatedAt)
        }
    }
    private suspend fun pullPendingSessions(uid: String) {
        val snapshot = firestore.collection("Session")
            .whereEqualTo("userId", uid)
            .get(Source.SERVER)
            .awaitOrTimeout()
        for (doc in snapshot.documents) {
            val remote = doc.toObject(Session::class.java) ?: continue
            sessionDao.mergeFromServer(
                remote.copy(sessionId = doc.id).toSessionEntity(pendingSync = false)
            )
        }
    }

    companion object {
        private const val TAG = "SyncWorker"
        private const val MAX_ATTEMPTS = 5
        private val syncLock = Mutex()
    }
}
private suspend fun <T> Task<T>.awaitOrTimeout(): T {
    try {
        return withTimeout(30_000L) { await() }
    } catch (e: TimeoutCancellationException) {
        throw IOException("Firestore didn't answer within 30 s", e)
    }
}