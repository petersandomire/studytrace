package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.live.ServerClock
import com.cs407.studytrace.Helpers.live.SessionCode
import com.cs407.studytrace.Helpers.notifications.TimerNotificationHelper
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.model.HEARTBEAT_MS
import com.cs407.studytrace.data.model.LiveRole
import com.cs407.studytrace.data.model.LiveSession
import com.cs407.studytrace.data.model.LiveStatus
import com.cs407.studytrace.data.model.Participant
import com.cs407.studytrace.data.model.STALE_MS
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.data.model.TimerClock
import com.cs407.studytrace.data.model.activePeople
import com.cs407.studytrace.data.model.joinOder
import com.cs407.studytrace.data.model.toClock
import com.cs407.studytrace.data.repository.LiveSessionRepository
import com.cs407.studytrace.data.repository.Me
import com.cs407.studytrace.data.repository.SessionRepository
import com.cs407.studytrace.data.repository.asLiveError
import com.cs407.studytrace.data.repository.liveAppScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant


/**
 * This is the data class that allows the SessionViewModel to update the UI
 */
data class SessionState(
    // A list of sessions to be displayed
    val sessions: List<Session> = emptyList(),
    // Indicates whether the sessions are being loaded or not
    val isLoading: Boolean = false,
    // Stores error messages if any occur
    val error: String? = null,
    // Number of seconds remaining on the timer
    val secondsRemaining: Int = 0,
    // CITE: In Milestone 2, Gemini suggested adding a field for the duration of the timer ring
    val ringSeconds: Int = 0,
    // Indicates whether the timer is running or not
    val timerRunning: Boolean = false,
    val live:LiveUi?=null,
    val liveBusy: Boolean =false,
)

/** What the screens need to draw a joint session. Not a Firestore class, so getters are fine. */
data class LiveUi(
    val code: String,
    val title: String,
    val status: String,
    val people: List<Participant>, // still in the session, in join order
    val hostUid: String,
    val myUid: String,
) {
    val amHost: Boolean get() = hostUid == myUid
    val canControl: Boolean get() = people.any { it.uid == myUid && it.role != LiveRole.MEMBER }
    val hostName: String get() = people.firstOrNull { it.uid == hostUid }?.name ?: ""
}

/** One-off things to tell the user. The screens show them as snackbars. */
sealed interface LiveEvent {
    data class Joined(val name: String) : LiveEvent
    data class Left(val name: String) : LiveEvent
    data class NewHost(val name: String, val isMe: Boolean) : LiveEvent
    data class Paused(val by: String) : LiveEvent
    data class Resumed(val by: String) : LiveEvent
    data object ControlGiven : LiveEvent
    data object ControlTaken : LiveEvent
    data object Dropped : LiveEvent
}

/** Kept after leaving, so the saved Session can say who you studied with. */
data class JointSummary(val code: String, val partnerNames: List<String>)

/**
 * This is the main viewmodel class that manages the app's database repository for the saved
 * sessions
 */
