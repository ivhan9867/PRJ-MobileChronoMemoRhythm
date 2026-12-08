package com.example.data

import android.content.Context
import com.example.model.AgentMessageItem
import com.example.model.CalendarEventItem
import com.example.model.NoteItem
import com.example.model.SleepLogRecord
import com.example.model.SleepScheduleConfig
import com.example.model.StudyScheduleConfig
import com.example.model.StudySessionRecord
import com.example.model.TaskItem
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class DecodedSuggestedAgenda(
    val events: List<CalendarEventItem> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val isOfflineFallback: Boolean = false,
    val modelUsed: String? = null,
    val fallbackReason: String? = null
)

data class RemoteRhythmSummary(
    val sleepSchedule: SleepScheduleConfig,
    val studySchedule: StudyScheduleConfig,
    val sleepLogs: List<SleepLogRecord>,
    val studySessions: List<StudySessionRecord>
)

class UserFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(FirestoreProvider.get(context))

    suspend fun upsertUserProfile(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$USERS_COLLECTION/$uid"
        try {
            val safeName = displayName?.trim()?.ifBlank { "Pengguna" }?.take(100) ?: "Pengguna"
            val safeEmail = email?.trim()?.take(200) ?: ""
            val safePhoto = photoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
            val docRef = db.collection(USERS_COLLECTION).document(uid)
            val existing = runCatching { docRef.get().await() }.getOrNull()

            if (existing != null && existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) {
                    updates["photoUrl"] = safePhoto
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) {
                    payload["photoUrl"] = safePhoto
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- TAURUS AI AGENT MESSAGES ----------------

    fun observeAgentMessages(uid: String): Flow<List<AgentMessageItem>> = callbackFlow {
        val path = "$USERS_COLLECTION/$uid/$AGENT_MESSAGES_SUBCOLLECTION"
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .collection(AGENT_MESSAGES_SUBCOLLECTION)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toAgentMessageItem() }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveAgentMessage(uid: String, message: AgentMessageItem): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeDocId(message.id)
        val path = "$USERS_COLLECTION/$uid/$AGENT_MESSAGES_SUBCOLLECTION/$docId"
        try {
            val safeRole = if (message.role in listOf("user", "model", "system")) message.role else "user"
            val agendaJson = encodeSuggestedAgendaJson(
                events = message.suggestedEvents,
                tasks = message.suggestedTasks,
                isOfflineFallback = message.isOfflineFallback,
                modelUsed = message.modelUsed,
                fallbackReason = message.fallbackReason
            )
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to safeRole,
                "content" to message.text.take(10000),
                "applied" to message.applied,
                "clientTimestamp" to message.timestamp,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (agendaJson != null) {
                payload["suggestedAgendaJson"] = agendaJson
            }
            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(AGENT_MESSAGES_SUBCOLLECTION)
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAgentMessageApplied(uid: String, messageId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeDocId(messageId)
        val path = "$USERS_COLLECTION/$uid/$AGENT_MESSAGES_SUBCOLLECTION/$docId"
        try {
            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(AGENT_MESSAGES_SUBCOLLECTION)
                .document(docId)
                .update(
                    mapOf(
                        "applied" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAgentMessages(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$USERS_COLLECTION/$uid/$AGENT_MESSAGES_SUBCOLLECTION"
        try {
            val snap = db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(AGENT_MESSAGES_SUBCOLLECTION)
                .get()
                .await()
            if (!snap.isEmpty) {
                db.runBatch { batch ->
                    snap.documents.forEach { batch.delete(it.reference) }
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- PERSONAL EVENTS ----------------

    fun observePersonalEvents(uid: String): Flow<List<CalendarEventItem>> = callbackFlow {
        val path = "$USERS_COLLECTION/$uid/$EVENTS_SUBCOLLECTION"
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .collection(EVENTS_SUBCOLLECTION)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toPersonalEvent() }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun savePersonalEvent(uid: String, event: CalendarEventItem): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "ev_${event.id}"
        val path = "$USERS_COLLECTION/$uid/$EVENTS_SUBCOLLECTION/$docId"
        try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to event.id,
                "title" to event.title.trim().ifBlank { "Acara" }.take(200),
                "date" to event.date.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "time" to event.time.trim().ifBlank { "09:00" }.take(16),
                "endTime" to event.end.trim().ifBlank { "10:00" }.take(16),
                "location" to event.location.trim().take(300),
                "type" to event.type.trim().ifBlank { "Pribadi" }.take(40),
                "isOnline" to event.isOnline,
                "repeatInterval" to event.repeatInterval.coerceIn(0, 99),
                "repeatUnit" to event.repeatUnit.take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            event.source?.takeIf { it.isNotBlank() }?.let { payload["source"] = it.take(40) }
            event.mapsUrl?.takeIf { it.isNotBlank() }?.let { payload["mapsUrl"] = it.take(500) }
            event.onlineMeetingUrl?.takeIf { it.isNotBlank() }?.let { payload["onlineMeetingUrl"] = it.take(500) }
            event.reminderMinutesBefore?.let { payload["reminderMinutesBefore"] = it.coerceIn(0, 10080) }
            event.recurrenceGroupId?.takeIf { it.isNotBlank() }?.let { payload["recurrenceGroupId"] = it.take(128) }

            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(EVENTS_SUBCOLLECTION)
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalEvent(uid: String, eventId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "ev_$eventId"
        val path = "$USERS_COLLECTION/$uid/$EVENTS_SUBCOLLECTION/$docId"
        try {
            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(EVENTS_SUBCOLLECTION)
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- PERSONAL TASKS ----------------

    fun observePersonalTasks(uid: String): Flow<List<TaskItem>> = callbackFlow {
        val path = "$USERS_COLLECTION/$uid/$TASKS_SUBCOLLECTION"
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .collection(TASKS_SUBCOLLECTION)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toPersonalTask() }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun savePersonalTask(uid: String, task: TaskItem): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "tsk_${task.id}"
        val path = "$USERS_COLLECTION/$uid/$TASKS_SUBCOLLECTION/$docId"
        try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to task.id,
                "title" to task.title.trim().ifBlank { "Tugas" }.take(200),
                "description" to task.description.trim().take(2000),
                "label" to task.label.trim().ifBlank { "Pribadi" }.take(40),
                "time" to task.time.trim().ifBlank { "17:00" }.take(16),
                "done" to task.done,
                "priority" to task.priority.trim().ifBlank { "Sedang" }.take(20),
                "date" to task.date.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            task.createdFromNoteId?.let { payload["createdFromNoteId"] = it }
            task.reminderMinutesBefore?.let { payload["reminderMinutesBefore"] = it.coerceIn(0, 10080) }

            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(TASKS_SUBCOLLECTION)
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalTask(uid: String, taskId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "tsk_$taskId"
        val path = "$USERS_COLLECTION/$uid/$TASKS_SUBCOLLECTION/$docId"
        try {
            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(TASKS_SUBCOLLECTION)
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- PERSONAL NOTES ----------------

    fun observePersonalNotes(uid: String): Flow<List<NoteItem>> = callbackFlow {
        val path = "$USERS_COLLECTION/$uid/$NOTES_SUBCOLLECTION"
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .collection(NOTES_SUBCOLLECTION)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toPersonalNote() }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun savePersonalNote(uid: String, note: NoteItem): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "nt_${note.id}"
        val path = "$USERS_COLLECTION/$uid/$NOTES_SUBCOLLECTION/$docId"
        try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localId" to note.id,
                "title" to note.title.trim().take(200),
                "body" to note.body.take(10000),
                "label" to note.label.trim().ifBlank { "Pribadi" }.take(40),
                "color" to note.color.trim().ifBlank { "lavender" }.take(20),
                "pinned" to note.pinned,
                "links" to note.links.take(20).map { it.take(500) },
                "createdAtDate" to note.createdAt.ifBlank { CMRDefaults.toDateKey() }.take(40),
                "updatedAtDate" to note.updatedAt.ifBlank { CMRDefaults.toDateKey() }.take(40),
                "reminderEnabled" to note.reminderEnabled,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            note.noteTime?.takeIf { it.isNotBlank() }?.let { payload["noteTime"] = it.take(16) }

            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(NOTES_SUBCOLLECTION)
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalNote(uid: String, noteId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = "nt_$noteId"
        val path = "$USERS_COLLECTION/$uid/$NOTES_SUBCOLLECTION/$docId"
        try {
            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(NOTES_SUBCOLLECTION)
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- PERSONAL RHYTHM (SLEEP & STUDY) ----------------

    fun observeRhythmSummary(uid: String): Flow<RemoteRhythmSummary?> = callbackFlow {
        val path = "$USERS_COLLECTION/$uid/$RHYTHM_SUBCOLLECTION/$RHYTHM_SUMMARY_DOC"
        val registration = db.collection(USERS_COLLECTION)
            .document(uid)
            .collection(RHYTHM_SUBCOLLECTION)
            .document(RHYTHM_SUMMARY_DOC)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toRhythmSummary())
                } else {
                    trySend(null)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveRhythmSummary(
        uid: String,
        sleepSchedule: SleepScheduleConfig,
        studySchedule: StudyScheduleConfig,
        sleepLogs: List<SleepLogRecord>,
        studySessions: List<StudySessionRecord>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$USERS_COLLECTION/$uid/$RHYTHM_SUBCOLLECTION/$RHYTHM_SUMMARY_DOC"
        try {
            val sleepLogsJson = JSONArray().apply {
                sleepLogs.takeLast(30).forEach { log ->
                    put(
                        JSONObject().apply {
                            put("id", log.id)
                            put("date", log.date)
                            put("quality", log.quality)
                            put("durationHours", log.durationHours.toDouble())
                            put("trackedLive", log.trackedLive)
                        }
                    )
                }
            }.toString()

            val studySessionsJson = JSONArray().apply {
                studySessions.takeLast(60).forEach { s ->
                    put(
                        JSONObject().apply {
                            put("id", s.id)
                            put("date", s.date)
                            put("minutes", s.minutes)
                            put("subject", s.subject.take(100))
                        }
                    )
                }
            }.toString()

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "bedtime" to sleepSchedule.bedtime.take(16),
                "wakeTime" to sleepSchedule.wakeTime.take(16),
                "sleepDays" to sleepSchedule.days.take(7),
                "studySubject" to studySchedule.subject.take(100),
                "studyStartTime" to studySchedule.startTime.take(16),
                "focusMinutes" to studySchedule.focusMinutes.coerceIn(1, 180),
                "breakMinutes" to studySchedule.breakMinutes.coerceIn(0, 60),
                "dailyGoalMinutes" to studySchedule.dailyGoalMinutes.coerceIn(15, 720),
                "studyDays" to studySchedule.days.take(7),
                "sleepLogsJson" to sleepLogsJson.take(8000),
                "studySessionsJson" to studySessionsJson.take(12000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(RHYTHM_SUBCOLLECTION)
                .document(RHYTHM_SUMMARY_DOC)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- MAPPERS & CODECS ----------------

    private fun DocumentSnapshot.toAgentMessageItem(): AgentMessageItem? {
        val role = getString("role") ?: return null
        val content = getString("content") ?: return null
        val decoded = decodeSuggestedAgendaJson(getString("suggestedAgendaJson"))
        val ts = getLong("clientTimestamp")
            ?: getTimestamp("createdAt")?.toDate()?.time
            ?: System.currentTimeMillis()
        return AgentMessageItem(
            id = id,
            role = role,
            text = content,
            suggestedEvents = decoded.events,
            suggestedTasks = decoded.tasks,
            applied = getBoolean("applied") ?: false,
            isOfflineFallback = decoded.isOfflineFallback,
            modelUsed = decoded.modelUsed,
            fallbackReason = decoded.fallbackReason,
            timestamp = ts
        )
    }

    private fun DocumentSnapshot.toPersonalEvent(): CalendarEventItem? {
        val title = getString("title") ?: return null
        val date = getString("date") ?: return null
        val localId = getLong("localId")
            ?: id.removePrefix("ev_").toLongOrNull()
            ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L)
        return CalendarEventItem(
            id = localId,
            title = title,
            time = getString("time") ?: "09:00",
            end = getString("endTime") ?: "10:00",
            location = getString("location") ?: "",
            type = getString("type") ?: "Pribadi",
            date = date,
            source = getString("source"),
            isOnline = getBoolean("isOnline") ?: false,
            mapsUrl = getString("mapsUrl"),
            onlineMeetingUrl = getString("onlineMeetingUrl"),
            imageUri = null,
            reminderMinutesBefore = getLong("reminderMinutesBefore")?.toInt(),
            repeatInterval = (getLong("repeatInterval") ?: 0L).toInt(),
            repeatUnit = getString("repeatUnit") ?: "NONE",
            recurrenceGroupId = getString("recurrenceGroupId")
        )
    }

    private fun DocumentSnapshot.toPersonalTask(): TaskItem? {
        val title = getString("title") ?: return null
        val localId = getLong("localId")
            ?: id.removePrefix("tsk_").toLongOrNull()
            ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L)
        return TaskItem(
            id = localId,
            title = title,
            description = getString("description") ?: "",
            label = getString("label") ?: "Pribadi",
            time = getString("time") ?: "17:00",
            done = getBoolean("done") ?: false,
            priority = getString("priority") ?: "Sedang",
            date = getString("date") ?: CMRDefaults.toDateKey(),
            createdFromNoteId = getLong("createdFromNoteId"),
            imageUri = null,
            reminderMinutesBefore = getLong("reminderMinutesBefore")?.toInt()
        )
    }

    private fun DocumentSnapshot.toPersonalNote(): NoteItem? {
        val title = getString("title") ?: ""
        val body = getString("body") ?: ""
        val localId = getLong("localId")
            ?: id.removePrefix("nt_").toLongOrNull()
            ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L)
        @Suppress("UNCHECKED_CAST")
        val links = (get("links") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return NoteItem(
            id = localId,
            title = title,
            body = body,
            label = getString("label") ?: "Pribadi",
            color = getString("color") ?: "lavender",
            pinned = getBoolean("pinned") ?: false,
            courseId = null,
            createdAt = getString("createdAtDate") ?: CMRDefaults.toDateKey(),
            updatedAt = getString("updatedAtDate") ?: CMRDefaults.toDateKey(),
            noteTime = getString("noteTime"),
            reminderEnabled = getBoolean("reminderEnabled") ?: false,
            links = links
        )
    }

    private fun DocumentSnapshot.toRhythmSummary(): RemoteRhythmSummary? {
        val bedtime = getString("bedtime") ?: return null
        val wakeTime = getString("wakeTime") ?: return null
        @Suppress("UNCHECKED_CAST")
        val sleepDays = (get("sleepDays") as? List<*>)?.mapNotNull { it as? String }
            ?.ifEmpty { listOf("Sen", "Sel", "Rab", "Kam", "Jum") }
            ?: listOf("Sen", "Sel", "Rab", "Kam", "Jum")
        @Suppress("UNCHECKED_CAST")
        val studyDays = (get("studyDays") as? List<*>)?.mapNotNull { it as? String }
            ?.ifEmpty { listOf("Sen", "Rab", "Jum") }
            ?: listOf("Sen", "Rab", "Jum")

        val sleepLogs = runCatching {
            val arr = JSONArray(getString("sleepLogsJson") ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SleepLogRecord(
                    id = o.getLong("id"),
                    date = o.getString("date"),
                    quality = o.getInt("quality"),
                    durationHours = o.optDouble("durationHours", 0.0).toFloat(),
                    trackedLive = o.optBoolean("trackedLive", false)
                )
            }
        }.getOrDefault(emptyList())

        val studySessions = runCatching {
            val arr = JSONArray(getString("studySessionsJson") ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                StudySessionRecord(o.getLong("id"), o.getString("date"), o.getInt("minutes"), o.getString("subject"))
            }
        }.getOrDefault(emptyList())

        return RemoteRhythmSummary(
            sleepSchedule = SleepScheduleConfig(
                bedtime = bedtime,
                wakeTime = wakeTime,
                days = sleepDays
            ),
            studySchedule = StudyScheduleConfig(
                subject = getString("studySubject") ?: "Fokus Belajar",
                startTime = getString("studyStartTime") ?: "16:00",
                focusMinutes = (getLong("focusMinutes") ?: 25L).toInt().coerceIn(1, 180),
                breakMinutes = (getLong("breakMinutes") ?: 5L).toInt().coerceIn(0, 60),
                dailyGoalMinutes = (getLong("dailyGoalMinutes") ?: 120L).toInt().coerceIn(15, 720),
                days = studyDays
            ),
            sleepLogs = sleepLogs,
            studySessions = studySessions
        )
    }

    companion object {
        const val USERS_COLLECTION = "users"
        const val AGENT_MESSAGES_SUBCOLLECTION = "agent_messages"
        const val EVENTS_SUBCOLLECTION = "events"
        const val TASKS_SUBCOLLECTION = "tasks"
        const val NOTES_SUBCOLLECTION = "notes"
        const val RHYTHM_SUBCOLLECTION = "rhythm"
        const val RHYTHM_SUMMARY_DOC = "summary"
        const val MAX_SUGGESTED_JSON_LENGTH = 15000

        fun sanitizeDocId(raw: String): String {
            val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            return cleaned.ifBlank { "msg_${System.currentTimeMillis()}" }
        }

        fun encodeSuggestedAgendaJson(
            events: List<CalendarEventItem>,
            tasks: List<TaskItem>,
            isOfflineFallback: Boolean,
            modelUsed: String?,
            fallbackReason: String?
        ): String? {
            if (events.isEmpty() && tasks.isEmpty() && !isOfflineFallback && modelUsed == null && fallbackReason == null) {
                return null
            }
            val root = JSONObject()
            root.put("isOfflineFallback", isOfflineFallback)
            if (modelUsed != null) root.put("modelUsed", modelUsed)
            if (fallbackReason != null) root.put("fallbackReason", fallbackReason)

            if (events.isNotEmpty()) {
                val eArr = JSONArray()
                events.forEach { ev ->
                    val o = JSONObject()
                    o.put("id", ev.id)
                    o.put("title", ev.title)
                    o.put("date", ev.date)
                    o.put("time", ev.time)
                    o.put("end", ev.end)
                    o.put("location", ev.location)
                    o.put("type", ev.type)
                    if (ev.source != null) o.put("source", ev.source)
                    if (ev.replacesEventId != null) o.put("replacesEventId", ev.replacesEventId)
                    eArr.put(o)
                }
                root.put("events", eArr)
            }
            if (tasks.isNotEmpty()) {
                val tArr = JSONArray()
                tasks.forEach { t ->
                    val o = JSONObject()
                    o.put("id", t.id)
                    o.put("title", t.title)
                    o.put("description", t.description)
                    o.put("label", t.label)
                    o.put("time", t.time)
                    o.put("priority", t.priority)
                    o.put("date", t.date)
                    tArr.put(o)
                }
                root.put("tasks", tArr)
            }
            val serialized = root.toString()
            return if (serialized.length <= MAX_SUGGESTED_JSON_LENGTH) {
                serialized
            } else {
                // Trim oversized descriptions to stay strictly within Firestore rule bound (<= 15000 chars)
                JSONObject().apply {
                    put("isOfflineFallback", isOfflineFallback)
                    if (modelUsed != null) put("modelUsed", modelUsed)
                    if (fallbackReason != null) put("fallbackReason", fallbackReason)
                }.toString()
            }
        }

        fun decodeSuggestedAgendaJson(raw: String?): DecodedSuggestedAgenda {
            if (raw.isNullOrBlank()) return DecodedSuggestedAgenda()
            return try {
                val root = JSONObject(raw)
                val events = mutableListOf<CalendarEventItem>()
                val eArr = root.optJSONArray("events")
                if (eArr != null) {
                    for (i in 0 until eArr.length()) {
                        val o = eArr.getJSONObject(i)
                        events.add(
                            CalendarEventItem(
                                id = o.optLong("id", System.currentTimeMillis() + i),
                                title = o.optString("title", "Agenda"),
                                time = o.optString("time", "09:00"),
                                end = o.optString("end", "10:00"),
                                location = o.optString("location", ""),
                                type = o.optString("type", "Pribadi"),
                                date = o.optString("date", CMRDefaults.toDateKey()),
                                source = if (o.has("source") && !o.isNull("source")) o.getString("source") else "ai-agent",
                                replacesEventId = if (o.has("replacesEventId") && !o.isNull("replacesEventId")) o.optLong("replacesEventId").takeIf { it > 0L } else null
                            )
                        )
                    }
                }
                val tasks = mutableListOf<TaskItem>()
                val tArr = root.optJSONArray("tasks")
                if (tArr != null) {
                    for (i in 0 until tArr.length()) {
                        val o = tArr.getJSONObject(i)
                        tasks.add(
                            TaskItem(
                                id = o.optLong("id", System.currentTimeMillis() + 1000L + i),
                                title = o.optString("title", "Tugas"),
                                description = o.optString("description", ""),
                                label = o.optString("label", "Belajar"),
                                time = o.optString("time", "17:00"),
                                done = false,
                                priority = o.optString("priority", "Sedang"),
                                date = o.optString("date", CMRDefaults.toDateKey())
                            )
                        )
                    }
                }
                DecodedSuggestedAgenda(
                    events = events,
                    tasks = tasks,
                    isOfflineFallback = root.optBoolean("isOfflineFallback", false),
                    modelUsed = if (root.has("modelUsed") && !root.isNull("modelUsed")) root.getString("modelUsed") else null,
                    fallbackReason = if (root.has("fallbackReason") && !root.isNull("fallbackReason")) root.getString("fallbackReason") else null
                )
            } catch (_: Exception) {
                DecodedSuggestedAgenda()
            }
        }
    }
}
