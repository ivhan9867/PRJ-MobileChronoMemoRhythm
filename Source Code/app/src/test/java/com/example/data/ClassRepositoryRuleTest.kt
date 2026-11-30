package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class ClassRepositoryRuleTest : FirestoreEmulatorTestBase() {

    private fun uniqueSuffix(): String =
        UUID.randomUUID().toString().replace("-", "").uppercase().take(6)

    @Test
    fun createClass_and_joinViaShareLink_syncsSharedItemsAcrossUsers() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repo = ClassFirestoreRepository(firestore)
        val code = "KLS${uniqueSuffix()}"

        val createdRoom = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createClass(
                uid = aliceUid,
                displayName = "Alice",
                name = "Fisika Multiuser",
                rawCode = code,
                color = "indigo"
            ).getOrThrow()
        }
        assertEquals(code, createdRoom.code)
        assertTrue(aliceUid in createdRoom.memberUids)

        // Alice creates an assignment, schedule, and note before Bob joins
        val assignmentId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createAssignment(
                classId = createdRoom.classId,
                uid = aliceUid,
                sharedBy = "Alice",
                localId = 101L,
                title = "Laporan Gelombang",
                description = "Kumpulkan PDF",
                dueDate = "2026-11-25",
                dueTime = "23:59",
                priority = "Tinggi",
                label = "Kelas",
                reminderMinutesBefore = 30
            ).getOrThrow()
        }
        val scheduleId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createSchedule(
                classId = createdRoom.classId,
                uid = aliceUid,
                sharedBy = "Alice",
                localId = 201L,
                title = "Kuliah Fisika",
                dayOrDate = "2026-11-22",
                startTime = "08:00",
                endTime = "10:00",
                room = "Lab Fisika",
                type = "Kelas",
                isOnline = false,
                mapsUrl = "https://www.google.com/maps/search/?api=1&query=Lab+Fisika",
                onlineMeetingUrl = null,
                reminderMinutesBefore = 10,
                repeatInterval = 1,
                repeatUnit = "WEEK",
                recurrenceGroupId = "grp_$code"
            ).getOrThrow()
        }
        val noteId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createClassNote(
                classId = createdRoom.classId,
                uid = aliceUid,
                sharedBy = "Alice",
                localId = 301L,
                title = "Catatan Bab 3",
                body = "Superposisi gelombang",
                label = "Kelas",
                color = "sky",
                pinned = false,
                links = listOf("https://example.com/materi"),
                dateStr = "2026-11-13"
            ).getOrThrow()
        }

        // Verify share link extraction works for HTTPS URL and custom scheme
        val httpsLink = ClassInviteLinkHelper.buildShareUrl(code)
        val deepLink = ClassInviteLinkHelper.buildAppDeepLink(code)
        assertEquals(code, ClassInviteLinkHelper.extractInviteCode(httpsLink))
        assertEquals(code, ClassInviteLinkHelper.extractInviteCode(deepLink))

        // Bob signs in and joins via the share link
        val bobUid = signInTestUser(BOB_EMAIL)
        val bobRoom = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.joinClassByCodeOrLink(bobUid, "Bob", httpsLink).getOrThrow()
        }
        assertEquals(createdRoom.classId, bobRoom.classId)
        assertTrue(bobUid in bobRoom.memberUids)

        // Bob observes the class and all 3 shared sub-items in real time
        val bobClasses = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserClasses(bobUid).first { list -> list.any { it.classId == createdRoom.classId } }
        }
        assertTrue(bobClasses.any { it.classId == createdRoom.classId })

        val bobAssignments = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeClassAssignments(createdRoom.classId, bobUid)
                .first { list -> list.any { it.itemId == assignmentId } }
        }
        assertEquals("Laporan Gelombang", bobAssignments.first { it.itemId == assignmentId }.title)

        val bobSchedules = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeClassSchedules(createdRoom.classId, bobUid)
                .first { list -> list.any { it.itemId == scheduleId } }
        }
        assertEquals("Kuliah Fisika", bobSchedules.first { it.itemId == scheduleId }.title)

        val bobNotes = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeClassNotes(createdRoom.classId, bobUid)
                .first { list -> list.any { it.itemId == noteId } }
        }
        assertEquals("Catatan Bab 3", bobNotes.first { it.itemId == noteId }.title)

        // Bob edits the shared assignment and marks it complete for himself
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.updateAssignment(
                classId = createdRoom.classId,
                itemId = assignmentId,
                title = "Laporan Gelombang (Revisi)",
                description = "PDF + video",
                dueDate = "2026-11-26",
                dueTime = "20:00",
                priority = "Sedang",
                label = "Praktikum",
                reminderMinutesBefore = null
            ).getOrThrow()
            repo.toggleAssignmentCompletion(createdRoom.classId, assignmentId, bobUid, true).getOrThrow()
        }

        val updatedBobAssignments = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeClassAssignments(createdRoom.classId, bobUid)
                .first { list -> list.any { it.itemId == assignmentId && it.title == "Laporan Gelombang (Revisi)" } }
        }
        val edited = updatedBobAssignments.first { it.itemId == assignmentId }
        assertTrue(bobUid in edited.completedByUids)
        assertFalse(aliceUid in edited.completedByUids)

        // Bob leaves the class cleanly
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.leaveClass(bobUid, createdRoom.classId).getOrThrow()
        }
        val remainingForBob = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserClasses(bobUid).first { list -> list.none { it.classId == createdRoom.classId } }
        }
        assertFalse(remainingForBob.any { it.classId == createdRoom.classId })
    }

    @Test
    fun getClassById_nonMemberCrossUser_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val repo = ClassFirestoreRepository(firestore)
        val room = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createClass(aliceUid, "Alice", "Kelas Privat", "PRIV${uniqueSuffix()}").getOrThrow()
        }

        signInTestUser(CHARLIE_EMAIL)
        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.getClassById(room.classId)
        }
        assertTrue(result.isFailure)
        val fsException = result.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(fsException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException?.code)
    }

    @Test
    fun observeUserClasses_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = ClassFirestoreRepository(firestore)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeUserClasses("anonymous_guest").first()
            }
            fail("Expected PERMISSION_DENIED when observing classes unauthenticated")
        } catch (e: Exception) {
            val fsException = e.unwrapFirestoreException()
            assertNotNull("Expected nested FirebaseFirestoreException, got $e", fsException)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice_cmr@test.com"
        const val BOB_EMAIL = "bob_cmr@test.com"
        const val CHARLIE_EMAIL = "charlie_cmr@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
