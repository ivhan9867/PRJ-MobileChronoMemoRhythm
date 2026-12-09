package com.example.data

import android.content.Context
import androidx.core.net.toUri
import com.example.R
import com.example.model.ClassAssignmentItem
import com.example.model.ClassScheduleItem
import com.example.model.CourseItem
import com.example.model.NoteItem
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

object ClassInviteLinkHelper {
    const val WEB_HOST = "capydence.app"
    const val JOIN_PATH = "/kelas/join"
    const val SCHEME = "capydence"

    fun buildShareUrl(code: String): String {
        val clean = normalizeCode(code)
        return "$SCHEME://kelas/join?code=$clean"
    }

    fun buildAppDeepLink(code: String): String {
        val clean = normalizeCode(code)
        return "$SCHEME://kelas/join?code=$clean"
    }

    fun buildShareMessage(course: CourseItem): String {
        val cleanCode = normalizeCode(course.code)
        return buildString {
            appendLine("Gabung ke Circle Kelas \"${course.name}\" di Capydence!")
            appendLine("Pengajar: ${course.teacher}")
            appendLine("Kode Kelas: $cleanCode")
            appendLine()
            appendLine("Cara gabung:")
            appendLine("1. Buka aplikasi Capydence > tab Kelas > Gabung Kelas")
            appendLine("2. Masukkan kode $cleanCode (atau tempel seluruh pesan ini / bagikan pesan ini ke Capydence)")
            append("Link cepat aplikasi: ${buildAppDeepLink(cleanCode)}")
        }
    }

    fun normalizeCode(raw: String): String {
        return raw.trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9_-]"), "")
            .take(24)
    }

    fun extractInviteCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""

        // 1. Check URLs inside raw text (capydence://, chronomemo://, or https://)
        val urlMatch = Regex("(https?://[^\\s]+|capydence://[^\\s]+|chronomemo://[^\\s]+)", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (urlMatch != null) {
            try {
                val uri = urlMatch.value.toUri()
                val codeParam = uri.getQueryParameter("code")
                if (!codeParam.isNullOrBlank()) {
                    return normalizeCode(codeParam)
                }
                val lastSeg = uri.lastPathSegment
                if (!lastSeg.isNullOrBlank() && !lastSeg.equals("join", ignoreCase = true)) {
                    return normalizeCode(lastSeg)
                }
            } catch (_: Throwable) {
                val queryRegex = Regex("[?&]code=([A-Za-z0-9_-]{3,24})", RegexOption.IGNORE_CASE)
                queryRegex.find(urlMatch.value)?.groupValues?.getOrNull(1)?.let {
                    return normalizeCode(it)
                }
            }
        }

        // 2. Check explicit "Kode Kelas: XXX" or "Code: XXX" in pasted share text
        val labeledMatch = Regex("(?:Kode\\s*Kelas|Class\\s*Code|Kode)\\s*[:=]\\s*([A-Za-z0-9_-]{3,24})", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (labeledMatch != null) {
            return normalizeCode(labeledMatch.groupValues[1])
        }

        // 3. Direct code
        return normalizeCode(trimmed)
    }

    fun isValidCode(code: String): Boolean {
        return code.length in 3..24 && Regex("^[A-Z0-9_-]+$").matches(code)
    }
}

data class RemoteClassRoom(
    val classId: String,
    val localId: Long,
    val code: String,
    val name: String,
    val teacher: String,
    val color: String,
    val creatorUid: String,
    val memberUids: List<String>,
    val memberNames: Map<String, String>,
    val adminUids: List<String> = emptyList(),
    val memberPhotos: Map<String, String> = emptyMap(),
    val memberBanners: Map<String, String> = emptyMap(),
    val assignmentIds: List<String>,
    val scheduleIds: List<String>,
    val noteIds: List<String>,
    val pinnedNotice: String = "",
    val activeFocusUids: Map<String, Long> = emptyMap(),
    val activeFocusTopic: String = "",
    val classCheersCount: Int = 0,
    val cardThemeId: String = "class_blueprint"
) {
    fun toCourseItem(): CourseItem = CourseItem(
        id = localId,
        name = name,
        teacher = teacher,
        color = color,
        code = code,
        remoteId = classId,
        creatorUid = creatorUid,
        memberUids = memberUids,
        memberNames = memberNames,
        adminUids = adminUids,
        memberPhotos = memberPhotos,
        memberBanners = memberBanners,
        pinnedNotice = pinnedNotice,
        activeFocusUids = activeFocusUids,
        activeFocusTopic = activeFocusTopic,
        classCheersCount = classCheersCount,
        cardThemeId = cardThemeId
    )
}

