package com.cs407.studytrace.data.repository

import com.cs407.studytrace.data.model.LiveRole
import com.cs407.studytrace.data.model.LiveSession
import com.cs407.studytrace.data.model.LiveStatus
import com.cs407.studytrace.data.model.MAX_PEOPLE
import com.cs407.studytrace.data.model.STALE_MS
import com.cs407.studytrace.data.model.activePeople
import com.cs407.studytrace.data.model.canControl
import com.cs407.studytrace.data.model.nextHost
import com.cs407.studytrace.data.model.toClock
import com.cs407.studytrace.Helpers.live.ServerClock
import com.cs407.studytrace.Helpers.live.SessionCode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date


sealed class LiveError(message: String): Exception(message){
    object NotFound : LiveError("No session uses that code. Check it with the host.")
    object AlreadyStarted : LiveError("That session has already started. You can only join from the lobby.")
    object Full : LiveError("That session is full ($MAX_PEOPLE people).")
    object NotAllowed : LiveError("Only the host can do that.")
}

fun Throwable.asLiveError(): LiveError?= this as? LiveError?: cause as? LiveError

data class Me(val uid: String,val name: String)


val liveAppScope  = CoroutineScope(SupervisorJob()+ Dispatchers.IO)

class LiveSessionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
){
    private fun doc(code:String)=db.collection("LiveSession").document(code)
    private fun DocumentSnapshot.toLive(): LiveSession?= toObject(LiveSession::class.java ,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    private fun newParticipant(me: Me, role: String) = mapOf(
        "uid" to me.uid,
        "name" to me.name,
        "role" to role,
        "joinedAt" to FieldValue.serverTimestamp(),
        "lastSeen" to FieldValue.serverTimestamp(),
        "leftAt" to null,
    )

    //Host(Me):makes a new session in the lobby and returns its code
    suspend fun create(me:Me,title: String,plannedSeconds:Int): String{
        repeat(5){
            val code = SessionCode.new()
            val ref = doc(code)
            val created = db.runTransaction { tx->
                //code taken,try again
                if (tx.get(ref).exists()) return@runTransaction false
                tx.set(
                    ref,mapOf(
                        "code" to code,
                        "hostUid" to me.uid,
                        "title" to title,
                        "status" to LiveStatus.LOBBY,
                        "plannedSec" to plannedSeconds,
                        "elipsedBeforeRes" to 0L,
                        "runStatedAt" to null,
                        "lastActionBy" to me.uid,
                        "lastAction" to "create",
                        "participants" to mapOf(me.uid to newParticipant(me, LiveRole.HOST)),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to Timestamp(Date(System.currentTimeMillis() + 12 * 60 * 60 * 1000L)),
                    )
                )
                true
            }.await()
            if (created) return code
        }
        throw IllegalStateException("couldnt make a session code.Try again")
    }
//Anyone: joins a session that is still in the lobby
    suspend fun join (me:Me,code: String){
        val ref = doc(code)
        db.runTransaction { tx ->
            val s = tx.get(ref).toObject(LiveSession::class.java) ?: throw LiveError.NotFound
            if (s.status != LiveStatus.LOBBY) throw LiveError.AlreadyStarted

            val existing = s.participants[me.uid]
            if (existing != null && existing.leftAt == null) return@runTransaction null // already in

            if (s.activePeople().size >= MAX_PEOPLE) throw LiveError.Full

            tx.update(ref, "participants.${me.uid}", newParticipant(me, LiveRole.MEMBER))
            null
        }.await()
    }



    fun observe(code: String): Flow<LiveSession?> = callbackFlow {
        val reg = doc(code).addSnapshotListener { snap, error ->
            if(error!=null){
                close(error)
                return@addSnapshotListener
            }
            trySend(snap?.toLive())
        }
        awaitClose { reg.remove() }
    }

    //runs bloavk in transaction, but only if uid is allowed to control timer
    private suspend fun control(
        code:String,
        uid: String,
        hostOnly: Boolean=false,
        block:(Transaction, DocumentReference, LiveSession)-> Unit
    ){
        val ref= doc(code)
        db.runTransaction { tx->
            val s = tx.get(ref).toObject(LiveSession::class.java)?:throw LiveError.NotFound
            val allowed = if(hostOnly) s.hostUid==uid else s.canControl(uid)
            if(!allowed) throw LiveError.NotAllowed
            block(tx,ref,s)
            null
        }.await()
    }


    suspend fun start(code: String,uid: String) = control(code,uid,hostOnly = true){tx,ref,s->
        if(s.status!= LiveStatus.LOBBY)return@control
        tx.update(
            ref,mapOf(
                "status" to LiveStatus.RUNNING,
                "runStatedAt" to FieldValue.serverTimestamp(),
                "lastActionBy" to uid,
                "lastAction" to "start",
            )
        )
    }
    suspend fun pause(code: String, uid: String) = control(code, uid) { tx, ref, s ->
        if (s.status != LiveStatus.RUNNING) return@control // someone else already paused
        tx.update(
            ref, mapOf(
                "status" to LiveStatus.PAUSED,
                "elipsedBeforeRes" to s.toClock().elipsedTime(ServerClock.now()),
                "runStatedAt" to null,
                "lastActionBy" to uid,
                "lastAction" to "pause",
            )
        )
    }

    suspend fun resume(code: String, uid: String) = control(code, uid) { tx, ref, s ->
        if (s.status != LiveStatus.PAUSED) return@control
        tx.update(
            ref, mapOf(
                "status" to LiveStatus.RUNNING,
                "runStatedAt" to FieldValue.serverTimestamp(),
                "lastActionBy" to uid,
                "lastAction" to "resume",
            )
        )
    }

    /** Host only: give or take away pause/resume for one person. */
    suspend fun setControl(code: String, hostUid: String, targetUid: String, allowed: Boolean) = control(code, hostUid, hostOnly = true) { tx, ref, s ->
            val target = s.participants[targetUid] ?: return@control
            if (target.leftAt != null || target.role == LiveRole.HOST) return@control
            tx.update(ref, "participants.$targetUid.role", if (allowed) LiveRole.CONTROLLER else LiveRole.MEMBER)
    }


    suspend fun leave(code:String,uid:String){
        val ref= doc(code)
        db.runTransaction { tx->
            val s = tx.get(ref).toObject(LiveSession::class.java)?:return@runTransaction null
            applyLeave(tx,ref,s,uid)
            null
        }.await()

    }

    private fun applyLeave(tx: Transaction,ref: DocumentReference,s: LiveSession,uid: String){
        val leaving = s.participants[uid]?:return
        if (leaving.leftAt!=null) return

        val updates = mutableMapOf<String, Any?>()
        if(s.status== LiveStatus.LOBBY){
            updates["participants.$uid"] = FieldValue.delete()
        }else{
            updates["participants.$uid.leftAt"] = FieldValue.serverTimestamp()
        }

        val remaining = s.activePeople().filter { it.uid!=uid }
        if(remaining.isEmpty()){
            updates["status"]= LiveStatus.FINISHED
            updates["elipsedBeforeRes"] = s.toClock().elipsedTime(ServerClock.now())
            updates["runStatedAt"] = null
        }else if(s.hostUid==uid){
            val next = nextHost(remaining)!!
            updates["hostUid"] = next.uid
            updates["participants.${next.uid}.role"] = LiveRole.HOST
        }
        tx.update(ref,updates)
    }


    suspend fun heartbeat(code: String, uid: String) {
        doc(code).update("participants.$uid.lastSeen", FieldValue.serverTimestamp()).await()
    }

    suspend fun calibrateClock(code: String, uid: String) {
        val sent = System.currentTimeMillis()
        heartbeat(code, uid)
        val received = System.currentTimeMillis()
        val snap = doc(code).get(Source.SERVER).await()
        val serverTime = snap.toObject(LiveSession::class.java)
            ?.participants?.get(uid)?.lastSeen?.toDate()?.time ?: return
        ServerClock.calibrate(serverTime, sent, received)
    }

    suspend fun dropIfStale(code:String,staleUid:String){
        val ref = doc(code)
        db.runTransaction { tx->
            val s =tx.get(ref).toObject(LiveSession::class.java)?:return@runTransaction null
            val p = s.participants[staleUid]?:return@runTransaction null
            val lastSeen = p.lastSeen?.toDate()?.time?:return@runTransaction null
            if(p.leftAt==null && ServerClock.now()-lastSeen > STALE_MS){applyLeave(tx,ref,s,staleUid)}
            null
        }.await()
    }
}