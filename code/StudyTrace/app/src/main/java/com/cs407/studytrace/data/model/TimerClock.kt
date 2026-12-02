package com.cs407.studytrace.data.model

/**
 * The timer described as facts instead of a ticking number.
 * Time left is always worked out from these values and "now", so it can't drift,
 * and two phones holding the same values show the same time.
 */
data class TimerClock (
    val plannedSec: Int =0,
    val elipsedBeforeRes :Long =0L,
    val runStatedAt : Long? = null,
){

    val isRunning: Boolean get() = runStatedAt!=null
    fun elipsedTime(now:Long): Long {
        val currRun = runStatedAt?.let { (now-it).coerceAtLeast(0L) }?:0L
        return (elipsedBeforeRes+currRun).coerceAtMost(plannedSec*1000L)
    }

    fun remainingTime(now:Long): Int {
        val leftTime = plannedSec*1000L -elipsedTime(now)
        return ((leftTime+999)/1000).toInt().coerceAtLeast(0)
    }

    fun studiedTime(now: Long): Int = (elipsedTime(now)/1000).toInt()

    fun pause(now: Long): TimerClock {
        if (!isRunning) {
            return this
        } else {
            return copy(elipsedBeforeRes = elipsedTime(now), runStatedAt = null)
        }
    }
    fun resume(now: Long): TimerClock =
        if (isRunning) this else copy(runStatedAt = now)
}