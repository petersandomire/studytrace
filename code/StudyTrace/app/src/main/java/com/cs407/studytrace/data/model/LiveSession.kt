package com.cs407.studytrace.data.model

import com.google.firebase.Timestamp

const val MAX_PEOPLE = 10
const val HEARTBEAT_MS = 30_000L   // how often each phone says "still here"
const val STALE_MS = 90_000L       // 3 missed heartbeats = treated as gone

object LiveStatus {
    const val LOBBY = "lobby"
    const val RUNNING = "running"
    const val PAUSED = "paused"
    const val FINISHED = "finished"
}

object LiveRole {
    const val HOST = "host"
    const val CONTROLLER = "controller" // given pause/resume by the host
    const val MEMBER = "member"
}

data class LiveSession(
    val code: String = "",
    val hostUid: String = "",
    val title: String = "",
    val status: String = LiveStatus.LOBBY,
    val plannedSec: Int = 0,
    val elipsedBeforeRes: Long = 0L,
    val runStatedAt: Timestamp? = null,
    val lastActionBy: String = "",
    val lastAction: String = "",
    val participants: Map<String, Participant> = emptyMap(),
    val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
)

data class Participant(
    val uid: String = "",
    val name: String = "",
    val role: String = LiveRole.MEMBER,
    val joinedAt: Timestamp? = null,
    val lastSeen: Timestamp? = null,
    val leftAt: Timestamp? = null,
)

// Earliest joiner first, uid breaks the tie
val joinOder: Comparator<Participant> = compareBy<Participant>(
    {it.joinedAt?.toDate()?.time ?: Long.MAX_VALUE},{it.uid}
)

fun LiveSession.canControl(uid:String):Boolean{
    val p = participants[uid]?:return false
    return p.leftAt==null && (p.role== LiveRole.HOST || p.role== LiveRole.CONTROLLER)
}

//ppl in the session, in order of join
fun LiveSession.activePeople():List<Participant> = participants.values.filter { it.leftAt == null }.sortedWith(joinOder  )

//shared doc as the same TimerClock the solo timer uses
fun LiveSession.toClock(): TimerClock= TimerClock(
    plannedSec=plannedSec,
    elipsedBeforeRes = elipsedBeforeRes,
    runStatedAt = if(status== LiveStatus.RUNNING) runStatedAt?.toDate()?.time else null
)

//who becomes host : earliest joined contoller or earliest joined member
fun nextHost(remaining: List<Participant>): Participant?=
    remaining.filter { it.role== LiveRole.CONTROLLER }.minWithOrNull(joinOder)?: remaining.minWithOrNull(joinOder)