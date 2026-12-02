package com.cs407.studytrace.Helpers.live


/**
 * Phone clocks can be seconds or minutes off. runStartedAt is stamped by Firestore's
 * clock, so each phone measures its offset once and uses Firestore time from then on.
 */
object ServerClock{

    @Volatile
    private var offset = 0L
    fun now(): Long = System.currentTimeMillis()+offset

    fun calibrate(serverTime: Long,sentTime:Long,recievedTime: Long){ offset =serverTime-(sentTime+recievedTime)/2}

}