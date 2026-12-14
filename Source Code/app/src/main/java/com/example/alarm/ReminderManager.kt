package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PrayerAlertActivity
import com.example.R
import com.example.data.CMRDefaults
import com.example.data.CMRRepository
import com.example.model.CMRState
import com.example.model.CalendarEventItem
import com.example.model.ClassAssignmentItem
import com.example.model.NoteItem
import com.example.model.NotificationItem
import com.example.model.TaskItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ReminderScheduler {
    const val CHANNEL_ID = "cmr_reminders_channel"
    const val CHANNEL_NAME = "Pengingat Agenda & Tugas"
    const val CHANNEL_DESC = "Notifikasi alarm pengingat untuk setiap acara dan tugas di Capydence"

    const val CHANNEL_ID_PRAYER = "cmr_prayer_single_vibe_channel"
    const val CHANNEL_NAME_PRAYER = "Pengingat Waktu Sholat"
    const val CHANNEL_DESC_PRAYER = "Notifikasi lembut dengan getaran sekali saat waktu sholat tiba"

    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_ITEM_TYPE = "extra_item_type"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_DATE_KEY = "extra_date_key"
    const val EXTRA_OPEN_SHEET = "extra_open_sheet"
    const val EXTRA_OPEN_ROUTE = "extra_open_route"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_PRAYER_CITY = "extra_prayer_city"

    const val SHEET_SLEEP_QUALITY = "sleep_quality"
    const val ROUTE_JAM_TIDUR = "jam_tidur"
    const val ROUTE_PRAYER_ALERT = "prayer_alert"

    const val TYPE_SLEEP_BEDTIME = "sleep_bedtime"
    const val TYPE_SLEEP_WAKE = "sleep_wake"
    const val TYPE_PRAYER_TIME = "prayer_time"
    const val NOTIF_ID_SLEEP_BEDTIME = 900101
    const val NOTIF_ID_SLEEP_WAKE = 900102
    const val NOTIF_ID_PRAYER_BASE = 900200

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            manager?.createNotificationChannel(channel)

            val prayerChannel = NotificationChannel(
                CHANNEL_ID_PRAYER,
                CHANNEL_NAME_PRAYER,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC_PRAYER
                enableVibration(true)
                // Single gentle vibration pulse when prayer time arrives
                vibrationPattern = longArrayOf(0L, 350L)
            }
            manager?.createNotificationChannel(prayerChannel)
        }
    }

    fun computeTriggerAtMillis(date: String, time: String, minutesBefore: Int): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val parsedDate = sdf.parse("$date $time") ?: return null
            val cal = Calendar.getInstance().apply {
                this.time = parsedDate
                add(Calendar.MINUTE, -minutesBefore)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTimeHHmm(timeHHmm: String): Pair<Int, Int>? {
        val parts = timeHHmm.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    private fun dayNameMatchesCalendar(days: List<String>, dayOfWeek: Int): Boolean {
        if (days.isEmpty()) return true
        val dayName = when (dayOfWeek) {
            Calendar.SUNDAY -> "Min"
            Calendar.MONDAY -> "Sen"
            Calendar.TUESDAY -> "Sel"
            Calendar.WEDNESDAY -> "Rab"
            Calendar.THURSDAY -> "Kam"
            Calendar.FRIDAY -> "Jum"
            Calendar.SATURDAY -> "Sab"
            else -> ""
        }
        return days.contains(dayName)
    }

    fun computeNextSleepOccurrenceMillis(
        timeHHmm: String,
        days: List<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val (hour, minute) = parseTimeHHmm(timeHHmm) ?: return null
        for (offset in 0..7) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis > nowMillis && dayNameMatchesCalendar(days, cal.get(Calendar.DAY_OF_WEEK))) {
                return cal.timeInMillis
            }
        }
        return null
    }

    fun computeTodaySleepOccurrenceMillis(
        timeHHmm: String,
        days: List<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val (hour, minute) = parseTimeHHmm(timeHHmm) ?: return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return if (dayNameMatchesCalendar(days, cal.get(Calendar.DAY_OF_WEEK))) cal.timeInMillis else null
    }

    fun requestCodeFor(type: String, id: Long): Int {
        if (type == TYPE_SLEEP_BEDTIME) return NOTIF_ID_SLEEP_BEDTIME
        if (type == TYPE_SLEEP_WAKE) return NOTIF_ID_SLEEP_WAKE
        if (type == TYPE_PRAYER_TIME) return NOTIF_ID_PRAYER_BASE + (id.toInt().coerceIn(0, 20))
        val base = (id xor (id ushr 32)).toInt()
        return when (type) {
            "event" -> base * 31 + 1
            "class_assignment" -> base * 31 + 3
            "note" -> base * 31 + 4
            else -> base * 31 + 2
        }
    }

    fun scheduleTaskReminder(context: Context, task: TaskItem) {
        cancelTaskReminder(context, task.id)
        val minutesBefore = task.reminderMinutesBefore ?: return
        if (task.done) return

        val triggerAt = computeTriggerAtMillis(task.date, task.time, minutesBefore) ?: return
        if (triggerAt <= System.currentTimeMillis()) return

        val leadLabel = if (minutesBefore == 0) "Sekarang (${task.time})" else "$minutesBefore menit lagi (${task.time})"
        val msg = buildString {
            append("Tugas: ${task.title} · $leadLabel")
            if (task.description.isNotBlank()) append(" · ${task.description}")
        }

        scheduleAlarm(
            context = context,
            type = "task",
            itemId = task.id,
            title = "Pengingat Tugas",
            message = msg,
            dateKey = task.date,
            triggerAtMillis = triggerAt
        )
    }

    fun scheduleClassAssignmentReminder(context: Context, assignment: ClassAssignmentItem) {
        cancelClassAssignmentReminder(context, assignment.id)
        val minutesBefore = assignment.reminderMinutesBefore ?: return
        if (assignment.completed) return

        val triggerAt = computeTriggerAtMillis(assignment.dueDate, assignment.dueTime, minutesBefore) ?: return
        if (triggerAt <= System.currentTimeMillis()) return

        val leadLabel = if (minutesBefore == 0) "Sekarang (${assignment.dueTime})" else "$minutesBefore menit lagi (${assignment.dueTime})"
        val msg = buildString {
            append("Tugas Kelas: ${assignment.title} · $leadLabel")
            if (assignment.description.isNotBlank()) append(" · ${assignment.description}")
        }

        scheduleAlarm(
            context = context,
            type = "class_assignment",
            itemId = assignment.id,
            title = "Pengingat Tugas Kelas",
            message = msg,
            dateKey = assignment.dueDate,
            triggerAtMillis = triggerAt
        )
    }

    fun scheduleEventReminder(context: Context, event: CalendarEventItem) {
        cancelEventReminder(context, event.id)
        val minutesBefore = event.reminderMinutesBefore ?: return

        val triggerAt = computeTriggerAtMillis(event.date, event.time, minutesBefore) ?: return
        if (triggerAt <= System.currentTimeMillis()) return

        val leadLabel = if (minutesBefore == 0) "Dimulai sekarang (${event.time})" else "$minutesBefore menit lagi (${event.time})"
        val locInfo = event.location.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
        val msg = "${event.title} ($leadLabel)$locInfo"

        scheduleAlarm(
            context = context,
            type = "event",
            itemId = event.id,
            title = "Pengingat Agenda",
            message = msg,
            dateKey = event.date,
            triggerAtMillis = triggerAt
        )
    }

    fun scheduleNoteReminder(context: Context, note: NoteItem) {
        cancelNoteReminder(context, note.id)
        if (!note.reminderEnabled) return
        val noteTime = note.noteTime?.takeIf { it.isNotBlank() } ?: return
        val noteDate = note.updatedAt.takeIf { it.isNotBlank() } ?: note.createdAt
        if (noteDate.isBlank()) return

        val triggerAt = computeTriggerAtMillis(noteDate, noteTime, 0) ?: return
        if (triggerAt <= System.currentTimeMillis()) return

        val titleText = note.title.ifBlank { "Catatan" }
        val snippet = note.body.trim().replace("\n", " ").take(100)
        val msg = if (snippet.isNotBlank()) "$titleText ($noteTime) · $snippet" else "$titleText ($noteTime)"

        scheduleAlarm(
            context = context,
            type = "note",
            itemId = note.id,
            title = "Pengingat Catatan",
            message = msg,
            dateKey = noteDate,
            triggerAtMillis = triggerAt
        )
    }

    private fun scheduleAlarm(
        context: Context,
        type: String,
        itemId: Long,
        title: String,
        message: String,
        dateKey: String,
        triggerAtMillis: Long
    ) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_ITEM_ID, itemId)
            putExtra(EXTRA_ITEM_TYPE, type)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_DATE_KEY, dateKey)
        }
        val reqCode = requestCodeFor(type, itemId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (_: Exception) {}
        } catch (_: Exception) {}
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        cancelAlarm(context, "task", taskId)
    }

    fun cancelClassAssignmentReminder(context: Context, assignmentId: Long) {
        cancelAlarm(context, "class_assignment", assignmentId)
    }

    fun cancelEventReminder(context: Context, eventId: Long) {
        cancelAlarm(context, "event", eventId)
    }

    fun cancelNoteReminder(context: Context, noteId: Long) {
        cancelAlarm(context, "note", noteId)
    }

    private fun cancelAlarm(context: Context, type: String, itemId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(type, itemId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelPrayerReminders(context: Context) {
        for (i in 0L..5L) {
            cancelAlarm(context, TYPE_PRAYER_TIME, i)
        }
    }

    fun schedulePrayerReminders(
        context: Context,
        state: CMRState,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelPrayerReminders(context)
        if (!state.notificationsEnabled || !state.prayerReminderEnabled) return
        createNotificationChannel(context)

        val nowDate = java.util.Date(nowMillis)
        val todaySchedule = com.example.util.PrayerTimesCalculator.calculateForState(state, nowDate)
        val todayKey = CMRDefaults.toDateKey(nowDate)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val slots = todaySchedule.allSlots
        var scheduledAnyToday = false
        slots.forEachIndexed { idx, slot ->
            val triggerAt = computeTriggerAtMillis(todayKey, slot.timeHHmm, 0) ?: return@forEachIndexed
            if (triggerAt > nowMillis) {
                scheduledAnyToday = true
                schedulePrayerAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    slotIdx = idx.toLong(),
                    prayerName = slot.name,
                    prayerTime = slot.timeHHmm,
                    cityName = todaySchedule.cityName,
                    dateKey = todayKey,
                    triggerAtMillis = triggerAt
                )
            }
        }

        // Also schedule tomorrow's Subuh so overnight prayers always fire seamlessly
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowDate = tomorrowCal.time
        val tomorrowSchedule = com.example.util.PrayerTimesCalculator.calculateForState(state, tomorrowDate)
        val tomorrowKey = CMRDefaults.toDateKey(tomorrowDate)
        val subuhTomorrow = tomorrowSchedule.subuh
        val subuhTrigger = computeTriggerAtMillis(tomorrowKey, subuhTomorrow.timeHHmm, 0)
        if (subuhTrigger != null && subuhTrigger > nowMillis) {
            schedulePrayerAlarm(
                context = context,
                alarmManager = alarmManager,
                slotIdx = 5L,
                prayerName = subuhTomorrow.name,
                prayerTime = subuhTomorrow.timeHHmm,
                cityName = tomorrowSchedule.cityName,
                dateKey = tomorrowKey,
                triggerAtMillis = subuhTrigger
            )
        }
    }

    private fun schedulePrayerAlarm(
        context: Context,
        alarmManager: AlarmManager,
        slotIdx: Long,
        prayerName: String,
        prayerTime: String,
        cityName: String,
        dateKey: String,
        triggerAtMillis: Long
    ) {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_ITEM_ID, slotIdx)
            putExtra(EXTRA_ITEM_TYPE, TYPE_PRAYER_TIME)
            putExtra(EXTRA_TITLE, "Waktunya Sholat $prayerName ($prayerTime)")
            putExtra(EXTRA_MESSAGE, "Telah masuk waktu Sholat $prayerName untuk wilayah $cityName. Ketuk untuk membuka pengingat.")
            putExtra(EXTRA_DATE_KEY, dateKey)
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_TIME, prayerTime)
            putExtra(EXTRA_PRAYER_CITY, cityName)
        }
        val reqCode = requestCodeFor(TYPE_PRAYER_TIME, slotIdx)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: Exception) {
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent) }
        }
    }

    fun cancelSleepReminders(context: Context) {
        cancelAlarm(context, TYPE_SLEEP_BEDTIME, -1L)
        cancelAlarm(context, TYPE_SLEEP_WAKE, -1L)
    }

    fun scheduleSleepReminders(
        context: Context,
        state: CMRState,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelSleepReminders(context)
        if (!state.notificationsEnabled) return
        val cfg = state.sleepSchedule
        val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        computeNextSleepOccurrenceMillis(cfg.bedtime, cfg.days, nowMillis)?.let { bedtimeMillis ->
            val dateKey = sdfDate.format(java.util.Date(bedtimeMillis))
            scheduleAlarm(
                context = context,
                type = TYPE_SLEEP_BEDTIME,
                itemId = -1L,
                title = "Waktunya Tidur (${cfg.bedtime})",
                message = "Lepaskan hari ini dan istirahat cukup. Jadwal bangunmu pukul ${cfg.wakeTime}.",
                dateKey = dateKey,
                triggerAtMillis = bedtimeMillis
            )
        }

        computeNextSleepOccurrenceMillis(cfg.wakeTime, cfg.days, nowMillis)?.let { wakeMillis ->
            val dateKey = sdfDate.format(java.util.Date(wakeMillis))
            scheduleAlarm(
                context = context,
                type = TYPE_SLEEP_WAKE,
                itemId = -1L,
                title = "Waktunya Bangun · Bagaimana tidurmu?",
                message = "Sudah pukul ${cfg.wakeTime}. Ketuk notifikasi ini untuk mencatat kualitas tidurmu.",
                dateKey = dateKey,
                triggerAtMillis = wakeMillis
            )
        }
    }

    fun rescheduleAll(context: Context, state: CMRState) {
        if (!state.notificationsEnabled) {
            state.tasks.forEach { cancelTaskReminder(context, it.id) }
            state.classAssignments.forEach { cancelClassAssignmentReminder(context, it.id) }
            state.events.forEach { cancelEventReminder(context, it.id) }
            state.notes.forEach { cancelNoteReminder(context, it.id) }
            cancelSleepReminders(context)
            cancelPrayerReminders(context)
            return
        }
        createNotificationChannel(context)
        val now = System.currentTimeMillis()
        val futureTasks = state.tasks
            .mapNotNull { task ->
                val lead = task.reminderMinutesBefore
                val triggerAt = if (!task.done && lead != null) computeTriggerAtMillis(task.date, task.time, lead) else null
                if (triggerAt != null && triggerAt > now) triggerAt to task else null
            }
            .sortedBy { it.first }
            .take(75)
            .map { it.second }

        val futureAssignments = state.classAssignments
            .mapNotNull { assignment ->
                val lead = assignment.reminderMinutesBefore
                val triggerAt = if (!assignment.completed && lead != null) {
                    computeTriggerAtMillis(assignment.dueDate, assignment.dueTime, lead)
                } else null
                if (triggerAt != null && triggerAt > now) triggerAt to assignment else null
            }
            .sortedBy { it.first }
            .take(50)
            .map { it.second }

        val futureEvents = state.events
            .mapNotNull { ev ->
                val lead = ev.reminderMinutesBefore
                val triggerAt = if (lead != null) computeTriggerAtMillis(ev.date, ev.time, lead) else null
                if (triggerAt != null && triggerAt > now) triggerAt to ev else null
            }
            .sortedBy { it.first }
            .take(150)
            .map { it.second }

        val futureNotes = state.notes
            .mapNotNull { note ->
                val noteTime = if (note.reminderEnabled) note.noteTime?.takeIf { it.isNotBlank() } else null
                val noteDate = note.updatedAt.ifBlank { note.createdAt }
                val triggerAt = if (noteTime != null && noteDate.isNotBlank()) computeTriggerAtMillis(noteDate, noteTime, 0) else null
                if (triggerAt != null && triggerAt > now) triggerAt to note else null
            }
            .sortedBy { it.first }
            .take(50)
            .map { it.second }

        val scheduledTaskIds = futureTasks.map { it.id }.toSet()
        val scheduledAssignmentIds = futureAssignments.map { it.id }.toSet()
        val scheduledEventIds = futureEvents.map { it.id }.toSet()
        val scheduledNoteIds = futureNotes.map { it.id }.toSet()
        state.tasks.filter { it.id !in scheduledTaskIds }.forEach { cancelTaskReminder(context, it.id) }
        state.classAssignments.filter { it.id !in scheduledAssignmentIds }.forEach { cancelClassAssignmentReminder(context, it.id) }
        state.events.filter { it.id !in scheduledEventIds }.forEach { cancelEventReminder(context, it.id) }
        state.notes.filter { it.id !in scheduledNoteIds }.forEach { cancelNoteReminder(context, it.id) }

        futureTasks.forEach { scheduleTaskReminder(context, it) }
        futureAssignments.forEach { scheduleClassAssignmentReminder(context, it) }
        futureEvents.forEach { scheduleEventReminder(context, it) }
        futureNotes.forEach { scheduleNoteReminder(context, it) }

        if (state.introSeen || state.sleepSchedule.updatedAtMillis > 0L) {
            scheduleSleepReminders(context, state)
        }
        if (state.introSeen && state.prayerReminderEnabled) {
            schedulePrayerReminders(context, state)
        } else {
            cancelPrayerReminders(context)
        }
    }

    fun showSystemNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        openSheet: String? = null,
        openRoute: String? = null,
        channelId: String = CHANNEL_ID,
        singleVibrationOnly: Boolean = false,
        prayerName: String? = null,
        prayerTime: String? = null,
        prayerCity: String? = null
    ) {
        createNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val isPrayerFullScreen = openRoute == ROUTE_PRAYER_ALERT && !prayerName.isNullOrBlank()
        val launchIntent = if (isPrayerFullScreen) {
            Intent(context, PrayerAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                if (prayerTime != null) putExtra(EXTRA_PRAYER_TIME, prayerTime)
                if (prayerCity != null) putExtra(EXTRA_PRAYER_CITY, prayerCity)
            }
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (openSheet != null) putExtra(EXTRA_OPEN_SHEET, openSheet)
                if (openRoute != null) putExtra(EXTRA_OPEN_ROUTE, openRoute)
                if (prayerName != null) putExtra(EXTRA_PRAYER_NAME, prayerName)
                if (prayerTime != null) putExtra(EXTRA_PRAYER_TIME, prayerTime)
                if (prayerCity != null) putExtra(EXTRA_PRAYER_CITY, prayerCity)
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isPrayerFullScreen) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (isPrayerFullScreen) {
            builder.setFullScreenIntent(contentPendingIntent, true)
        }

        if (singleVibrationOnly) {
            builder.setVibrate(longArrayOf(0L, 350L))
        } else {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        val notification = builder.build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {}
    }

    fun canShowFullScreenPrayerAlert(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
        return nm.canUseFullScreenIntent()
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                // Fallback ignored
            }
        }
    }

    /**
     * Schedules a real 5-second test prayer alarm so the user can lock the screen or go to Home
     * and verify that PrayerAlertActivity pops up full-screen outside the app.
     */
    fun scheduleTestPrayerAlert(
        context: Context,
        prayerName: String,
        prayerTime: String,
        cityName: String,
        delaySeconds: Int = 5
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + delaySeconds.coerceIn(2, 30) * 1000L
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_ITEM_ID, 999_999L)
            putExtra(EXTRA_ITEM_TYPE, TYPE_PRAYER_TIME)
            putExtra(EXTRA_TITLE, "Waktu Sholat $prayerName Telah Tiba")
            putExtra(EXTRA_MESSAGE, "Saatnya menunaikan sholat $prayerName ($prayerTime) · $cityName")
            putExtra(EXTRA_DATE_KEY, CMRDefaults.toDateKey())
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_TIME, prayerTime)
            putExtra(EXTRA_PRAYER_CITY, cityName)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_PRAYER_BASE + 99,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(ReminderScheduler.EXTRA_ITEM_ID, -1L)
        val itemType = intent.getStringExtra(ReminderScheduler.EXTRA_ITEM_TYPE) ?: "reminder"
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Capydence"
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE) ?: "Waktunya mengecek agenda atau tugas Anda."
        val dateKey = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_KEY) ?: CMRDefaults.toDateKey()

        val repository = CMRRepository(context)
        val state = repository.loadState()
        if (!state.notificationsEnabled) return

        // Verify item still exists and is active (not completed task)
        if (itemType == "task" && itemId != -1L) {
            val task = state.tasks.find { it.id == itemId }
            if (task == null || task.done) return
        } else if (itemType == "class_assignment" && itemId != -1L) {
            val assignment = state.classAssignments.find { it.id == itemId }
            if (assignment == null || assignment.completed) return
        } else if (itemType == "event" && itemId != -1L) {
            val event = state.events.find { it.id == itemId }
            if (event == null) return
        } else if (itemType == "note" && itemId != -1L) {
            val note = state.notes.find { it.id == itemId }
            if (note == null || !note.reminderEnabled) return
        }

        val targetIdOrNull = if (itemId != -1L) itemId else null
        val remKey = CMRDefaults.reminderKey(itemType, targetIdOrNull, dateKey)
        if (remKey in state.dismissedReminderKeys) return

        // Avoid duplicate notifications for the same item on the same dateKey
        val alreadyExists = state.notifications.any {
            it.type == itemType && it.targetId == targetIdOrNull && it.dateKey == dateKey
        }
        if (!alreadyExists) {
            val nowMs = System.currentTimeMillis()
            val uniqueNotifId = maxOf(
                nowMs,
                (state.notifications.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val notifItem = NotificationItem(
                id = uniqueNotifId,
                title = title,
                message = message,
                timestamp = nowMs,
                isRead = false,
                type = itemType,
                targetId = targetIdOrNull,
                dateKey = dateKey
            )
            val updatedList = listOf(notifItem) + state.notifications
            val updatedState = state.copy(
                notifications = updatedList,
                unreadNotifications = updatedList.count { !it.isRead }
            )
            repository.saveState(updatedState)
        }

        val notifId = ReminderScheduler.requestCodeFor(itemType, itemId)
        val openSheet = if (itemType == ReminderScheduler.TYPE_SLEEP_WAKE) {
            ReminderScheduler.SHEET_SLEEP_QUALITY
        } else null
        val isPrayer = itemType == ReminderScheduler.TYPE_PRAYER_TIME
        val openRoute = when {
            isPrayer -> ReminderScheduler.ROUTE_PRAYER_ALERT
            itemType == ReminderScheduler.TYPE_SLEEP_WAKE || itemType == ReminderScheduler.TYPE_SLEEP_BEDTIME ->
                ReminderScheduler.ROUTE_JAM_TIDUR
            else -> null
        }

        ReminderScheduler.showSystemNotification(
            context = context,
            notificationId = notifId,
            title = title,
            message = message,
            openSheet = openSheet,
            openRoute = openRoute,
            channelId = if (isPrayer) ReminderScheduler.CHANNEL_ID_PRAYER else ReminderScheduler.CHANNEL_ID,
            singleVibrationOnly = isPrayer,
            prayerName = if (isPrayer) intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_NAME) else null,
            prayerTime = if (isPrayer) intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_TIME) else null,
            prayerCity = if (isPrayer) intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_CITY) else null
        )

        if (isPrayer) {
            ReminderScheduler.schedulePrayerReminders(
                context = context,
                state = state,
                nowMillis = System.currentTimeMillis() + 60_000L
            )
        }

        if (itemType == ReminderScheduler.TYPE_SLEEP_BEDTIME || itemType == ReminderScheduler.TYPE_SLEEP_WAKE) {
            // Add 60s buffer so an alarm firing slightly early does not reschedule itself for the same minute
            ReminderScheduler.scheduleSleepReminders(
                context = context,
                state = state,
                nowMillis = System.currentTimeMillis() + 60_000L
            )
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val repository = CMRRepository(context)
            val state = repository.loadState()
            ReminderScheduler.rescheduleAll(context, state)
        }
    }
}
