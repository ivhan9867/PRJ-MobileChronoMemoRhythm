package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object CMRDefaults {
    val tracks: List<TrackItem> = emptyList()

    private val idLocale: Locale = Locale.forLanguageTag("id-ID")

    private val isoDateFormatter: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val indonesianFormatters: ThreadLocal<MutableMap<String, SimpleDateFormat>> =
        object : ThreadLocal<MutableMap<String, SimpleDateFormat>>() {
            override fun initialValue(): MutableMap<String, SimpleDateFormat> = HashMap()
        }

    private fun getIndonesianFormatter(pattern: String): SimpleDateFormat {
        val map = indonesianFormatters.get() ?: HashMap<String, SimpleDateFormat>().also { indonesianFormatters.set(it) }
        return map.getOrPut(pattern) { SimpleDateFormat(pattern, idLocale) }
    }

    fun toDateKey(date: Date = Date()): String {
        val sdf = isoDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(date)
    }

    fun addDays(date: Date, amount: Int): Date {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.add(Calendar.DAY_OF_YEAR, amount)
        return cal.time
    }

    fun formatIndonesianDate(dateString: String, pattern: String = "EEEE, d MMMM yyyy"): String {
        return try {
            val sdfInput = isoDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdfInput.parse(dateString) ?: Date()
            getIndonesianFormatter(pattern).format(date)
        } catch (_: Exception) {
            dateString
        }
    }

    fun formatSecondsToTime(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun calculateSleepDurationMinutes(bedtime: String, wakeTime: String): Int {
        val bedParts = bedtime.trim().split(":")
        val wakeParts = wakeTime.trim().split(":")
        val bedH = bedParts.getOrNull(0)?.toIntOrNull() ?: 22
        val bedM = bedParts.getOrNull(1)?.toIntOrNull() ?: 0
        val wakeH = wakeParts.getOrNull(0)?.toIntOrNull() ?: 6
        val wakeM = wakeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val bedTotal = bedH * 60 + bedM
        val wakeTotal = wakeH * 60 + wakeM
        val diff = if (wakeTotal > bedTotal) wakeTotal - bedTotal else (24 * 60 - bedTotal) + wakeTotal
        return diff.coerceIn(0, 24 * 60)
    }

    fun formatSleepDuration(bedtime: String, wakeTime: String): String {
        val totalMinutes = calculateSleepDurationMinutes(bedtime, wakeTime)
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (mins == 0) "${hours}j" else "${hours}j ${mins}m"
    }

    fun reminderKey(type: String, targetId: Long?, dateKey: String): String {
        return "$type:${targetId ?: "none"}:$dateKey"
    }

    fun normalizeHHmm(raw: String, fallback: String = "09:00"): String {
        val parts = raw.trim().replace(".", ":").split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()
        return if (h != null && m != null && h in 0..23 && m in 0..59) {
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            fallback
        }
    }

    fun recurrenceOccurrenceCount(unit: String, interval: Int): Int {
        val safeInterval = interval.coerceAtLeast(1)
        return when (unit.uppercase(Locale.US)) {
            "DAY" -> (365 / safeInterval).coerceIn(2, 60)
            "WEEK" -> (104 / safeInterval).coerceIn(2, 52)
            "MONTH" -> (60 / safeInterval).coerceIn(2, 24)
            "YEAR" -> (20 / safeInterval).coerceIn(2, 10)
            else -> 1
        }
    }

    fun generateRecurringDates(startDate: String, interval: Int, unit: String): List<String> {
        val normalizedUnit = unit.uppercase(Locale.US)
        if (normalizedUnit == "NONE" || interval <= 0) return listOf(startDate)

        val calField = when (normalizedUnit) {
            "DAY" -> Calendar.DAY_OF_YEAR
            "WEEK" -> Calendar.WEEK_OF_YEAR
            "MONTH" -> Calendar.MONTH
            "YEAR" -> Calendar.YEAR
            else -> return listOf(startDate)
        }

        return try {
            val sdf = isoDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val baseDate = sdf.parse(startDate) ?: return listOf(startDate)
            val count = recurrenceOccurrenceCount(normalizedUnit, interval)
            val cal = Calendar.getInstance()
            (0 until count).map { step ->
                cal.time = baseDate
                if (step > 0) {
                    cal.add(calField, step * interval)
                }
                sdf.format(cal.time)
            }
        } catch (_: Exception) {
            listOf(startDate)
        }
    }

    fun formatRecurrenceLabel(repeatInterval: Int, repeatUnit: String): String? {
        if (repeatInterval <= 0) return null
        return when (repeatUnit.uppercase(Locale.US)) {
            "DAY" -> if (repeatInterval == 1) "Setiap hari" else "Setiap $repeatInterval hari"
            "WEEK" -> if (repeatInterval == 1) "Setiap minggu" else "Setiap $repeatInterval minggu"
            "MONTH" -> if (repeatInterval == 1) "Setiap bulan" else "Setiap $repeatInterval bulan"
            "YEAR" -> if (repeatInterval == 1) "Setiap tahun" else "Setiap $repeatInterval tahun"
            else -> null
        }
    }

    fun createInitialState(): CMRState {
        return CMRState(
            tasks = emptyList(),
            events = emptyList(),
            courses = emptyList(),
            classAssignments = emptyList(),
            classSchedules = emptyList(),
            notes = emptyList(),
            role = "Siswa",
            userName = "Pengguna",
            darkTheme = false,
            notificationsEnabled = true,
            unreadNotifications = 0,
            introSeen = false,
            timezone = "WIB",
            sleepSchedule = SleepScheduleConfig("22:00", "06:00", listOf("Sen", "Sel", "Rab", "Kam", "Jum")),
            sleepLogs = emptyList(),
            studySchedule = StudyScheduleConfig(
                subject = "Fokus Belajar",
                startTime = "16:00",
                focusMinutes = 25,
                breakMinutes = 5,
                days = listOf("Sen", "Rab", "Jum")
            ),
            studySessions = emptyList(),
            tracks = tracks,
            music = MusicPlayerState(trackIndex = 0, isPlaying = false, isStarted = false, seekSeconds = 0),
            seenTutorials = emptyList()
        )
    }
}

class CMRRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("cmr_state_v6", Context.MODE_PRIVATE)

    private fun JSONObject.optNullableString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() || get(key) is String } else null

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) runCatching { getLong(key) }.getOrNull() else null

    private fun JSONObject.optNullableInt(key: String, defaultWhenAbsent: Int? = null): Int? =
        if (has(key)) {
            if (isNull(key)) null else runCatching { getInt(key) }.getOrNull()
        } else {
            defaultWhenAbsent
        }

    private fun parseAgentMessage(obj: JSONObject): AgentMessageItem {
        val sugEventsArr = obj.optJSONArray("suggestedEvents")
        val sugEvents = if (sugEventsArr != null) {
            (0 until sugEventsArr.length()).map { j ->
                val eObj = sugEventsArr.getJSONObject(j)
                CalendarEventItem(
                    id = eObj.optLong("id", System.currentTimeMillis() + j),
                    title = eObj.optString("title", "Agenda"),
                    time = eObj.optString("time", "09:00"),
                    end = eObj.optString("end", "10:00"),
                    location = eObj.optString("location", ""),
                    type = eObj.optString("type", "Pribadi"),
                    date = eObj.optString("date", CMRDefaults.toDateKey()),
                    source = if (eObj.has("source") && !eObj.isNull("source")) eObj.getString("source") else "ai-agent",
                    replacesEventId = eObj.optNullableLong("replacesEventId")
                )
            }
        } else emptyList()

        val sugTasksArr = obj.optJSONArray("suggestedTasks")
        val sugTasks = if (sugTasksArr != null) {
            (0 until sugTasksArr.length()).map { j ->
                val tObj = sugTasksArr.getJSONObject(j)
                TaskItem(
                    id = tObj.optLong("id", System.currentTimeMillis() + 1000L + j),
                    title = tObj.optString("title", "Tugas"),
                    description = tObj.optString("description", ""),
                    label = tObj.optString("label", "Belajar"),
                    time = tObj.optString("time", "17:00"),
                    done = tObj.optBoolean("done", false),
                    priority = tObj.optString("priority", "Sedang"),
                    date = tObj.optString("date", CMRDefaults.toDateKey())
                )
            }
        } else emptyList()

        return AgentMessageItem(
            id = obj.optString("id", UUID.randomUUID().toString()),
            role = obj.getString("role"),
            text = obj.getString("text"),
            imageUri = obj.optNullableString("imageUri"),
            suggestedEvents = sugEvents,
            suggestedTasks = sugTasks,
            applied = obj.optBoolean("applied", false),
            isOfflineFallback = obj.optBoolean("isOfflineFallback", false),
            modelUsed = if (obj.has("modelUsed") && !obj.isNull("modelUsed")) obj.getString("modelUsed") else null,
            fallbackReason = if (obj.has("fallbackReason") && !obj.isNull("fallbackReason")) obj.getString("fallbackReason") else null,
            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
        )
    }

    private fun serializeAgentMessage(msg: AgentMessageItem): JSONObject {
        val obj = JSONObject()
        obj.put("id", msg.id)
        obj.put("role", msg.role)
        obj.put("text", msg.text)
        if (msg.imageUri != null) obj.put("imageUri", msg.imageUri)
        obj.put("applied", msg.applied)
        obj.put("isOfflineFallback", msg.isOfflineFallback)
        if (msg.modelUsed != null) obj.put("modelUsed", msg.modelUsed)
        if (msg.fallbackReason != null) obj.put("fallbackReason", msg.fallbackReason)
        obj.put("timestamp", msg.timestamp)
        if (msg.suggestedEvents.isNotEmpty()) {
            val eArr = JSONArray()
            msg.suggestedEvents.forEach { ev ->
                val eObj = JSONObject()
                eObj.put("id", ev.id)
                eObj.put("title", ev.title)
                eObj.put("time", ev.time)
                eObj.put("end", ev.end)
                eObj.put("location", ev.location)
                eObj.put("type", ev.type)
                eObj.put("date", ev.date)
                if (ev.source != null) eObj.put("source", ev.source)
                if (ev.replacesEventId != null) eObj.put("replacesEventId", ev.replacesEventId)
                eArr.put(eObj)
            }
            obj.put("suggestedEvents", eArr)
        }
        if (msg.suggestedTasks.isNotEmpty()) {
            val tArr = JSONArray()
            msg.suggestedTasks.forEach { t ->
                val tObj = JSONObject()
                tObj.put("id", t.id)
                tObj.put("title", t.title)
                tObj.put("description", t.description)
                tObj.put("label", t.label)
                tObj.put("time", t.time)
                tObj.put("done", t.done)
                tObj.put("priority", t.priority)
                tObj.put("date", t.date)
                tArr.put(tObj)
            }
            obj.put("suggestedTasks", tArr)
        }
        return obj
    }

    fun loadState(): CMRState {
        var jsonString = prefs.getString("state_json", null)
        if (jsonString == null) {
            val oldPrefs = context.getSharedPreferences("cmr_state_v5", Context.MODE_PRIVATE)
            val oldJson = oldPrefs.getString("state_json", null) 
                ?: context.getSharedPreferences("cmr_state_v4", Context.MODE_PRIVATE).getString("state_json", null)
            if (oldJson != null) {
                try {
                    val oldRoot = JSONObject(oldJson)
                    oldRoot.put("courses", JSONArray())
                    oldRoot.put("classSchedules", JSONArray())
                    oldRoot.put("classAssignments", JSONArray())
                    oldRoot.put("studySessions", JSONArray())
                    oldRoot.put("sleepLogs", JSONArray())
                    jsonString = oldRoot.toString()
                    prefs.edit { putString("state_json", jsonString) }
                } catch (_: Exception) {
                    jsonString = null
                }
            }
        }
        if (jsonString == null) return CMRDefaults.createInitialState()
        return try {
            val root = JSONObject(jsonString)
            val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
            val tasks = (0 until tasksArray.length()).map { i ->
                val obj = tasksArray.getJSONObject(i)
                val subArr = obj.optJSONArray("subtasks")
                val subtasks = if (subArr != null) {
                    (0 until subArr.length()).mapNotNull { sIdx ->
                        val sObj = subArr.optJSONObject(sIdx) ?: return@mapNotNull null
                        TaskSubtaskItem(
                            id = sObj.optString("id", "sub_$sIdx"),
                            title = sObj.optString("title", ""),
                            done = sObj.optBoolean("done", false)
                        )
                    }
                } else emptyList()
                TaskItem(
                    id = obj.getLong("id"),
                    title = obj.getString("title"),
                    description = obj.optString("description", ""),
                    label = obj.optString("label", "Pribadi"),
                    time = obj.optString("time", "17:00"),
                    done = obj.optBoolean("done", false),
                    priority = obj.optString("priority", "Sedang"),
                    date = obj.optString("date", CMRDefaults.toDateKey()),
                    createdFromNoteId = obj.optNullableLong("createdFromNoteId"),
                    imageUri = obj.optNullableString("imageUri"),
                    reminderMinutesBefore = obj.optNullableInt("reminderMinutesBefore", defaultWhenAbsent = 0),
                    subtasks = subtasks,
                    estimatedMinutes = obj.optInt("estimatedMinutes", 25).coerceIn(5, 240),
                    submissionUrl = obj.optNullableString("submissionUrl"),
                    repeatRule = obj.optString("repeatRule", "NONE")
                )
            }

            val eventsArray = root.optJSONArray("events") ?: JSONArray()
            val events = (0 until eventsArray.length()).map { i ->
                val obj = eventsArray.getJSONObject(i)
                CalendarEventItem(
                    id = obj.getLong("id"),
                    title = obj.getString("title"),
                    time = obj.getString("time"),
                    end = obj.getString("end"),
                    location = obj.optString("location", ""),
                    type = obj.optString("type", "Pribadi"),
                    date = obj.getString("date"),
                    source = obj.optNullableString("source"),
                    isOnline = obj.optBoolean("isOnline", false),
                    mapsUrl = obj.optNullableString("mapsUrl"),
                    onlineMeetingUrl = obj.optNullableString("onlineMeetingUrl"),
                    imageUri = obj.optNullableString("imageUri"),
                    reminderMinutesBefore = obj.optNullableInt("reminderMinutesBefore", defaultWhenAbsent = 0),
                    repeatInterval = obj.optInt("repeatInterval", 0),
                    repeatUnit = obj.optString("repeatUnit", "NONE"),
                    recurrenceGroupId = obj.optNullableString("recurrenceGroupId"),
                    remoteClassId = obj.optNullableString("remoteClassId"),
                    remoteScheduleId = obj.optNullableString("remoteScheduleId")
                )
            }

            val coursesArray = root.optJSONArray("courses") ?: JSONArray()
            val courses = (0 until coursesArray.length()).map { i ->
                val obj = coursesArray.getJSONObject(i)
                val memberUidsArr = obj.optJSONArray("memberUids")
                val memberUids = if (memberUidsArr != null) {
                    (0 until memberUidsArr.length()).map { memberUidsArr.getString(it) }
                } else emptyList()
                val memberNamesObj = obj.optJSONObject("memberNames")
                val memberNames = mutableMapOf<String, String>()
                memberNamesObj?.keys()?.forEach { key ->
                    memberNames[key] = memberNamesObj.optString(key, "")
                }
                val adminUidsArr = obj.optJSONArray("adminUids")
                val adminUids = if (adminUidsArr != null) {
                    (0 until adminUidsArr.length()).map { adminUidsArr.getString(it) }
                } else emptyList()
                val memberPhotosObj = obj.optJSONObject("memberPhotos")
                val memberPhotos = mutableMapOf<String, String>()
                memberPhotosObj?.keys()?.forEach { key ->
                    memberPhotos[key] = memberPhotosObj.optString(key, "")
                }
                val memberBannersObj = obj.optJSONObject("memberBanners")
                val memberBanners = mutableMapOf<String, String>()
                memberBannersObj?.keys()?.forEach { key ->
                    memberBanners[key] = memberBannersObj.optString(key, "")
                }
                val activeFocusObj = obj.optJSONObject("activeFocusUids")
                val activeFocusUids = mutableMapOf<String, Long>()
                activeFocusObj?.keys()?.forEach { key ->
                    activeFocusUids[key] = activeFocusObj.optLong(key, 0L)
                }
                CourseItem(
                    id = obj.getLong("id"),
                    name = obj.getString("name"),
                    teacher = obj.getString("teacher"),
                    color = obj.optString("color", "indigo"),
                    code = obj.getString("code"),
                    remoteId = if (obj.has("remoteId") && !obj.isNull("remoteId")) obj.getString("remoteId") else null,
                    creatorUid = if (obj.has("creatorUid") && !obj.isNull("creatorUid")) obj.getString("creatorUid") else null,
                    memberUids = memberUids,
                    memberNames = memberNames,
                    adminUids = adminUids,
                    memberPhotos = memberPhotos,
                    memberBanners = memberBanners,
                    pinnedNotice = obj.optString("pinnedNotice", ""),
                    activeFocusUids = activeFocusUids,
                    activeFocusTopic = obj.optString("activeFocusTopic", ""),
                    classCheersCount = obj.optInt("classCheersCount", 0),
                    cardThemeId = obj.optString("cardThemeId", "class_aurora")
                )
            }

            val classAssignArray = root.optJSONArray("classAssignments")
            val classAssignments = if (classAssignArray != null) {
                (0 until classAssignArray.length()).map { i ->
                    val obj = classAssignArray.getJSONObject(i)
                    val completedByArr = obj.optJSONArray("completedByUids")
                    val completedByUids = if (completedByArr != null) {
                        (0 until completedByArr.length()).map { completedByArr.getString(it) }
                    } else emptyList()
                    ClassAssignmentItem(
                        id = obj.getLong("id"),
                        courseId = obj.getLong("courseId"),
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        dueDate = obj.getString("dueDate"),
                        dueTime = obj.optString("dueTime", "23:59"),
                        completed = obj.optBoolean("completed", false),
                        sharedBy = obj.optString("sharedBy", "Saya"),
                        priority = obj.optString("priority", "Sedang"),
                        label = obj.optString("label", "Kelas"),
                        imageUri = if (obj.has("imageUri") && !obj.isNull("imageUri")) obj.getString("imageUri") else null,
                        reminderMinutesBefore = if (obj.has("reminderMinutesBefore")) {
                            if (obj.isNull("reminderMinutesBefore")) null else obj.getInt("reminderMinutesBefore")
                        } else 0,
                        remoteId = if (obj.has("remoteId") && !obj.isNull("remoteId")) obj.getString("remoteId") else null,
                        remoteClassId = if (obj.has("remoteClassId") && !obj.isNull("remoteClassId")) obj.getString("remoteClassId") else null,
                        createdByUid = if (obj.has("createdByUid") && !obj.isNull("createdByUid")) obj.getString("createdByUid") else null,
                        completedByUids = completedByUids
                    )
                }
            } else {
                CMRDefaults.createInitialState().classAssignments
            }

            val classSchedArray = root.optJSONArray("classSchedules")
            val classSchedules = if (classSchedArray != null) {
                (0 until classSchedArray.length()).map { i ->
                    val obj = classSchedArray.getJSONObject(i)
                    ClassScheduleItem(
                        id = obj.getLong("id"),
                        courseId = obj.getLong("courseId"),
                        title = obj.getString("title"),
                        dayOrDate = obj.getString("dayOrDate"),
                        startTime = obj.getString("startTime"),
                        endTime = obj.getString("endTime"),
                        room = obj.optString("room", ""),
                        sharedBy = obj.optString("sharedBy", "Saya"),
                        type = obj.optString("type", "Kelas"),
                        isOnline = obj.optBoolean("isOnline", false),
                        mapsUrl = if (obj.has("mapsUrl") && !obj.isNull("mapsUrl")) obj.getString("mapsUrl") else null,
                        onlineMeetingUrl = if (obj.has("onlineMeetingUrl") && !obj.isNull("onlineMeetingUrl")) obj.getString("onlineMeetingUrl") else null,
                        imageUri = if (obj.has("imageUri") && !obj.isNull("imageUri")) obj.getString("imageUri") else null,
                        reminderMinutesBefore = if (obj.has("reminderMinutesBefore")) {
                            if (obj.isNull("reminderMinutesBefore")) null else obj.getInt("reminderMinutesBefore")
                        } else 0,
                        repeatInterval = obj.optInt("repeatInterval", 0),
                        repeatUnit = obj.optString("repeatUnit", "NONE"),
                        linkedEventId = if (obj.has("linkedEventId") && !obj.isNull("linkedEventId")) obj.getLong("linkedEventId") else null,
                        recurrenceGroupId = if (obj.has("recurrenceGroupId") && !obj.isNull("recurrenceGroupId")) obj.getString("recurrenceGroupId") else null,
                        remoteId = if (obj.has("remoteId") && !obj.isNull("remoteId")) obj.getString("remoteId") else null,
                        remoteClassId = if (obj.has("remoteClassId") && !obj.isNull("remoteClassId")) obj.getString("remoteClassId") else null,
                        createdByUid = if (obj.has("createdByUid") && !obj.isNull("createdByUid")) obj.getString("createdByUid") else null
                    )
                }
            } else {
                CMRDefaults.createInitialState().classSchedules
            }

            val notesArray = root.optJSONArray("notes") ?: JSONArray()
            val notes = (0 until notesArray.length()).map { i ->
                val obj = notesArray.getJSONObject(i)
                val imagesArr = obj.optJSONArray("images")
                val images = if (imagesArr != null) (0 until imagesArr.length()).map { imagesArr.getString(it) } else emptyList()
                val videosArr = obj.optJSONArray("videos")
                val videos = if (videosArr != null) (0 until videosArr.length()).map { videosArr.getString(it) } else emptyList()
                val audiosArr = obj.optJSONArray("audios")
                val audios = if (audiosArr != null) (0 until audiosArr.length()).map { audiosArr.getString(it) } else emptyList()
                val linksArr = obj.optJSONArray("links")
                val links = if (linksArr != null) (0 until linksArr.length()).map { linksArr.getString(it) } else emptyList()

                NoteItem(
                    id = obj.getLong("id"),
                    title = obj.getString("title"),
                    body = obj.optString("body", ""),
                    label = obj.optString("label", "Pribadi"),
                    color = obj.optString("color", "lavender"),
                    pinned = obj.optBoolean("pinned", false),
                    courseId = if (obj.has("courseId") && !obj.isNull("courseId")) obj.getLong("courseId") else null,
                    createdAt = obj.optString("createdAt", ""),
                    updatedAt = obj.optString("updatedAt", ""),
                    noteTime = if (obj.has("noteTime") && !obj.isNull("noteTime")) obj.getString("noteTime") else null,
                    reminderEnabled = obj.optBoolean("reminderEnabled", false),
                    images = images,
                    videos = videos,
                    audios = audios,
                    links = links,
                    remoteId = if (obj.has("remoteId") && !obj.isNull("remoteId")) obj.getString("remoteId") else null,
                    remoteClassId = if (obj.has("remoteClassId") && !obj.isNull("remoteClassId")) obj.getString("remoteClassId") else null,
                    sharedBy = if (obj.has("sharedBy") && !obj.isNull("sharedBy")) obj.getString("sharedBy") else null,
                    createdByUid = if (obj.has("createdByUid") && !obj.isNull("createdByUid")) obj.getString("createdByUid") else null
                )
            }

            val role = root.optString("role", "Siswa")
            val userName = root.optString("userName", "Pengguna")
            val userEmail = if (root.has("userEmail") && !root.isNull("userEmail")) root.getString("userEmail") else null
            val userPhotoUrl = if (root.has("userPhotoUrl") && !root.isNull("userPhotoUrl")) root.getString("userPhotoUrl") else null
            val profileBannerId = root.optString("profileBannerId", "anim_aurora").ifBlank { "anim_aurora" }
            val isLoggedIn = root.optBoolean("isLoggedIn", false)
            val darkTheme = root.optBoolean("darkTheme", false)
            val notificationsEnabled = root.optBoolean("notificationsEnabled", true)
            val unreadNotifications = root.optInt("unreadNotifications", 0)
            val introSeen = root.optBoolean("introSeen", false)
            val authCompleted = root.optBoolean("authCompleted", introSeen || isLoggedIn)
            val authProvider = root.optString("authProvider", if (isLoggedIn) "google" else "guest")
            val timezone = root.optString("timezone", "WIB")

            val sleepObj = root.optJSONObject("sleepSchedule")
            val sleepDaysArray = sleepObj?.optJSONArray("days")
            val sleepDays = if (sleepDaysArray != null) {
                (0 until sleepDaysArray.length()).map { sleepDaysArray.getString(it) }
            } else listOf("Sen", "Sel", "Rab", "Kam", "Jum")
            val sleepSchedule = SleepScheduleConfig(
                bedtime = sleepObj?.optString("bedtime", "22:00") ?: "22:00",
                wakeTime = sleepObj?.optString("wakeTime", "06:00") ?: "06:00",
                days = sleepDays,
                updatedAtMillis = sleepObj?.optLong("updatedAtMillis", 0L) ?: 0L
            )

            val sleepLogsArray = root.optJSONArray("sleepLogs") ?: JSONArray()
            val sleepLogs = (0 until sleepLogsArray.length()).map { i ->
                val obj = sleepLogsArray.getJSONObject(i)
                SleepLogRecord(
                    id = obj.getLong("id"),
                    date = obj.getString("date"),
                    quality = obj.getInt("quality"),
                    durationHours = obj.optDouble("durationHours", 0.0).toFloat(),
                    trackedLive = obj.optBoolean("trackedLive", false)
                )
            }

            val studyObj = root.optJSONObject("studySchedule")
            val studyDaysArray = studyObj?.optJSONArray("days")
            val studyDays = if (studyDaysArray != null) {
                (0 until studyDaysArray.length()).map { studyDaysArray.getString(it) }
            } else listOf("Sen", "Rab", "Jum")
            val studySchedule = StudyScheduleConfig(
                subject = studyObj?.optString("subject", "Fokus Belajar") ?: "Fokus Belajar",
                startTime = studyObj?.optString("startTime", "16:00") ?: "16:00",
                focusMinutes = studyObj?.optInt("focusMinutes", 25) ?: 25,
                breakMinutes = studyObj?.optInt("breakMinutes", 5) ?: 5,
                dailyGoalMinutes = (studyObj?.optInt("dailyGoalMinutes", 120) ?: 120).coerceIn(15, 720),
                linkedTaskTitle = studyObj?.optNullableString("linkedTaskTitle"),
                days = studyDays
            )

            val studySessionsArray = root.optJSONArray("studySessions") ?: JSONArray()
            val studySessions = (0 until studySessionsArray.length()).map { i ->
                val obj = studySessionsArray.getJSONObject(i)
                StudySessionRecord(obj.getLong("id"), obj.getString("date"), obj.getInt("minutes"), obj.getString("subject"))
            }

            val tracksArray = root.optJSONArray("tracks")
            val tracks = if (tracksArray != null && tracksArray.length() > 0) {
                (0 until tracksArray.length()).mapNotNull { i ->
                    val obj = tracksArray.getJSONObject(i)
                    val uri = if (obj.has("uriString") && !obj.isNull("uriString")) obj.getString("uriString") else null
                    // Filter out unplayable / empty tracks
                    if (uri.isNullOrBlank()) {
                        null
                    } else {
                        TrackItem(
                            id = obj.optLong("id", (i + 1).toLong()),
                            title = obj.getString("title"),
                            artist = obj.optString("artist", "Artis Tidak Diketahui"),
                            color = obj.optString("color", "peach"),
                            duration = obj.optInt("duration", 180),
                            uriString = uri,
                            isLocal = true
                        )
                    }
                }
            } else {
                emptyList()
            }

            val agentMessagesArray = root.optJSONArray("agentMessages") ?: JSONArray()
            val agentMessages = (0 until agentMessagesArray.length()).map { i ->
                parseAgentMessage(agentMessagesArray.getJSONObject(i))
            }

            val agentSessionsArray = root.optJSONArray("agentSessions")
            val agentSessions = if (agentSessionsArray != null) {
                (0 until agentSessionsArray.length()).mapNotNull { idx ->
                    val sObj = agentSessionsArray.optJSONObject(idx) ?: return@mapNotNull null
                    val msgsArr = sObj.optJSONArray("messages") ?: JSONArray()
                    val msgs = (0 until msgsArr.length()).mapNotNull { mIdx ->
                        runCatching { parseAgentMessage(msgsArr.getJSONObject(mIdx)) }.getOrNull()
                    }
                    AgentChatSession(
                        id = sObj.optString("id", UUID.randomUUID().toString()),
                        title = sObj.optString("title", "Obrolan Capi AI"),
                        updatedAt = sObj.optLong("updatedAt", System.currentTimeMillis()),
                        messages = msgs
                    )
                }
            } else emptyList()
            val activeAgentSessionId = root.optNullableString("activeAgentSessionId")

            val seenTutorialsArray = root.optJSONArray("seenTutorials")
            val seenTutorials = if (seenTutorialsArray != null) {
                (0 until seenTutorialsArray.length()).map { seenTutorialsArray.getString(it) }
            } else {
                emptyList()
            }
            val dailyMood = root.optString("dailyMood", "Stabil").ifBlank { "Stabil" }
            val dailyMoodDate = root.optString("dailyMoodDate", "")
            val waterGlassesToday = root.optInt("waterGlassesToday", 0).coerceAtLeast(0)
            val waterGoalGlasses = root.optInt("waterGoalGlasses", 8).coerceIn(4, 16)
            val waterDate = root.optString("waterDate", "")
            val waterMlToday = root.optInt("waterMlToday", waterGlassesToday * 250).coerceAtLeast(0)
            val waterGoalMl = root.optInt("waterGoalMl", waterGoalGlasses * 250).coerceIn(1000, 5000)
            val waterLogsArr = root.optJSONArray("waterLogs")
            val waterLogs = if (waterLogsArr != null) {
                (0 until waterLogsArr.length()).mapNotNull { idx ->
                    val wObj = waterLogsArr.optJSONObject(idx) ?: return@mapNotNull null
                    val d = wObj.optString("date", "")
                    if (d.isBlank()) null else WaterLogRecord(d, wObj.optInt("totalMl", 0).coerceAtLeast(0))
                }
            } else emptyList()
            val prayerReminderEnabled = root.optBoolean("prayerReminderEnabled", true)
            val prayerLatitude = if (root.has("prayerLatitude") && !root.isNull("prayerLatitude")) root.optDouble("prayerLatitude") else null
            val prayerLongitude = if (root.has("prayerLongitude") && !root.isNull("prayerLongitude")) root.optDouble("prayerLongitude") else null
            val prayerUtcOffset = if (root.has("prayerUtcOffset") && !root.isNull("prayerUtcOffset")) root.optDouble("prayerUtcOffset") else null
            val prayerAutoLocation = root.optBoolean("prayerAutoLocation", true)
            val rawPrayerCity = root.optString("prayerCity", "")
            val prayerCity = if (prayerLatitude == null && rawPrayerCity.equals("Jakarta", ignoreCase = true)) "" else rawPrayerCity
            val language = root.optString("language", "id").let { if (it == "en") "en" else "id" }
            val languageManuallySet = root.optBoolean("languageManuallySet", false)

            val dismissedKeysArray = root.optJSONArray("dismissedReminderKeys")
            val dismissedReminderKeys = if (dismissedKeysArray != null) {
                (0 until dismissedKeysArray.length()).map { dismissedKeysArray.getString(it) }
            } else {
                emptyList()
            }

            val notificationsArray = root.optJSONArray("notifications")
            val notifications = if (notificationsArray != null) {
                (0 until notificationsArray.length()).map { i ->
                    val obj = notificationsArray.getJSONObject(i)
                    NotificationItem(
                        id = obj.getLong("id"),
                        title = obj.optString("title", "Pengingat"),
                        message = obj.optString("message", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        isRead = obj.optBoolean("isRead", false),
                        type = obj.optString("type", "reminder"),
                        targetId = if (obj.has("targetId") && !obj.isNull("targetId")) obj.getLong("targetId") else null,
                        dateKey = obj.optString("dateKey", "")
                    )
                }
            } else {
                emptyList()
            }

            val computedUnread = if (notifications.isNotEmpty()) {
                notifications.count { !it.isRead }
            } else {
                0
            }

            val classPollsArray = root.optJSONArray("classPolls")
            val classPolls = if (classPollsArray != null) {
                (0 until classPollsArray.length()).mapNotNull { idx ->
                    val obj = classPollsArray.optJSONObject(idx) ?: return@mapNotNull null
                    val optsArr = obj.optJSONArray("options")
                    val options = if (optsArr != null) {
                        (0 until optsArr.length()).mapNotNull { oIdx ->
                            val oObj = optsArr.optJSONObject(oIdx) ?: return@mapNotNull null
                            val votersArr = oObj.optJSONArray("voterUids")
                            val voters = if (votersArr != null) {
                                (0 until votersArr.length()).map { votersArr.getString(it) }
                            } else emptyList()
                            ClassPollOption(
                                id = oObj.optString("id", "opt_$oIdx"),
                                text = oObj.optString("text", ""),
                                voterUids = voters
                            )
                        }
                    } else emptyList()
                    ClassPollItem(
                        id = obj.optLong("id", System.currentTimeMillis() + idx),
                        courseId = obj.optLong("courseId", 0L),
                        question = obj.optString("question", ""),
                        options = options,
                        createdByName = obj.optString("createdByName", ""),
                        createdByUid = if (obj.has("createdByUid") && !obj.isNull("createdByUid")) obj.optString("createdByUid") else null,
                        isClosed = obj.optBoolean("isClosed", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                }
            } else emptyList()

            val classResourcesArray = root.optJSONArray("classResources")
            val classResources = if (classResourcesArray != null) {
                (0 until classResourcesArray.length()).mapNotNull { idx ->
                    val obj = classResourcesArray.optJSONObject(idx) ?: return@mapNotNull null
                    ClassResourceItem(
                        id = obj.optLong("id", System.currentTimeMillis() + idx),
                        courseId = obj.optLong("courseId", 0L),
                        title = obj.optString("title", ""),
                        url = obj.optString("url", ""),
                        category = obj.optString("category", "Drive"),
                        addedByName = obj.optString("addedByName", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                }
            } else emptyList()

            CMRState(
                tasks = tasks,
                events = events,
                courses = if (courses.isNotEmpty()) courses else CMRDefaults.createInitialState().courses,
                classPolls = classPolls,
                classResources = classResources,
                classAssignments = classAssignments,
                classSchedules = classSchedules,
                notes = notes,
                role = role,
                userName = userName,
                userEmail = userEmail,
                userPhotoUrl = userPhotoUrl,
                profileBannerId = profileBannerId,
                isLoggedIn = isLoggedIn,
                authCompleted = authCompleted,
                authProvider = authProvider,
                darkTheme = darkTheme,
                notificationsEnabled = notificationsEnabled,
                unreadNotifications = computedUnread,
                notifications = notifications,
                introSeen = introSeen,
                timezone = timezone,
                sleepSchedule = sleepSchedule,
                sleepLogs = sleepLogs,
                studySchedule = studySchedule,
                studySessions = studySessions,
                tracks = tracks,
                music = MusicPlayerState(),
                agentMessages = agentMessages,
                agentSessions = agentSessions,
                activeAgentSessionId = activeAgentSessionId,
                seenTutorials = seenTutorials,
                dismissedReminderKeys = dismissedReminderKeys,
                dailyMood = dailyMood,
                dailyMoodDate = dailyMoodDate,
                waterGlassesToday = waterGlassesToday,
                waterGoalGlasses = waterGoalGlasses,
                waterDate = waterDate,
                waterMlToday = waterMlToday,
                waterGoalMl = waterGoalMl,
                waterLogs = waterLogs,
                prayerReminderEnabled = prayerReminderEnabled,
                prayerCity = prayerCity,
                prayerLatitude = prayerLatitude,
                prayerLongitude = prayerLongitude,
                prayerUtcOffset = prayerUtcOffset,
                prayerAutoLocation = prayerAutoLocation,
                language = language,
                languageManuallySet = languageManuallySet
            )
        } catch (_: Exception) {
            CMRDefaults.createInitialState()
        }
    }

    fun saveState(state: CMRState) {
        try {
            val root = JSONObject()
            val tasksArray = JSONArray()
            state.tasks.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("title", it.title)
                obj.put("description", it.description)
                obj.put("label", it.label)
                obj.put("time", it.time)
                obj.put("done", it.done)
                obj.put("priority", it.priority)
                obj.put("date", it.date)
                if (it.createdFromNoteId != null) obj.put("createdFromNoteId", it.createdFromNoteId)
                if (it.imageUri != null) obj.put("imageUri", it.imageUri)
                if (it.reminderMinutesBefore != null) obj.put("reminderMinutesBefore", it.reminderMinutesBefore) else obj.put("reminderMinutesBefore", JSONObject.NULL)
                if (it.subtasks.isNotEmpty()) {
                    val subArr = JSONArray()
                    it.subtasks.forEach { st ->
                        val sObj = JSONObject()
                        sObj.put("id", st.id)
                        sObj.put("title", st.title)
                        sObj.put("done", st.done)
                        subArr.put(sObj)
                    }
                    obj.put("subtasks", subArr)
                }
                obj.put("estimatedMinutes", it.estimatedMinutes)
                if (!it.submissionUrl.isNullOrBlank()) obj.put("submissionUrl", it.submissionUrl)
                if (it.repeatRule != "NONE") obj.put("repeatRule", it.repeatRule)
                tasksArray.put(obj)
            }
            root.put("tasks", tasksArray)

            val eventsArray = JSONArray()
            state.events.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("title", it.title)
                obj.put("time", it.time)
                obj.put("end", it.end)
                obj.put("location", it.location)
                obj.put("type", it.type)
                obj.put("date", it.date)
                if (it.source != null) obj.put("source", it.source)
                obj.put("isOnline", it.isOnline)
                if (it.mapsUrl != null) obj.put("mapsUrl", it.mapsUrl)
                if (it.onlineMeetingUrl != null) obj.put("onlineMeetingUrl", it.onlineMeetingUrl)
                if (it.imageUri != null) obj.put("imageUri", it.imageUri)
                if (it.reminderMinutesBefore != null) obj.put("reminderMinutesBefore", it.reminderMinutesBefore) else obj.put("reminderMinutesBefore", JSONObject.NULL)
                obj.put("repeatInterval", it.repeatInterval)
                obj.put("repeatUnit", it.repeatUnit)
                if (it.recurrenceGroupId != null) obj.put("recurrenceGroupId", it.recurrenceGroupId) else obj.put("recurrenceGroupId", JSONObject.NULL)
                if (it.remoteClassId != null) obj.put("remoteClassId", it.remoteClassId)
                if (it.remoteScheduleId != null) obj.put("remoteScheduleId", it.remoteScheduleId)
                eventsArray.put(obj)
            }
            root.put("events", eventsArray)

            val coursesArray = JSONArray()
            state.courses.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("name", it.name)
                obj.put("teacher", it.teacher)
                obj.put("color", it.color)
                obj.put("code", it.code)
                if (it.remoteId != null) obj.put("remoteId", it.remoteId)
                if (it.creatorUid != null) obj.put("creatorUid", it.creatorUid)
                if (it.memberUids.isNotEmpty()) {
                    val mArr = JSONArray()
                    it.memberUids.forEach { m -> mArr.put(m) }
                    obj.put("memberUids", mArr)
                }
                if (it.memberNames.isNotEmpty()) {
                    val mObj = JSONObject()
                    it.memberNames.forEach { (k, v) -> mObj.put(k, v) }
                    obj.put("memberNames", mObj)
                }
                if (it.adminUids.isNotEmpty()) {
                    val aArr = JSONArray()
                    it.adminUids.forEach { a -> aArr.put(a) }
                    obj.put("adminUids", aArr)
                }
                if (it.memberPhotos.isNotEmpty()) {
                    val pObj = JSONObject()
                    it.memberPhotos.forEach { (k, v) -> pObj.put(k, v) }
                    obj.put("memberPhotos", pObj)
                }
                if (it.memberBanners.isNotEmpty()) {
                    val bObj = JSONObject()
                    it.memberBanners.forEach { (k, v) -> bObj.put(k, v) }
                    obj.put("memberBanners", bObj)
                }
                if (it.pinnedNotice.isNotBlank()) obj.put("pinnedNotice", it.pinnedNotice)
                if (it.activeFocusUids.isNotEmpty()) {
                    val fObj = JSONObject()
                    it.activeFocusUids.forEach { (k, v) -> fObj.put(k, v) }
                    obj.put("activeFocusUids", fObj)
                }
                if (it.activeFocusTopic.isNotBlank()) obj.put("activeFocusTopic", it.activeFocusTopic)
                if (it.classCheersCount > 0) obj.put("classCheersCount", it.classCheersCount)
                if (it.cardThemeId.isNotBlank()) obj.put("cardThemeId", it.cardThemeId)
                coursesArray.put(obj)
            }
            root.put("courses", coursesArray)

            val classAssignArray = JSONArray()
            state.classAssignments.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("courseId", it.courseId)
                obj.put("title", it.title)
                obj.put("description", it.description)
                obj.put("dueDate", it.dueDate)
                obj.put("dueTime", it.dueTime)
                obj.put("completed", it.completed)
                obj.put("sharedBy", it.sharedBy)
                obj.put("priority", it.priority)
                obj.put("label", it.label)
                if (it.imageUri != null) obj.put("imageUri", it.imageUri)
                if (it.reminderMinutesBefore != null) obj.put("reminderMinutesBefore", it.reminderMinutesBefore) else obj.put("reminderMinutesBefore", JSONObject.NULL)
                if (it.remoteId != null) obj.put("remoteId", it.remoteId)
                if (it.remoteClassId != null) obj.put("remoteClassId", it.remoteClassId)
                if (it.createdByUid != null) obj.put("createdByUid", it.createdByUid)
                if (it.completedByUids.isNotEmpty()) {
                    val cArr = JSONArray()
                    it.completedByUids.forEach { uid -> cArr.put(uid) }
                    obj.put("completedByUids", cArr)
                }
                classAssignArray.put(obj)
            }
            root.put("classAssignments", classAssignArray)

            val classSchedArray = JSONArray()
            state.classSchedules.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("courseId", it.courseId)
                obj.put("title", it.title)
                obj.put("dayOrDate", it.dayOrDate)
                obj.put("startTime", it.startTime)
                obj.put("endTime", it.endTime)
                obj.put("room", it.room)
                obj.put("sharedBy", it.sharedBy)
                obj.put("type", it.type)
                obj.put("isOnline", it.isOnline)
                if (it.mapsUrl != null) obj.put("mapsUrl", it.mapsUrl)
                if (it.onlineMeetingUrl != null) obj.put("onlineMeetingUrl", it.onlineMeetingUrl)
                if (it.imageUri != null) obj.put("imageUri", it.imageUri)
                if (it.reminderMinutesBefore != null) obj.put("reminderMinutesBefore", it.reminderMinutesBefore) else obj.put("reminderMinutesBefore", JSONObject.NULL)
                obj.put("repeatInterval", it.repeatInterval)
                obj.put("repeatUnit", it.repeatUnit)
                if (it.linkedEventId != null) obj.put("linkedEventId", it.linkedEventId)
                if (it.recurrenceGroupId != null) obj.put("recurrenceGroupId", it.recurrenceGroupId)
                if (it.remoteId != null) obj.put("remoteId", it.remoteId)
                if (it.remoteClassId != null) obj.put("remoteClassId", it.remoteClassId)
                if (it.createdByUid != null) obj.put("createdByUid", it.createdByUid)
                classSchedArray.put(obj)
            }
            root.put("classSchedules", classSchedArray)

            val classPollsArray = JSONArray()
            state.classPolls.forEach { poll ->
                val obj = JSONObject()
                obj.put("id", poll.id)
                obj.put("courseId", poll.courseId)
                obj.put("question", poll.question)
                obj.put("createdByName", poll.createdByName)
                if (poll.createdByUid != null) obj.put("createdByUid", poll.createdByUid)
                obj.put("isClosed", poll.isClosed)
                obj.put("createdAt", poll.createdAt)
                val optsArr = JSONArray()
                poll.options.forEach { opt ->
                    val oObj = JSONObject()
                    oObj.put("id", opt.id)
                    oObj.put("text", opt.text)
                    val vArr = JSONArray()
                    opt.voterUids.forEach { vArr.put(it) }
                    oObj.put("voterUids", vArr)
                    optsArr.put(oObj)
                }
                obj.put("options", optsArr)
                classPollsArray.put(obj)
            }
            root.put("classPolls", classPollsArray)

            val classResourcesArray = JSONArray()
            state.classResources.forEach { res ->
                val obj = JSONObject()
                obj.put("id", res.id)
                obj.put("courseId", res.courseId)
                obj.put("title", res.title)
                obj.put("url", res.url)
                obj.put("category", res.category)
                obj.put("addedByName", res.addedByName)
                obj.put("createdAt", res.createdAt)
                classResourcesArray.put(obj)
            }
            root.put("classResources", classResourcesArray)

            val notesArray = JSONArray()
            state.notes.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("title", it.title)
                obj.put("body", it.body)
                obj.put("label", it.label)
                obj.put("color", it.color)
                obj.put("pinned", it.pinned)
                if (it.courseId != null) obj.put("courseId", it.courseId)
                obj.put("createdAt", it.createdAt)
                obj.put("updatedAt", it.updatedAt)
                if (it.noteTime != null) obj.put("noteTime", it.noteTime) else obj.put("noteTime", JSONObject.NULL)
                obj.put("reminderEnabled", it.reminderEnabled)
                if (it.remoteId != null) obj.put("remoteId", it.remoteId)
                if (it.remoteClassId != null) obj.put("remoteClassId", it.remoteClassId)
                if (it.sharedBy != null) obj.put("sharedBy", it.sharedBy)
                if (it.createdByUid != null) obj.put("createdByUid", it.createdByUid)

                val imagesArr = JSONArray()
                it.images.forEach { img -> imagesArr.put(img) }
                obj.put("images", imagesArr)

                val videosArr = JSONArray()
                it.videos.forEach { vid -> videosArr.put(vid) }
                obj.put("videos", videosArr)

                val audiosArr = JSONArray()
                it.audios.forEach { aud -> audiosArr.put(aud) }
                obj.put("audios", audiosArr)

                val linksArr = JSONArray()
                it.links.forEach { lnk -> linksArr.put(lnk) }
                obj.put("links", linksArr)

                notesArray.put(obj)
            }
            root.put("notes", notesArray)

            root.put("role", state.role)
            root.put("userName", state.userName)
            if (state.userEmail != null) root.put("userEmail", state.userEmail)
            if (state.userPhotoUrl != null) root.put("userPhotoUrl", state.userPhotoUrl)
            root.put("profileBannerId", state.profileBannerId)
            root.put("isLoggedIn", state.isLoggedIn)
            root.put("authCompleted", state.authCompleted)
            root.put("authProvider", state.authProvider)
            root.put("darkTheme", state.darkTheme)
            root.put("notificationsEnabled", state.notificationsEnabled)
            root.put("unreadNotifications", state.unreadNotifications)
            root.put("introSeen", state.introSeen)
            root.put("timezone", state.timezone)

            val sleepObj = JSONObject()
            sleepObj.put("bedtime", state.sleepSchedule.bedtime)
            sleepObj.put("wakeTime", state.sleepSchedule.wakeTime)
            sleepObj.put("updatedAtMillis", state.sleepSchedule.updatedAtMillis)
            val sleepDaysArray = JSONArray()
            state.sleepSchedule.days.forEach { sleepDaysArray.put(it) }
            sleepObj.put("days", sleepDaysArray)
            root.put("sleepSchedule", sleepObj)

            val sleepLogsArray = JSONArray()
            state.sleepLogs.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("date", it.date)
                obj.put("quality", it.quality)
                obj.put("durationHours", it.durationHours.toDouble())
                obj.put("trackedLive", it.trackedLive)
                sleepLogsArray.put(obj)
            }
            root.put("sleepLogs", sleepLogsArray)

            val studyObj = JSONObject()
            studyObj.put("subject", state.studySchedule.subject)
            studyObj.put("startTime", state.studySchedule.startTime)
            studyObj.put("focusMinutes", state.studySchedule.focusMinutes)
            studyObj.put("breakMinutes", state.studySchedule.breakMinutes)
            studyObj.put("dailyGoalMinutes", state.studySchedule.dailyGoalMinutes)
            if (state.studySchedule.linkedTaskTitle != null) {
                studyObj.put("linkedTaskTitle", state.studySchedule.linkedTaskTitle)
            } else {
                studyObj.put("linkedTaskTitle", JSONObject.NULL)
            }
            val studyDaysArray = JSONArray()
            state.studySchedule.days.forEach { studyDaysArray.put(it) }
            studyObj.put("days", studyDaysArray)
            root.put("studySchedule", studyObj)

            val studySessionsArray = JSONArray()
            state.studySessions.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("date", it.date)
                obj.put("minutes", it.minutes)
                obj.put("subject", it.subject)
                studySessionsArray.put(obj)
            }
            root.put("studySessions", studySessionsArray)

            val tracksArray = JSONArray()
            state.tracks.filter { !it.uriString.isNullOrBlank() }.forEach {
                val obj = JSONObject()
                obj.put("id", it.id)
                obj.put("title", it.title)
                obj.put("artist", it.artist)
                obj.put("color", it.color)
                obj.put("duration", it.duration)
                obj.put("uriString", it.uriString)
                obj.put("isLocal", it.isLocal)
                tracksArray.put(obj)
            }
            root.put("tracks", tracksArray)

            val agentMessagesArray = JSONArray()
            state.agentMessages.takeLast(50).forEach { msg ->
                agentMessagesArray.put(serializeAgentMessage(msg))
            }
            root.put("agentMessages", agentMessagesArray)

            val agentSessionsArray = JSONArray()
            state.agentSessions.take(25).forEach { session ->
                val sObj = JSONObject()
                sObj.put("id", session.id)
                sObj.put("title", session.title)
                sObj.put("updatedAt", session.updatedAt)
                val msgsArr = JSONArray()
                session.messages.takeLast(40).forEach { m -> msgsArr.put(serializeAgentMessage(m)) }
                sObj.put("messages", msgsArr)
                agentSessionsArray.put(sObj)
            }
            root.put("agentSessions", agentSessionsArray)
            if (state.activeAgentSessionId != null) {
                root.put("activeAgentSessionId", state.activeAgentSessionId)
            }

            val seenTutorialsArray = JSONArray()
            state.seenTutorials.forEach { seenTutorialsArray.put(it) }
            root.put("seenTutorials", seenTutorialsArray)
            root.put("dailyMood", state.dailyMood)
            root.put("dailyMoodDate", state.dailyMoodDate)
            root.put("waterGlassesToday", state.waterGlassesToday)
            root.put("waterGoalGlasses", state.waterGoalGlasses)
            root.put("waterDate", state.waterDate)
            root.put("waterMlToday", state.waterMlToday)
            root.put("waterGoalMl", state.waterGoalMl)
            val waterLogsArray = JSONArray()
            state.waterLogs.takeLast(30).forEach { w ->
                val wObj = JSONObject()
                wObj.put("date", w.date)
                wObj.put("totalMl", w.totalMl)
                waterLogsArray.put(wObj)
            }
            root.put("waterLogs", waterLogsArray)
            root.put("prayerReminderEnabled", state.prayerReminderEnabled)
            root.put("prayerCity", state.prayerCity)
            if (state.prayerLatitude != null) root.put("prayerLatitude", state.prayerLatitude)
            if (state.prayerLongitude != null) root.put("prayerLongitude", state.prayerLongitude)
            if (state.prayerUtcOffset != null) root.put("prayerUtcOffset", state.prayerUtcOffset)
            root.put("prayerAutoLocation", state.prayerAutoLocation)
            root.put("language", state.language)
            root.put("languageManuallySet", state.languageManuallySet)

            val dismissedKeysArray = JSONArray()
            state.dismissedReminderKeys.takeLast(250).forEach { dismissedKeysArray.put(it) }
            root.put("dismissedReminderKeys", dismissedKeysArray)

            val notificationsArray = JSONArray()
            state.notifications.take(100).forEach { n ->
                val obj = JSONObject()
                obj.put("id", n.id)
                obj.put("title", n.title)
                obj.put("message", n.message)
                obj.put("timestamp", n.timestamp)
                obj.put("isRead", n.isRead)
                obj.put("type", n.type)
                if (n.targetId != null) obj.put("targetId", n.targetId)
                obj.put("dateKey", n.dateKey)
                notificationsArray.put(obj)
            }
            root.put("notifications", notificationsArray)

            prefs.edit { putString("state_json", root.toString()) }
        } catch (_: Exception) {
        }
    }
}
