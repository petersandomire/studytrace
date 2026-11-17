package com.cs407.studytrace

import android.app.Application
import com.cs407.studytrace.data.Sync.SyncScheduler
import com.google.firebase.auth.FirebaseAuth

class StudyTraceApplication: Application(){
    override  fun onCreate() {
        super.onCreate()
        SyncScheduler.syncPeriodic(this)
        SyncScheduler.canvasPeriodic(this)
        FirebaseAuth.getInstance().addAuthStateListener{
            auth-> if(auth.currentUser!=null){
                SyncScheduler.syncNOW(this)
            }
        }
    }
}