data class RemoteClassAssignment(
    val itemId: String,
    val classId: String,
    val localId: Long,
    val title: String,
    val description: String,
    val dueDate: String,
    val dueTime: String,
    val sharedBy: String,
    val createdByUid: String,
    val priority: String,
    val label: String,
    val reminderMinutesBefore: Int?,
    val completedByUids: List<String>,
    val memberUids: List<String>
) {
    fun toDomain(courseLocalId: Long, currentUid: String): ClassAssignmentItem = ClassAssignmentItem(
        id = localId,
        courseId = courseLocalId,
        title = title,
        description = description,
        dueDate = dueDate,
        dueTime = dueTime,
        completed = currentUid in completedByUids,
        sharedBy = sharedBy,
        priority = priority,
        label = label,
        imageUri = null,
        reminderMinutesBefore = reminderMinutesBefore,
        remoteId = itemId,
        remoteClassId = classId,
        createdByUid = createdByUid,
        completedByUids = completedByUids
    )
}

data class RemoteClassSchedule(
    val itemId: String,
    val classId: String,
    val localId: Long,
    val title: String,
    val dayOrDate: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val sharedBy: String,
    val createdByUid: String,
    val type: String,
    val isOnline: Boolean,
    val mapsUrl: String?,
    val onlineMeetingUrl: String?,
    val reminderMinutesBefore: Int?,
    val repeatInterval: Int,
    val repeatUnit: String,
    val recurrenceGroupId: String?,
    val memberUids: List<String>
) {
    fun toDomain(courseLocalId: Long): ClassScheduleItem = ClassScheduleItem(
        id = localId,
        courseId = courseLocalId,
        title = title,
        dayOrDate = dayOrDate,
        startTime = startTime,
        endTime = endTime,
        room = room,
        sharedBy = sharedBy,
        type = type,
        isOnline = isOnline,
        mapsUrl = mapsUrl,
        onlineMeetingUrl = onlineMeetingUrl,
        imageUri = null,
        reminderMinutesBefore = reminderMinutesBefore,
        repeatInterval = repeatInterval,
        repeatUnit = repeatUnit,
        linkedEventId = null,
        recurrenceGroupId = recurrenceGroupId,
        remoteId = itemId,
        remoteClassId = classId,
        createdByUid = createdByUid
    )
}

data class RemoteClassNote(
    val itemId: String,
    val classId: String,
    val localId: Long,
    val title: String,
    val body: String,
    val label: String,
    val color: String,
    val pinned: Boolean,
    val links: List<String>,
    val sharedBy: String,
    val createdByUid: String,
    val createdAtDate: String,
    val updatedAtDate: String,
    val memberUids: List<String>
) {
    fun toDomain(courseLocalId: Long): NoteItem = NoteItem(
        id = localId,
        title = title,
        body = body,
        label = label,
        color = color,
        pinned = pinned,
        courseId = courseLocalId,
        createdAt = createdAtDate,
        updatedAt = updatedAtDate,
        images = emptyList(),
        videos = emptyList(),
        audios = emptyList(),
        links = links,
        remoteId = itemId,
        remoteClassId = classId,
        sharedBy = sharedBy,
        createdByUid = createdByUid
    )
}

class ClassFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(FirestoreProvider.get(context))

    fun observeUserClasses(uid: String): Flow<List<RemoteClassRoom>> = callbackFlow {
        val registration = db.collection(CLASSES_COLLECTION)
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, CLASSES_COLLECTION)
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { it.toRemoteClassRoom() }.orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    fun observeClassAssignments(classId: String, uid: String): Flow<List<RemoteClassAssignment>> = callbackFlow {
        val path = "$CLASSES_COLLECTION/$classId/$ASSIGNMENTS_SUBCOLLECTION"
        val registration = db.collection(CLASSES_COLLECTION)
            .document(classId)
            .collection(ASSIGNMENTS_SUBCOLLECTION)
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { it.toRemoteClassAssignment() }.orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    fun observeClassSchedules(classId: String, uid: String): Flow<List<RemoteClassSchedule>> = callbackFlow {
        val path = "$CLASSES_COLLECTION/$classId/$SCHEDULES_SUBCOLLECTION"
        val registration = db.collection(CLASSES_COLLECTION)
            .document(classId)
            .collection(SCHEDULES_SUBCOLLECTION)
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { it.toRemoteClassSchedule() }.orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    fun observeClassNotes(classId: String, uid: String): Flow<List<RemoteClassNote>> = callbackFlow {
        val path = "$CLASSES_COLLECTION/$classId/$NOTES_SUBCOLLECTION"
        val registration = db.collection(CLASSES_COLLECTION)
            .document(classId)
            .collection(NOTES_SUBCOLLECTION)
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { it.toRemoteClassNote() }.orEmpty()
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun createClass(
        uid: String,
        displayName: String,
        name: String,
        rawCode: String = "",
        color: String = "indigo",
        localId: Long = System.currentTimeMillis().coerceAtLeast(1L)
    ): Result<RemoteClassRoom> = withContext(Dispatchers.IO) {
        try {
            val safeName = name.trim().take(100)
            if (safeName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Nama kelas wajib diisi"))
            }
            val safeTeacher = displayName.trim().ifBlank { "Pengguna" }.take(80)
            val safeColor = if (color in listOf("indigo", "teal", "amber")) color else "indigo"

            val requestedCode = ClassInviteLinkHelper.normalizeCode(rawCode)
            val finalCode = when {
                rawCode.isBlank() -> generateUniqueInviteCode()
                ClassInviteLinkHelper.isValidCode(requestedCode) -> requestedCode
                else -> return@withContext Result.failure(
                    IllegalArgumentException("Kode kelas harus 3–24 karakter huruf, angka, '-' atau '_'")
                )
            }

            val inviteRef = db.collection(INVITES_COLLECTION).document(finalCode)
            val existingInvite = inviteRef.get().await()
            if (existingInvite.exists()) {
                return@withContext Result.failure(
                    IllegalStateException("Kode kelas $finalCode sudah digunakan. Gunakan kode lain.")
                )
            }

            val classId = "cls_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)

            val classData = mapOf(
                "classId" to classId,
                "localId" to localId,
                "code" to finalCode,
                "name" to safeName,
                "teacher" to safeTeacher,
                "color" to safeColor,
                "creatorUid" to uid,
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to safeTeacher),
                "assignmentIds" to emptyList<String>(),
                "scheduleIds" to emptyList<String>(),
                "noteIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val inviteData = mapOf(
                "code" to finalCode,
                "classId" to classId,
                "className" to safeName,
                "teacher" to safeTeacher,
                "color" to safeColor,
                "creatorUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(classRef, classData)
                batch.set(inviteRef, inviteData)
            }.await()

            Result.success(
                RemoteClassRoom(
                    classId = classId,
                    localId = localId,
                    code = finalCode,
                    name = safeName,
                    teacher = safeTeacher,
                    color = safeColor,
                    creatorUid = uid,
                    memberUids = listOf(uid),
                    memberNames = mapOf(uid to safeTeacher),
                    assignmentIds = emptyList(),
                    scheduleIds = emptyList(),
                    noteIds = emptyList()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, CLASSES_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun joinClassByCodeOrLink(
        uid: String,
        displayName: String,
        rawCodeOrLink: String
    ): Result<RemoteClassRoom> = withContext(Dispatchers.IO) {
        val code = ClassInviteLinkHelper.extractInviteCode(rawCodeOrLink)
        if (!ClassInviteLinkHelper.isValidCode(code)) {
            return@withContext Result.failure(
                IllegalArgumentException("Kode atau tautan undangan kelas tidak valid.")
            )
        }

        val invitePath = "$INVITES_COLLECTION/$code"
        try {
            val inviteSnap = db.collection(INVITES_COLLECTION).document(code).get().await()
            if (!inviteSnap.exists()) {
                return@withContext Result.failure(
                    NoSuchElementException("Kelas dengan kode $code tidak ditemukan.")
                )
            }
            val classId = inviteSnap.getString("classId").orEmpty()
            if (classId.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Data undangan kelas tidak lengkap."))
            }

            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val safeName = displayName.trim().ifBlank { "Anggota" }.take(100)

            // Check if caller is already a member (if so, get() succeeds directly)
            val existingMemberSnap = try {
                classRef.get().await()
            } catch (_: Exception) {
                null
            }

            val joinedSnap = if (existingMemberSnap != null && existingMemberSnap.exists()) {
                existingMemberSnap
            } else {
                classRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "memberNames.$uid" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                classRef.get().await()
            }

            val room = joinedSnap.toRemoteClassRoom()
                ?: return@withContext Result.failure(IllegalStateException("Gagal membaca data kelas."))

            syncMembershipOnExistingSubItems(classId, uid, room)
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, invitePath)
            Result.failure(e)
        }
    }

    suspend fun getClassById(classId: String): Result<RemoteClassRoom> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId"
        try {
            val snap = db.collection(CLASSES_COLLECTION).document(classId).get().await()
            val room = snap.toRemoteClassRoom()
                ?: return@withContext Result.failure(NoSuchElementException("Kelas tidak ditemukan"))
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private suspend fun syncMembershipOnExistingSubItems(
        classId: String,
        uid: String,
        room: RemoteClassRoom
    ) = coroutineScope {
        val classRef = db.collection(CLASSES_COLLECTION).document(classId)
        val assignmentJobs = room.assignmentIds.map { itemId ->
            async {
                runCatching {
                    classRef.collection(ASSIGNMENTS_SUBCOLLECTION).document(itemId)
                        .update("memberUids", FieldValue.arrayUnion(uid)).await()
                }
            }
        }
        val scheduleJobs = room.scheduleIds.map { itemId ->
            async {
                runCatching {
                    classRef.collection(SCHEDULES_SUBCOLLECTION).document(itemId)
                        .update("memberUids", FieldValue.arrayUnion(uid)).await()
                }
            }
        }
        val noteJobs = room.noteIds.map { itemId ->
            async {
                runCatching {
                    classRef.collection(NOTES_SUBCOLLECTION).document(itemId)
                        .update("memberUids", FieldValue.arrayUnion(uid)).await()
                }
            }
        }
        (assignmentJobs + scheduleJobs + noteJobs).awaitAll()
    }

    suspend fun leaveClass(uid: String, classId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId"
        try {
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val snap = classRef.get().await()
            if (!snap.exists()) return@withContext Result.success(Unit)

            val room = snap.toRemoteClassRoom() ?: return@withContext Result.success(Unit)
            if (room.memberUids.size <= 1 && uid in room.memberUids) {
                coroutineScope {
                    room.assignmentIds.map { id ->
                        async { runCatching { classRef.collection(ASSIGNMENTS_SUBCOLLECTION).document(id).delete().await() } }
                    }.awaitAll()
                    room.scheduleIds.map { id ->
                        async { runCatching { classRef.collection(SCHEDULES_SUBCOLLECTION).document(id).delete().await() } }
                    }.awaitAll()
                    room.noteIds.map { id ->
                        async { runCatching { classRef.collection(NOTES_SUBCOLLECTION).document(id).delete().await() } }
                    }.awaitAll()
                }
                if (room.creatorUid == uid) {
                    runCatching { db.collection(INVITES_COLLECTION).document(room.code).delete().await() }
                }
                classRef.delete().await()
            } else {
                coroutineScope {
                    room.assignmentIds.map { id ->
                        async {
                            runCatching {
                                classRef.collection(ASSIGNMENTS_SUBCOLLECTION).document(id)
                                    .update(
                                        mapOf(
                                            "memberUids" to FieldValue.arrayRemove(uid),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                            }
                        }
                    }.awaitAll()
                    room.scheduleIds.map { id ->
                        async {
                            runCatching {
                                classRef.collection(SCHEDULES_SUBCOLLECTION).document(id)
                                    .update(
                                        mapOf(
                                            "memberUids" to FieldValue.arrayRemove(uid),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                            }
                        }
                    }.awaitAll()
                    room.noteIds.map { id ->
                        async {
                            runCatching {
                                classRef.collection(NOTES_SUBCOLLECTION).document(id)
                                    .update(
                                        mapOf(
                                            "memberUids" to FieldValue.arrayRemove(uid),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                            }
                        }
                    }.awaitAll()
                }
                classRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "memberNames.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createAssignment(
        classId: String,
        uid: String,
        sharedBy: String,
        localId: Long,
        title: String,
        description: String,
        dueDate: String,
        dueTime: String,
        priority: String,
        label: String,
        reminderMinutesBefore: Int?
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemId = "asg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$CLASSES_COLLECTION/$classId/$ASSIGNMENTS_SUBCOLLECTION/$itemId"
        try {
            val memberUids = fetchCurrentMemberUids(classId, uid)
            val data = mutableMapOf<String, Any>(
                "classId" to classId,
                "localId" to localId.coerceAtLeast(1L),
                "title" to title.trim().ifBlank { "Tugas Kelas" }.take(150),
                "description" to description.trim().take(2000),
                "dueDate" to dueDate.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "dueTime" to dueTime.trim().ifBlank { "23:59" }.take(16),
                "sharedBy" to sharedBy.trim().ifBlank { "Anggota" }.take(80),
                "createdByUid" to uid,
                "priority" to normalizePriority(priority),
                "label" to label.trim().ifBlank { "Kelas" }.take(40),
                "completedByUids" to emptyList<String>(),
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reminderMinutesBefore != null) {
                data["reminderMinutesBefore"] = reminderMinutesBefore.coerceIn(0, 10080)
            }
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(ASSIGNMENTS_SUBCOLLECTION).document(itemId)
            db.runBatch { batch ->
                batch.set(itemRef, data)
                batch.update(
                    classRef,
                    mapOf(
                        "assignmentIds" to FieldValue.arrayUnion(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssignment(
        classId: String,
        itemId: String,
        title: String,
        description: String,
        dueDate: String,
        dueTime: String,
        priority: String,
        label: String,
        reminderMinutesBefore: Int?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$ASSIGNMENTS_SUBCOLLECTION/$itemId"
        try {
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "Tugas Kelas" }.take(150),
                "description" to description.trim().take(2000),
                "dueDate" to dueDate.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "dueTime" to dueTime.trim().ifBlank { "23:59" }.take(16),
                "priority" to normalizePriority(priority),
                "label" to label.trim().ifBlank { "Kelas" }.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reminderMinutesBefore != null) {
                updates["reminderMinutesBefore"] = reminderMinutesBefore.coerceIn(0, 10080)
            } else {
                updates["reminderMinutesBefore"] = FieldValue.delete()
            }
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .collection(ASSIGNMENTS_SUBCOLLECTION)
                .document(itemId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAssignmentCompletion(
        classId: String,
        itemId: String,
        uid: String,
        completed: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$ASSIGNMENTS_SUBCOLLECTION/$itemId"
        try {
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .collection(ASSIGNMENTS_SUBCOLLECTION)
                .document(itemId)
                .update(
                    mapOf(
                        "completedByUids" to if (completed) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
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

    suspend fun deleteAssignment(classId: String, itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$ASSIGNMENTS_SUBCOLLECTION/$itemId"
        try {
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(ASSIGNMENTS_SUBCOLLECTION).document(itemId)
            itemRef.delete().await()
            runCatching {
                classRef.update(
                    mapOf(
                        "assignmentIds" to FieldValue.arrayRemove(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createSchedule(
        classId: String,
        uid: String,
        sharedBy: String,
        localId: Long,
        title: String,
        dayOrDate: String,
        startTime: String,
        endTime: String,
        room: String,
        type: String,
        isOnline: Boolean,
        mapsUrl: String?,
        onlineMeetingUrl: String?,
        reminderMinutesBefore: Int?,
        repeatInterval: Int,
        repeatUnit: String,
        recurrenceGroupId: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemId = "sch_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$CLASSES_COLLECTION/$classId/$SCHEDULES_SUBCOLLECTION/$itemId"
        try {
            val memberUids = fetchCurrentMemberUids(classId, uid)
            val safeUnit = normalizeRepeatUnit(repeatInterval, repeatUnit)
            val safeInterval = if (safeUnit == "NONE") 0 else repeatInterval.coerceIn(1, 99)
            val data = mutableMapOf<String, Any>(
                "classId" to classId,
                "localId" to localId.coerceAtLeast(1L),
                "title" to title.trim().ifBlank { "Jadwal Kelas" }.take(150),
                "dayOrDate" to dayOrDate.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "startTime" to startTime.trim().ifBlank { "08:00" }.take(16),
                "endTime" to endTime.trim().ifBlank { "09:00" }.take(16),
                "room" to room.trim().take(300),
                "sharedBy" to sharedBy.trim().ifBlank { "Anggota" }.take(80),
                "createdByUid" to uid,
                "type" to type.trim().ifBlank { "Kelas" }.take(40),
                "isOnline" to isOnline,
                "repeatInterval" to safeInterval,
                "repeatUnit" to safeUnit,
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            mapsUrl?.trim()?.takeIf { it.isNotBlank() }?.let { data["mapsUrl"] = it.take(500) }
            onlineMeetingUrl?.trim()?.takeIf { it.isNotBlank() }?.let { data["onlineMeetingUrl"] = it.take(500) }
            reminderMinutesBefore?.let { data["reminderMinutesBefore"] = it.coerceIn(0, 10080) }
            recurrenceGroupId?.trim()?.takeIf { it.isNotBlank() }?.let { data["recurrenceGroupId"] = it.take(128) }

            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(SCHEDULES_SUBCOLLECTION).document(itemId)
            db.runBatch { batch ->
                batch.set(itemRef, data)
                batch.update(
                    classRef,
                    mapOf(
                        "scheduleIds" to FieldValue.arrayUnion(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSchedule(
        classId: String,
        itemId: String,
        title: String,
        dayOrDate: String,
        startTime: String,
        endTime: String,
        room: String,
        type: String,
        isOnline: Boolean,
        mapsUrl: String?,
        onlineMeetingUrl: String?,
        reminderMinutesBefore: Int?,
        repeatInterval: Int,
        repeatUnit: String,
        recurrenceGroupId: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$SCHEDULES_SUBCOLLECTION/$itemId"
        try {
            val safeUnit = normalizeRepeatUnit(repeatInterval, repeatUnit)
            val safeInterval = if (safeUnit == "NONE") 0 else repeatInterval.coerceIn(1, 99)
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "Jadwal Kelas" }.take(150),
                "dayOrDate" to dayOrDate.trim().ifBlank { CMRDefaults.toDateKey() }.take(32),
                "startTime" to startTime.trim().ifBlank { "08:00" }.take(16),
                "endTime" to endTime.trim().ifBlank { "09:00" }.take(16),
                "room" to room.trim().take(300),
                "type" to type.trim().ifBlank { "Kelas" }.take(40),
                "isOnline" to isOnline,
                "repeatInterval" to safeInterval,
                "repeatUnit" to safeUnit,
                "updatedAt" to FieldValue.serverTimestamp(),
                "mapsUrl" to (mapsUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500) ?: FieldValue.delete()),
                "onlineMeetingUrl" to (onlineMeetingUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500) ?: FieldValue.delete()),
                "reminderMinutesBefore" to (reminderMinutesBefore?.coerceIn(0, 10080) ?: FieldValue.delete()),
                "recurrenceGroupId" to (recurrenceGroupId?.trim()?.takeIf { it.isNotBlank() }?.take(128) ?: FieldValue.delete())
            )
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .collection(SCHEDULES_SUBCOLLECTION)
                .document(itemId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(classId: String, itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$SCHEDULES_SUBCOLLECTION/$itemId"
        try {
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(SCHEDULES_SUBCOLLECTION).document(itemId)
            itemRef.delete().await()
            runCatching {
                classRef.update(
                    mapOf(
                        "scheduleIds" to FieldValue.arrayRemove(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createClassNote(
        classId: String,
        uid: String,
        sharedBy: String,
        localId: Long,
        title: String,
        body: String,
        label: String,
        color: String,
        pinned: Boolean,
        links: List<String>,
        dateStr: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemId = "not_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$CLASSES_COLLECTION/$classId/$NOTES_SUBCOLLECTION/$itemId"
        try {
            val memberUids = fetchCurrentMemberUids(classId, uid)
            val safeDate = dateStr.trim().ifBlank { CMRDefaults.toDateKey() }.take(40)
            val data = mapOf<String, Any>(
                "classId" to classId,
                "localId" to localId.coerceAtLeast(1L),
                "title" to title.trim().take(200),
                "body" to body.trim().take(10000),
                "label" to label.trim().ifBlank { "Kelas" }.take(40),
                "color" to color.trim().ifBlank { "lavender" }.take(20),
                "pinned" to pinned,
                "links" to links.map { it.trim() }.filter { it.isNotBlank() }.take(20),
                "sharedBy" to sharedBy.trim().ifBlank { "Anggota" }.take(80),
                "createdByUid" to uid,
                "createdAtDate" to safeDate,
                "updatedAtDate" to safeDate,
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(NOTES_SUBCOLLECTION).document(itemId)
            db.runBatch { batch ->
                batch.set(itemRef, data)
                batch.update(
                    classRef,
                    mapOf(
                        "noteIds" to FieldValue.arrayUnion(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(itemId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClassNote(
        classId: String,
        itemId: String,
        title: String,
        body: String,
        label: String,
        color: String,
        pinned: Boolean,
        links: List<String>,
        updatedAtDate: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$NOTES_SUBCOLLECTION/$itemId"
        try {
            val updates = mapOf<String, Any>(
                "title" to title.trim().take(200),
                "body" to body.trim().take(10000),
                "label" to label.trim().ifBlank { "Kelas" }.take(40),
                "color" to color.trim().ifBlank { "lavender" }.take(20),
                "pinned" to pinned,
                "links" to links.map { it.trim() }.filter { it.isNotBlank() }.take(20),
                "updatedAtDate" to updatedAtDate.trim().ifBlank { CMRDefaults.toDateKey() }.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .collection(NOTES_SUBCOLLECTION)
                .document(itemId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberAdminRole(
        classId: String,
        targetUid: String,
        makeAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId"
        try {
            val op = if (makeAdmin) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .update(
                    mapOf(
                        "adminUids" to op,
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

    suspend fun updateMemberProfileCard(
        classId: String,
        uid: String,
        displayName: String,
        photoUrl: String?,
        bannerId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId"
        try {
            val updates = mutableMapOf<String, Any>(
                "memberNames.$uid" to displayName.trim().ifBlank { "Anggota" },
                "memberBanners.$uid" to bannerId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                updates["memberPhotos.$uid"] = photoUrl
            }
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePinnedNotice(classId: String, notice: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId"
        try {
            db.collection(CLASSES_COLLECTION)
                .document(classId)
                .update(
                    mapOf(
                        "pinnedNotice" to notice.trim(),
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

    suspend fun deleteClassNote(classId: String, itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val path = "$CLASSES_COLLECTION/$classId/$NOTES_SUBCOLLECTION/$itemId"
        try {
            val classRef = db.collection(CLASSES_COLLECTION).document(classId)
            val itemRef = classRef.collection(NOTES_SUBCOLLECTION).document(itemId)
            itemRef.delete().await()
            runCatching {
                classRef.update(
                    mapOf(
                        "noteIds" to FieldValue.arrayRemove(itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun fetchCurrentMemberUids(classId: String, fallbackUid: String): List<String> {
        return try {
            val snap = db.collection(CLASSES_COLLECTION).document(classId).get().await()
            val list = (snap.get("memberUids") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (fallbackUid in list) list else (list + fallbackUid).distinct()
        } catch (e: FirebaseFirestoreException) {
            listOf(fallbackUid)
        } catch (_: Exception) {
            listOf(fallbackUid)
        }
    }

    private suspend fun generateUniqueInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(5) {
            val suffix = (1..4).map { alphabet.random() }.joinToString("")
            val candidate = "KLS$suffix"
            val exists = runCatching {
                db.collection(INVITES_COLLECTION).document(candidate).get().await().exists()
            }.getOrDefault(false)
            if (!exists) return candidate
        }
        return "KLS" + UUID.randomUUID().toString().replace("-", "").uppercase(Locale.US).take(6)
    }

    private fun normalizePriority(priority: String): String {
        return if (priority in listOf("Tinggi", "Sedang", "Rendah")) priority else "Sedang"
    }

    private fun normalizeRepeatUnit(repeatInterval: Int, repeatUnit: String): String {
        if (repeatInterval <= 0) return "NONE"
        val upper = repeatUnit.uppercase(Locale.US)
        return if (upper in listOf("NONE", "DAY", "WEEK", "MONTH", "YEAR")) upper else "NONE"
    }

    private fun DocumentSnapshot.toRemoteClassRoom(): RemoteClassRoom? {
        val cId = getString("classId") ?: id
        val name = getString("name") ?: return null
        val code = getString("code") ?: return null
        val memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val rawNames = get("memberNames") as? Map<*, *>
        val memberNames = rawNames?.entries
            ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? String)?.let { value -> key to value } } }
            ?.toMap()
            ?: emptyMap()
        val adminUids = (get("adminUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val rawPhotos = get("memberPhotos") as? Map<*, *>
        val memberPhotos = rawPhotos?.entries
            ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? String)?.let { value -> key to value } } }
            ?.toMap()
            ?: emptyMap()
        val rawBanners = get("memberBanners") as? Map<*, *>
        val memberBanners = rawBanners?.entries
            ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? String)?.let { value -> key to value } } }
            ?.toMap()
            ?: emptyMap()
        val rawFocus = get("activeFocusUids") as? Map<*, *>
        val activeFocusUids = rawFocus?.entries
            ?.mapNotNull { (k, v) ->
                val key = k as? String ?: return@mapNotNull null
                val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
                key to ts
            }
            ?.toMap()
            ?: emptyMap()
        return RemoteClassRoom(
            classId = cId,
            localId = getLong("localId") ?: kotlin.math.abs(cId.hashCode().toLong()).coerceAtLeast(1L),
            code = code,
            name = name,
            teacher = getString("teacher") ?: "Pengajar",
            color = getString("color") ?: "indigo",
            creatorUid = getString("creatorUid") ?: "",
            memberUids = memberUids,
            memberNames = memberNames,
            adminUids = adminUids,
            memberPhotos = memberPhotos,
            memberBanners = memberBanners,
            assignmentIds = (get("assignmentIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            scheduleIds = (get("scheduleIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            noteIds = (get("noteIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            pinnedNotice = getString("pinnedNotice") ?: "",
            activeFocusUids = activeFocusUids,
            activeFocusTopic = getString("activeFocusTopic") ?: "",
            classCheersCount = (getLong("classCheersCount") ?: 0L).toInt(),
            cardThemeId = getString("cardThemeId") ?: "class_blueprint"
        )
    }

    suspend fun updateClassCardTheme(classId: String, themeId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            db.collection(CLASSES_COLLECTION).document(classId).update(
                mapOf(
                    "cardThemeId" to themeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleClassFocusPresence(
        classId: String,
        uid: String,
        isActive: Boolean,
        topic: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isActive) {
                updates["activeFocusUids.$uid"] = System.currentTimeMillis()
                if (topic.isNotBlank()) updates["activeFocusTopic"] = topic.take(80)
            } else {
                updates["activeFocusUids.$uid"] = FieldValue.delete()
            }
            db.collection(CLASSES_COLLECTION).document(classId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementClassCheer(classId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            db.collection(CLASSES_COLLECTION).document(classId).update(
                mapOf(
                    "classCheersCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toRemoteClassAssignment(): RemoteClassAssignment? {
        val cId = getString("classId") ?: return null
        val title = getString("title") ?: return null
        return RemoteClassAssignment(
            itemId = id,
            classId = cId,
            localId = getLong("localId") ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L),
            title = title,
            description = getString("description") ?: "",
            dueDate = getString("dueDate") ?: "",
            dueTime = getString("dueTime") ?: "23:59",
            sharedBy = getString("sharedBy") ?: "Anggota",
            createdByUid = getString("createdByUid") ?: "",
            priority = getString("priority") ?: "Sedang",
            label = getString("label") ?: "Kelas",
            reminderMinutesBefore = getLong("reminderMinutesBefore")?.toInt(),
            completedByUids = (get("completedByUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        )
    }

    private fun DocumentSnapshot.toRemoteClassSchedule(): RemoteClassSchedule? {
        val cId = getString("classId") ?: return null
        val title = getString("title") ?: return null
        return RemoteClassSchedule(
            itemId = id,
            classId = cId,
            localId = getLong("localId") ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L),
            title = title,
            dayOrDate = getString("dayOrDate") ?: "",
            startTime = getString("startTime") ?: "08:00",
            endTime = getString("endTime") ?: "09:00",
            room = getString("room") ?: "",
            sharedBy = getString("sharedBy") ?: "Anggota",
            createdByUid = getString("createdByUid") ?: "",
            type = getString("type") ?: "Kelas",
            isOnline = getBoolean("isOnline") ?: false,
            mapsUrl = getString("mapsUrl"),
            onlineMeetingUrl = getString("onlineMeetingUrl"),
            reminderMinutesBefore = getLong("reminderMinutesBefore")?.toInt(),
            repeatInterval = (getLong("repeatInterval") ?: 0L).toInt(),
            repeatUnit = getString("repeatUnit") ?: "NONE",
            recurrenceGroupId = getString("recurrenceGroupId"),
            memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        )
    }

    private fun DocumentSnapshot.toRemoteClassNote(): RemoteClassNote? {
        val cId = getString("classId") ?: return null
        return RemoteClassNote(
            itemId = id,
            classId = cId,
            localId = getLong("localId") ?: kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L),
            title = getString("title") ?: "",
            body = getString("body") ?: "",
            label = getString("label") ?: "Kelas",
            color = getString("color") ?: "lavender",
            pinned = getBoolean("pinned") ?: false,
            links = (get("links") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            sharedBy = getString("sharedBy") ?: "Anggota",
            createdByUid = getString("createdByUid") ?: "",
            createdAtDate = getString("createdAtDate") ?: "",
            updatedAtDate = getString("updatedAtDate") ?: "",
            memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        )
    }

    companion object {
        const val CLASSES_COLLECTION = "classes"
        const val INVITES_COLLECTION = "class_invites"
        const val ASSIGNMENTS_SUBCOLLECTION = "assignments"
        const val SCHEDULES_SUBCOLLECTION = "schedules"
        const val NOTES_SUBCOLLECTION = "notes"
    }
}