class SessionViewModel(application: Application) : AndroidViewModel(application) {
    // The user's unique repository
    private val repository: SessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)

    // Update UI state via stateflow
    private val _uiState = MutableStateFlow(SessionState())
    val uiState = _uiState.asStateFlow()

    // CITE Google Gemini suggested using a timerJob to indicate when the timer needs to be safely reset
    private var timerJob: Job? = null

    // The course list being watched, so reopening a course doesn't start a second copy
    private var sessionsJob: Job? = null

    // Create a notificationHelper that posts the notifications
    private val timerWorker: TimerNotificationHelper = TimerNotificationHelper(getApplication())

    // Always update the repository's sessions by syncing from the database
    init {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    /**
     * Display all the user's sessions from the database repository by newest to oldest
     */
    fun loadSessions(courseId: String) {
        // Verify that the courseId is valid
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to loadSessions() in SessionViewModel!")
            return
        }

        // Only show the signed-in user's sessions, even if other accounts used this phone
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(error = "No user was signed in while loading sessions in SessionViewModel!")
            return
        }

        sessionsJob?.cancel()
        sessionsJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                // Fetch the sessions from the course from newest to oldest
                repository.getSessions(courseId, userId).collect { sessionList ->
                    _uiState.value = _uiState.value.copy(
                        sessions = sessionList.sortedByDescending { it.startedAtMillis },
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                // Stopped on purpose (a newer loadSessions call took over), not an error
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Add a session to a user's specific course, including the title and associated photos
     */
    fun addSession(courseId: String, userId: String, title: String, photoUrls: List<String>) {
        if (courseId.isBlank() || userId.isBlank() || title.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Invalid arguments while being passed to addSession() in SessionViewModel!")
            return
        }

        // Create a new session, save the session in the repository, update the UI
        viewModelScope.launch {
            // CITE: After implementing this on my own and asking Gemini for any potential issue
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val newSession = Session(
                    courseId = courseId,
                    userId = userId,
                    title = title,
                    createdAt = Instant.now().toString(),
                    photoUrls = photoUrls
                )
                repository.saveSession(newSession)
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Remove a session from the repository, update the UI
     */
    fun deleteSession(session: Session) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                repository.deleteSession(session)
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Consistently retrieve sessions stored in the database to be displayed to the UI
     */
    fun syncUnsyncedSessions() {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    /**
     * In error-handling, clear error if properly handled and UI needs to persist
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private  var clock = TimerClock()
    private var now:()->Long = System::currentTimeMillis

    /**
     * This method calculates the total time the user enters by converting to secondes, and then
     * notifications are silenced.
     */
    fun startTimer(hours: Int, minutes: Int) {
        // Limit the hours to 23 or less, do not allow negative inputs
        if (hours < 0 || hours > 23) {
            _uiState.value = _uiState.value.copy(error = "The hours entered must be nonnegative and less than or equal to 24!")
            return
        }

        // Limit the minutes to 59 or less, do not allow negative inputs
        if (minutes < 0 || minutes > 59) {
            _uiState.value = _uiState.value.copy(error = "The minutes entered must be nonnegative and less than or equal to 60!")
            return
        }

        /* CITE: Gemini suggested converting the minutes and the hours into total seconds so that
         * it is much easier to convert the seconds into minutes, hours, and seconds while
         * displaying the timer. */
        val totalSeconds = (hours * 60 * 60) + (minutes * 60)

        // Before starting the timer, make sure the existing worker is cancelled
        timerJob?.cancel()
        clock = TimerClock(plannedSec = totalSeconds).resume(now())
        // Update the UI
        _uiState.value = _uiState.value.copy(
            secondsRemaining = totalSeconds,
            ringSeconds = totalSeconds,
            timerRunning = true,
            error = null
        )

        timerWorker.turnOnDnd()
        runTicker()
    }

    private fun runTicker(){
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val tickerStart = now()
            var bannerShown = false
            while(isActive && clock.isRunning){
                val remaining = clock.remainingTime(now())
                _uiState.update {
                    it.copy(secondsRemaining = remaining, timerRunning = true)
                }
                if(remaining==0){
                    onCountdownFinished()
                    break
                }
                if(!bannerShown && now()-tickerStart>=3000L){
                    timerWorker.showNotification(formatTime())
                    bannerShown = true
                }
                delay(250L)
            }
        }
    }

    private fun onCountdownFinished(){
        if(livecode!=null) leaveLiveSession()
        clock = clock.pause(now())
        _uiState.update {
            it.copy(secondsRemaining = 0, timerRunning = false)
        }
        timerWorker.showTimerCompleteNotification()
        timerWorker.turnOffDnd()
    }

    /**
     * When the pause button is pressed, this method executes.
     */
    fun pauseTimer() {
        // CITE: Gemini reminded Nick to cancel the current job safely
        timerJob?.cancel()
        clock=clock.pause(now())
        // Turn off do not disturb and cancel any pending notifications
        timerWorker.turnOffDnd()
        timerWorker.cancelNotification()
        _uiState.value = _uiState.value.copy(secondsRemaining = clock.remainingTime(now()), timerRunning = false)
    }

    /**
     * Starts the countdown again from where it was paused.
     */
    fun resumeTimer() {
        if(clock.isRunning|| clock.remainingTime(now())<=0) return
        clock = clock.resume(now())
        _uiState.update { it.copy(timerRunning = true, error = null) }
        timerWorker.turnOnDnd()
        runTicker()
    }

    /**
     * Executed when the reset button for the timer is reset.
     */
    fun resetTimer() {
        if(livecode!=null) leaveLiveSession()
        // Remove existing timer notification helper, if it exists
        timerJob?.cancel()
        clock = TimerClock()
        // Turn off do not disturb, and cancel any pending notifications
        timerWorker.turnOffDnd()
        timerWorker.cancelNotification()
        _uiState.value = _uiState.value.copy(secondsRemaining = 0, ringSeconds = 0, timerRunning = false)
    }

    /**
     * Format the time to be displayed on the UI screen
     */
    fun formatTime(): String {
        // Convert the hours and minutes into seconds
        val currentTime = _uiState.value.secondsRemaining
        val hours = currentTime / 3600
        val minutes = (currentTime % 3600) / 60
        val seconds = (currentTime % 3600) % 60

        // CITE: Gemini gave Nick the time formatting string to display
        return if (hours == 0) {
            String.format("%02d:%02d", minutes, seconds)
        } else {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        }
    }

    private val liveRepo = LiveSessionRepository()
    private var livecode: String?=null
    private var lastLive : LiveSession?=null
    private var leftOnPurpose =false
    private val liveJobs = mutableListOf<Job>()

    private val _liveEvents = MutableSharedFlow<LiveEvent>(extraBufferCapacity = 16)
    val liveEvent = _liveEvents.asSharedFlow()

    var jointSummary: JointSummary?=null
    private set
    private fun me(): Me?{
        val user = FirebaseAuth.getInstance().currentUser?: return null
        return Me(user.uid,user.displayName?.takeIf { it.isNotBlank() }?:"John Doe")
    }

    private fun showError(message: String)=_uiState.update { it.copy(error = message) }
    private fun setBusy(busy: Boolean)=_uiState.update { it.copy(liveBusy = busy) }

    fun hostLiveSession(title: String,hours: Int,minutes: Int,onCreated:(code: String)->Unit){
        val me = me()?:return showError("Sign in to host")
        val planned = hours*3600+ minutes*60
        if(planned<=0) return showError("Pick valid session length")
        viewModelScope.launch {
            setBusy(true)
            try{
                val code = liveRepo.create(me,title,planned)
                attach(code,me.uid)
                onCreated(code)
            }catch(e: Exception){
                showError(e.asLiveError()?.message?:"Couldnt create session, Check your connection")
            }finally {
                setBusy(false)
            }
        }
    }

    fun joinLiveSession(rawCode: String,onJoined:(code:String)->Unit){
        val me = me()?:return showError("Sign in to join")
        val code = SessionCode.normalise(rawCode)?:return showError("Codes are 6 letter/number,like KQ9E23")
        viewModelScope.launch {
            setBusy(true)
            try{
                liveRepo.join(me,code)
                attach(code,me.uid)
                onJoined(code)
            }catch(e: Exception){
                showError(e.asLiveError()?.message?:"Couldnt create session, Check your connection")
            }finally {
                setBusy(false)
            }
        }
    }



    private fun attach(code: String,myUid: String){
        detach()
        livecode = code
        lastLive = null
        leftOnPurpose= false
        jointSummary=null
        now= ServerClock::now

        liveJobs += viewModelScope.launch { runCatching { liveRepo.calibrateClock(code, myUid) } }
        liveJobs+=viewModelScope.launch {
            while(isActive){
                delay(HEARTBEAT_MS)
                sweepStalePeople(code,myUid)
            }
        }
        liveJobs += viewModelScope.launch {
            liveRepo.observe(code)
                .catch { showError("Lost the connection to the joint session.") }
                .collect { s -> if (s != null) onSnapshot(s, myUid) }
        }
        liveJobs += viewModelScope.launch {
            while (isActive) {
                delay(HEARTBEAT_MS)
                runCatching { liveRepo.heartbeat(code, myUid) }
            }
        }

    }

    private fun detach() {
        liveJobs.forEach { it.cancel() }
        liveJobs.clear()
        livecode = null
    }

    private suspend fun sweepStalePeople(code: String, myUid: String) {
        val s = lastLive ?: return
        if (s.status == LiveStatus.FINISHED) return
        val nowMs = ServerClock.now()
        fun isStale(p: Participant) = p.lastSeen?.let { nowMs - it.toDate().time > STALE_MS } ?: false

        val people = s.activePeople()

        // Only one phone sweeps, so 9 phones don't all run the same transaction
        val sweeper = people.firstOrNull { !isStale(it) } ?: return
        if (sweeper.uid != myUid) return

        people.filter { isStale(it) }.forEach { runCatching { liveRepo.dropIfStale(code, it.uid) } }
    }
    private fun onSnapshot(s: LiveSession,myUid: String){
        val old = lastLive
        lastLive= s
        emitEvents(old,s,myUid)
        val mine = s.participants[myUid]
        if(mine?.leftAt!=null && !leftOnPurpose){
            rememberPartners(myUid)
            freezeAndDetach()
            _liveEvents.tryEmit(LiveEvent.Dropped)
            return
        }

        applyClock(s.toClock())
        _uiState.update {
            it.copy(
                ringSeconds = s.plannedSec,
                live = LiveUi(s.code,s.title,s.status,s.activePeople(),s.hostUid,myUid)
            )
        }
    }

    //Makes this phone's timer match the shared one. The only place a joint timer changes.
    private fun applyClock(newClock:TimerClock){
        val wasRunning = clock.isRunning
        clock = newClock
        _uiState.update {
            it.copy(secondsRemaining = clock.remainingTime(now()), timerRunning = clock.isRunning)
        }
        if(clock.isRunning && !wasRunning){
            timerWorker.turnOnDnd()
            runTicker()
        }
        if(!clock.isRunning && wasRunning){
            timerJob?.cancel()
            timerWorker.turnOffDnd()
            timerWorker.cancelNotification()
        }
    }

    private fun emitEvents(old: LiveSession?, new: LiveSession, myUid: String) {
        if (old == null) return
        fun name(uid: String) = new.participants[uid]?.name ?: old.participants[uid]?.name ?: "John Doe"

        val wasIn = old.activePeople().map { it.uid }.toSet()
        val isIn = new.activePeople().map { it.uid }.toSet()
        (isIn - wasIn).filter { it != myUid }.forEach { _liveEvents.tryEmit(LiveEvent.Joined(name(it))) }

        // At 0:00 everyone leaves at once, so don't show a wave of "left" messages
        if (clock.remainingTime(now()) > 0) {
            (wasIn - isIn).filter { it != myUid }.forEach { _liveEvents.tryEmit(LiveEvent.Left(name(it))) }
        }

        if (old.hostUid != new.hostUid && new.hostUid in isIn) {
            _liveEvents.tryEmit(LiveEvent.NewHost(name(new.hostUid), isMe = new.hostUid == myUid))
        }

        val oldRole = old.participants[myUid]?.role
        val newRole = new.participants[myUid]?.role
        if (oldRole == LiveRole.MEMBER && newRole == LiveRole.CONTROLLER) _liveEvents.tryEmit(LiveEvent.ControlGiven)
        if (oldRole == LiveRole.CONTROLLER && newRole == LiveRole.MEMBER) _liveEvents.tryEmit(LiveEvent.ControlTaken)
        if (new.lastActionBy != myUid) {
            if (old.status == LiveStatus.RUNNING && new.status == LiveStatus.PAUSED) {
                _liveEvents.tryEmit(LiveEvent.Paused(name(new.lastActionBy)))
            }
            if (old.status == LiveStatus.PAUSED && new.status == LiveStatus.RUNNING) {
                _liveEvents.tryEmit(LiveEvent.Resumed(name(new.lastActionBy)))
            }
        }
    }





    fun onPauseTapped() {
        val code = livecode ?: return pauseTimer()
        liveAction { uid -> liveRepo.pause(code, uid) }
    }

    fun onResumeTapped() {
        val code = livecode ?: return resumeTimer()
        liveAction { uid -> liveRepo.resume(code, uid) }
    }

    fun startLiveSession() {
        val code = livecode ?: return
        liveAction { uid -> liveRepo.start(code, uid) }
    }

    fun setControl(targetUid: String, allowed: Boolean) {
        val code = livecode ?: return
        liveAction { uid -> liveRepo.setControl(code, uid, targetUid, allowed) }
    }

    /** Sends one action. The screen changes when the snapshot comes back, not here. */
    private fun liveAction(block: suspend (myUid: String) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        viewModelScope.launch {
            setBusy(true)
            try {
                block(uid)
            } catch (e: Exception) {
                showError(e.asLiveError()?.message ?: "That didn't go through. Check your connection and try again.")
            } finally {
                setBusy(false)
            }
        }
    }


    fun leaveLiveSession():Int{
        val code = livecode ?: return clock.studiedTime(now())
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val studied = clock.studiedTime(now())
        rememberPartners(uid)
        leftOnPurpose=true
        freezeAndDetach()

        if(uid!= null) liveAppScope.launch{
            runCatching { liveRepo.leave(code,uid) }
        }
        return studied
    }

    private fun rememberPartners(myUid: String?) {
        val s = lastLive ?: return
        val names = s.participants.values
            .filter { it.uid != myUid }
            .sortedWith(joinOder)
            .map { it.name }
        jointSummary = JointSummary(s.code, names)
    }

    /** Stops listening and keeps the timer paused on this phone's own clock. */
    private fun freezeAndDetach() {
        detach()
        timerJob?.cancel()
        clock = TimerClock(clock.plannedSec, clock.elipsedTime(now()), runStatedAt = null)
        now = System::currentTimeMillis
        timerWorker.turnOffDnd()
        timerWorker.cancelNotification()
        _uiState.update {
            it.copy(timerRunning = false, secondsRemaining = clock.remainingTime(now()), live = null)
        }
    }



    /**
     * Updates the time displayed in the progress ring
     */
    fun updateRingPreviewTime(hours: Int, minutes: Int) {
        /* CITE: Gemini suggested implementing a new method in SessionViewModel to update the time
         * on the timer ring when the user enters in the values - Nick */
        if (!_uiState.value.timerRunning) {
            // If the hours and minutes are out of bounds, let 0 seconds be displayed
            if ((hours < 0 || hours >= 24) || (minutes < 0 || minutes >= 60)) {
                val totalSeconds = 0
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            } else {
                // Consistently update UI state based on time
                val totalSeconds = (hours * 60 * 60) + (minutes * 60)
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            }
        }
    }

    /**
     * Saves a finished session for the signed-in user, then calls onSaved
     */
    fun saveCompletedSession(
        courseId: String,
        title: String,
        startedAtMillis: Long,
        plannedSeconds: Int,
        studiedSeconds: Int,
        photoUrls: List<String> = emptyList(),
        onSaved: (Session) -> Unit
    ) {
        // Verify that a valid courseId is passed to this method
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to saveCompletedSession() in SessionViewModel!")
            return
        }

        // Get the user's ID via Firebase authentication
        val userId = FirebaseAuth.getInstance().currentUser?.uid

        // Verify that a valid userID is passed to this method
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(error = "No user was signed in while saving a session in SessionViewModel!")
            return
        }

        val joint = jointSummary
        // Build the session record from the timer results
        val newSession = Session(
            courseId = courseId,
            userId = userId,
            title = title,
            createdAt = Instant.now().toString(),
            startedAtMillis = startedAtMillis,
            durationSeconds = studiedSeconds.toLong(),
            plannedSeconds = plannedSeconds.toLong(),
            photoUrls = photoUrls,
            jointCode = joint?.code?:"",
            partnerNames = joint?.partnerNames?.map { it.replace(","," ") }?:emptyList()
        )

        // Show a loading state while saving
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        // Save a session in the database repository, and cancel any existing timer notificationHelpers
        viewModelScope.launch {
            try {
                val savedSession = repository.saveSession(newSession)
                timerJob?.cancel()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    timerRunning = false
                )
                onSaved(savedSession)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Saving the session failed in SessionViewModel!",
                    isLoading = false
                )
            }
        }
    }

    /**
     * When the viewModel is destroyed, clear all notification helpers
     */
    override fun onCleared() {
        if(livecode!=null) leaveLiveSession()
        /* CITE: Gemini also suggested implementing on onCleared() method when the SessionViewModel
         * is destroyed */
        super.onCleared()
        timerWorker.turnOffDnd()
    }
}
