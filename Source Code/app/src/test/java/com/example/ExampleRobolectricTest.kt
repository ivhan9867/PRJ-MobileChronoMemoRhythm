package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ChronoMemo", appName)
  }

  @Test
  fun `verify initial CMRState default values`() {
    val state = com.example.data.CMRDefaults.createInitialState()
    assertEquals(0, state.tasks.size)
    assertEquals(0, state.events.size)
    assertEquals(0, state.courses.size)
    assertEquals(0, state.classAssignments.size)
    assertEquals(0, state.classSchedules.size)
    assertEquals(0, state.notes.size)
    assertEquals(0, state.studySessions.size)
    assertEquals(0, state.sleepLogs.size)
    assertEquals("WIB", state.timezone)
    // Verify fresh install launches directly into onboarding
    assertEquals(false, state.introSeen)
    assertEquals(false, state.isLoggedIn)
    assertEquals(0, state.seenTutorials.size)
  }

  @Test
  fun `verify repository save and load`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = com.example.data.CMRRepository(context)
    val state = repository.loadState()
    assertEquals(0, state.courses.size)
    assertEquals(0, state.classSchedules.size)
    assertEquals(false, state.introSeen)
    
    val modified = state.copy(userName = "Budi", introSeen = true, isLoggedIn = true, userEmail = "budi@gmail.com")
    repository.saveState(modified)
    val loaded = repository.loadState()
    assertEquals("Budi", loaded.userName)
    assertEquals(true, loaded.introSeen)
    assertEquals(true, loaded.isLoggedIn)
    assertEquals("budi@gmail.com", loaded.userEmail)
  }

  @Test
  fun `verify tracks default and persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = com.example.data.CMRRepository(context)
    val state = repository.loadState()
    assertEquals(0, state.tracks.size)

    val customTrack = com.example.model.TrackItem(
      id = 999L,
      title = "Lagu Download",
      artist = "Artis Lokal",
      color = "sage",
      duration = 240,
      uriString = "content://media/external/audio/media/123",
      isLocal = true
    )
    val unplayableTrack = com.example.model.TrackItem(
      id = 1000L,
      title = "Track Kosong",
      artist = "Mock",
      color = "peach",
      duration = 180,
      uriString = null,
      isLocal = false
    )
    val updatedState = state.copy(tracks = listOf(customTrack, unplayableTrack))
    repository.saveState(updatedState)

    val loaded = repository.loadState()
    // Verify only the playable track is kept, unplayable/empty is filtered out
    assertEquals(1, loaded.tracks.size)
    val found = loaded.tracks.find { it.id == 999L }
    org.junit.Assert.assertNotNull(found)
    assertEquals("Lagu Download", found?.title)
    assertEquals(true, found?.isLocal)
    assertEquals("content://media/external/audio/media/123", found?.uriString)
  }

  @Test
  fun `verify AgendaAgentService generates events and tasks from prompt`() {
    val service = com.example.ai.AgendaAgentService()
    val result = kotlinx.coroutines.runBlocking {
      service.planAgenda(
        userPrompt = "Atur jadwal kuliah besok jam 08:00-11:00 dan rapat jam 14:00",
        currentEvents = emptyList(),
        currentTasks = emptyList()
      )
    }
    org.junit.Assert.assertTrue(result.replyMessage.isNotBlank())
    org.junit.Assert.assertTrue(result.suggestedEvents.isNotEmpty())
    val kuliahEvent = result.suggestedEvents.find { it.time == "08:00" }
    org.junit.Assert.assertNotNull(kuliahEvent)
    assertEquals("11:00", kuliahEvent?.end)
  }

  @Test
  fun `verify seenTutorials persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = com.example.data.CMRRepository(context)
    val state = repository.loadState()
    assertEquals(0, state.seenTutorials.size)

    val updated = state.copy(seenTutorials = listOf("home", "calendar", "notes"))
    repository.saveState(updated)

    val loaded = repository.loadState()
    assertEquals(3, loaded.seenTutorials.size)
    org.junit.Assert.assertTrue(loaded.seenTutorials.contains("home"))
    org.junit.Assert.assertTrue(loaded.seenTutorials.contains("calendar"))
    org.junit.Assert.assertTrue(loaded.seenTutorials.contains("notes"))
  }

  @Test
  fun `verify studySessions and sleepLogs are empty by default and can be reset`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    val state = repository.loadState()
    assertEquals(0, state.studySessions.size)
    assertEquals(0, state.sleepLogs.size)

    val viewModel = com.example.viewmodel.CMRViewModel(application)
    // Add sample session and log
    val modified = viewModel.state.value.copy(
      studySessions = listOf(com.example.model.StudySessionRecord(1, "2026-11-12", 25, "Matematika")),
      sleepLogs = listOf(com.example.model.SleepLogRecord(1, "2026-11-12", 5))
    )
    repository.saveState(modified)
    assertEquals(1, repository.loadState().studySessions.size)
    assertEquals(1, repository.loadState().sleepLogs.size)

    viewModel.resetStudySessions()
    assertEquals(0, viewModel.state.value.studySessions.size)

    viewModel.resetSleepLogs()
    assertEquals(0, viewModel.state.value.sleepLogs.size)
  }

  @Test
  fun `verify task optional imageUri and event online offline links`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    // Save task with optional image
    viewModel.saveTask(
      title = "Tugas Biologi Praktikum",
      description = "Foto preparat mikroskop",
      date = "2026-11-12",
      time = "14:00",
      priority = "Tinggi",
      label = "Kelas",
      imageUri = "content://media/external/images/media/42"
    )
    val savedTask = viewModel.state.value.tasks.find { it.title == "Tugas Biologi Praktikum" }
    org.junit.Assert.assertNotNull(savedTask)
    assertEquals("content://media/external/images/media/42", savedTask?.imageUri)

    // Save offline event with mapsUrl
    viewModel.saveEvent(
      title = "Seminar Kampus",
      date = "2026-11-13",
      time = "09:00",
      end = "11:00",
      location = "Auditorium Lantai 3",
      type = "Kelas",
      isOnline = false,
      mapsUrl = "https://maps.google.com/?q=Auditorium",
      onlineMeetingUrl = null
    )
    val offlineEvent = viewModel.state.value.events.find { it.title == "Seminar Kampus" }
    org.junit.Assert.assertNotNull(offlineEvent)
    assertEquals(false, offlineEvent?.isOnline)
    assertEquals("https://maps.google.com/?q=Auditorium", offlineEvent?.mapsUrl)

    // Save online event with meeting link
    viewModel.saveEvent(
      title = "Webinar AI & Study Rhythm",
      date = "2026-11-14",
      time = "19:00",
      end = "20:30",
      location = "Google Meet",
      type = "Belajar",
      isOnline = true,
      mapsUrl = null,
      onlineMeetingUrl = "https://meet.google.com/abc-defg-hij"
    )
    val onlineEvent = viewModel.state.value.events.find { it.title == "Webinar AI & Study Rhythm" }
    org.junit.Assert.assertNotNull(onlineEvent)
    assertEquals(true, onlineEvent?.isOnline)
    assertEquals("https://meet.google.com/abc-defg-hij", onlineEvent?.onlineMeetingUrl)

    // Save note with multimedia attachments
    viewModel.saveNote(
      title = "Catatan Fisika Modern",
      body = "Rangkuman bab mekanika kuantum",
      label = "Belajar",
      color = "sky",
      pinned = true,
      courseId = null,
      images = listOf("content://media/external/images/101"),
      videos = listOf("content://media/external/video/202"),
      audios = listOf("content://media/external/audio/303"),
      links = listOf("https://id.wikipedia.org/wiki/Mekanika_kuantum")
    )
    val savedNote = viewModel.state.value.notes.find { it.title == "Catatan Fisika Modern" }
    org.junit.Assert.assertNotNull(savedNote)
    assertEquals(1, savedNote?.images?.size)
    assertEquals(1, savedNote?.videos?.size)
    assertEquals(1, savedNote?.audios?.size)
    assertEquals(1, savedNote?.links?.size)
    assertEquals("https://id.wikipedia.org/wiki/Mekanika_kuantum", savedNote?.links?.first())
  }

  @Test
  fun `verify event imageUri persistence, Google Maps URL parsing, and note deletion`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.viewmodel.CMRViewModel(application)
    val repository = com.example.data.CMRRepository(application)

    // 1. Test Google Maps place URL & query URL parsing
    val (placeName, placeUrl) = com.example.ui.components.parseGoogleMapsSelection(
      url = "https://www.google.com/maps/place/Perpustakaan+Pusat+UI/@-6.3646,106.8270,17z",
      pageTitle = "Perpustakaan Pusat UI - Google Maps",
      fallbackQuery = ""
    )
    assertEquals("Perpustakaan Pusat UI", placeName)
    org.junit.Assert.assertTrue(placeUrl.contains("google.com/maps/place/Perpustakaan+Pusat+UI"))

    val (queryName, queryUrl) = com.example.ui.components.parseGoogleMapsSelection(
      url = "https://www.google.com/maps/search/?api=1&query=Masjid+Istiqlal",
      pageTitle = "Google Maps",
      fallbackQuery = "Masjid Istiqlal"
    )
    assertEquals("Masjid Istiqlal", queryName)
    org.junit.Assert.assertTrue(queryUrl.contains("Masjid+Istiqlal"))

    // 2. Test event imageUri persistence
    viewModel.saveEvent(
      title = "Pameran Teknologi",
      date = "2026-11-15",
      time = "10:00",
      end = "12:00",
      location = placeName,
      type = "Pribadi",
      isOnline = false,
      mapsUrl = placeUrl,
      onlineMeetingUrl = null,
      imageUri = "file:///data/user/0/com.example/files/cmr_media/event_1.jpg"
    )
    val savedEvent = viewModel.state.value.events.find { it.title == "Pameran Teknologi" }
    org.junit.Assert.assertNotNull(savedEvent)
    assertEquals("file:///data/user/0/com.example/files/cmr_media/event_1.jpg", savedEvent?.imageUri)
    val reloaded = repository.loadState()
    val reloadedEvent = reloaded.events.find { it.title == "Pameran Teknologi" }
    assertEquals("file:///data/user/0/com.example/files/cmr_media/event_1.jpg", reloadedEvent?.imageUri)

    // 3. Test note creation and deletion
    viewModel.saveNote(
      title = "Catatan Sementara",
      body = "Untuk dihapus",
      label = "Pribadi",
      color = "mint",
      pinned = false,
      courseId = null
    )
    val createdNote = viewModel.state.value.notes.find { it.title == "Catatan Sementara" }
    org.junit.Assert.assertNotNull(createdNote)

    viewModel.deleteNote(createdNote!!.id)
    val afterDelete = viewModel.state.value.notes.find { it.id == createdNote.id }
    org.junit.Assert.assertNull(afterDelete)
  }

  @Test
  fun `verify leaveClass removes course, assignments, schedules, and unlinks notes`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    val seededCourse = com.example.model.CourseItem(
      id = 5001L,
      name = "Kalkulus Lanjut",
      teacher = "Dosen Uji",
      color = "indigo",
      code = "KAL21"
    )
    repository.saveState(com.example.data.CMRDefaults.createInitialState().copy(courses = listOf(seededCourse)))
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    val joinedCourse = viewModel.state.value.courses.find { it.code == "KAL21" }
    org.junit.Assert.assertNotNull(joinedCourse)
    val courseId = joinedCourse!!.id

    // Add assignment, schedule, and linked note for this class
    viewModel.addClassAssignment(courseId, "PR Integral", "Bab 5", "2026-11-20", "23:59")
    viewModel.addClassSchedule(courseId, "Kuliah Pagi", "Senin", "08:00", "09:30", "Ruang 201")
    viewModel.saveNote(
      title = "Catatan Kalkulus",
      body = "Materi limit dan turunan",
      label = "Kelas",
      color = "lavender",
      pinned = false,
      courseId = courseId
    )
    assertEquals(1, viewModel.state.value.classAssignments.count { it.courseId == courseId })
    assertEquals(1, viewModel.state.value.classSchedules.count { it.courseId == courseId })
    val linkedNote = viewModel.state.value.notes.find { it.title == "Catatan Kalkulus" }
    assertEquals(courseId, linkedNote?.courseId)

    // 2. Leave the class
    viewModel.leaveClass(courseId)

    // Verify course, class assignments, and class schedules are removed and note is unlinked
    org.junit.Assert.assertNull(viewModel.state.value.courses.find { it.id == courseId })
    assertEquals(0, viewModel.state.value.classAssignments.count { it.courseId == courseId })
    assertEquals(0, viewModel.state.value.classSchedules.count { it.courseId == courseId })
    val unlinkedNote = viewModel.state.value.notes.find { it.title == "Catatan Kalkulus" }
    org.junit.Assert.assertNotNull(unlinkedNote)
    org.junit.Assert.assertNull(unlinkedNote?.courseId)

    // 3. Test coordinate & DOM extraction in parseGoogleMapsSelection
    val (domName, domUrl) = com.example.ui.components.parseGoogleMapsSelection(
      url = "https://www.google.com/maps/@-6.175392,106.827153,17z",
      pageTitle = "Google Maps",
      fallbackQuery = "",
      domPlaceName = "Monumen Nasional"
    )
    assertEquals("Monumen Nasional", domName)
    org.junit.Assert.assertTrue(domUrl.contains("-6.175392,106.827153"))
  }

  @Test
  fun `verify reminder scheduling time calculation, persistence, and in-app notification check and delete`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.viewmodel.CMRViewModel(application)
    val repository = com.example.data.CMRRepository(application)

    // 1. Verify trigger timestamp calculation with lead time
    val exactMillis = com.example.alarm.ReminderScheduler.computeTriggerAtMillis("2026-11-15", "09:30", 0)
    val thirtyBeforeMillis = com.example.alarm.ReminderScheduler.computeTriggerAtMillis("2026-11-15", "09:30", 30)
    org.junit.Assert.assertNotNull(exactMillis)
    org.junit.Assert.assertNotNull(thirtyBeforeMillis)
    assertEquals(30L * 60L * 1000L, exactMillis!! - thirtyBeforeMillis!!)

    // 2. Verify task & event reminderMinutesBefore persistence
    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val nowCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MINUTE, -5) }
    val dueDateStr = sdfDate.format(nowCal.time)
    val dueTimeStr = sdfTime.format(nowCal.time)

    viewModel.saveTask(
      title = "Kumpulkan Laporan Lab",
      description = "PDF ke portal",
      date = dueDateStr,
      time = dueTimeStr,
      priority = "Tinggi",
      label = "Kelas",
      reminderMinutesBefore = 0
    )
    viewModel.saveEvent(
      title = "Rapat Organisasi",
      date = dueDateStr,
      time = dueTimeStr,
      end = "23:59",
      location = "Ruang B2",
      type = "Pribadi",
      reminderMinutesBefore = 10
    )

    val reloaded = repository.loadState()
    val persistedTask = reloaded.tasks.find { it.title == "Kumpulkan Laporan Lab" }
    val persistedEvent = reloaded.events.find { it.title == "Rapat Organisasi" }
    assertEquals(0, persistedTask?.reminderMinutesBefore)
    assertEquals(10, persistedEvent?.reminderMinutesBefore)

    // 3. Verify due reminders populate notifications without duplicates
    viewModel.syncDueReminders(System.currentTimeMillis())
    val initialNotifs = viewModel.state.value.notifications
    assertEquals(2, initialNotifs.size)
    assertEquals(2, viewModel.state.value.unreadNotifications)

    // Calling syncDueReminders again should not duplicate
    viewModel.syncDueReminders(System.currentTimeMillis())
    assertEquals(2, viewModel.state.value.notifications.size)

    // 4. Verify checking one notification by one updates unread count
    val firstNotif = initialNotifs[0]
    val secondNotif = initialNotifs[1]
    viewModel.toggleNotificationRead(firstNotif.id)
    assertEquals(1, viewModel.state.value.unreadNotifications)
    assertEquals(true, viewModel.state.value.notifications.find { it.id == firstNotif.id }?.isRead)
    assertEquals(false, viewModel.state.value.notifications.find { it.id == secondNotif.id }?.isRead)

    // 5. Verify deleting checked notifications removes only checked ones
    viewModel.deleteReadNotifications()
    assertEquals(1, viewModel.state.value.notifications.size)
    assertEquals(secondNotif.id, viewModel.state.value.notifications.first().id)

    // 6. Verify deleting single notification and clearing all
    viewModel.deleteNotification(secondNotif.id)
    assertEquals(0, viewModel.state.value.notifications.size)
    assertEquals(0, viewModel.state.value.unreadNotifications)
    assertEquals(0, repository.loadState().notifications.size)
  }

  @Test
  fun `verify recurring agenda creation, custom interval, single vs all edit, and single vs all delete`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.viewmodel.CMRViewModel(application)
    val repository = com.example.data.CMRRepository(application)

    // 1. Verify date generation for daily, custom 2-week, and monthly (month-end clamping)
    val dailyDates = com.example.data.CMRDefaults.generateRecurringDates("2026-11-01", 1, "DAY")
    assertEquals(60, dailyDates.size)
    assertEquals("2026-11-01", dailyDates[0])
    assertEquals("2026-11-02", dailyDates[1])

    val customBiWeekly = com.example.data.CMRDefaults.generateRecurringDates("2026-11-01", 2, "WEEK")
    assertEquals(52, customBiWeekly.size)
    assertEquals("2026-11-01", customBiWeekly[0])
    assertEquals("2026-11-15", customBiWeekly[1])
    assertEquals("2026-11-29", customBiWeekly[2])

    val monthlyEnd = com.example.data.CMRDefaults.generateRecurringDates("2026-01-31", 1, "MONTH")
    assertEquals("2026-01-31", monthlyEnd[0])
    assertEquals("2026-02-28", monthlyEnd[1])
    assertEquals("2026-03-31", monthlyEnd[2])

    assertEquals("Setiap 3 hari", com.example.data.CMRDefaults.formatRecurrenceLabel(3, "DAY"))
    assertEquals("Setiap minggu", com.example.data.CMRDefaults.formatRecurrenceLabel(1, "WEEK"))

    // 2. Create a custom recurring event (every 2 months)
    viewModel.saveEvent(
      title = "Kontrol Rutin",
      date = "2026-11-10",
      time = "08:00",
      end = "09:00",
      location = "Klinik Utama",
      type = "Pribadi",
      repeatInterval = 2,
      repeatUnit = "MONTH"
    )
    val series = viewModel.state.value.events.filter { it.title == "Kontrol Rutin" }
    assertEquals(24, series.size)
    val groupId = series.first().recurrenceGroupId
    org.junit.Assert.assertNotNull(groupId)
    assertEquals("2026-11-10", series[0].date)
    assertEquals("2027-01-10", series[1].date)

    // Verify persistence
    val reloaded = repository.loadState().events.filter { it.recurrenceGroupId == groupId }
    assertEquals(24, reloaded.size)
    assertEquals(2, reloaded.first().repeatInterval)
    assertEquals("MONTH", reloaded.first().repeatUnit)

    // 3. Edit ONLY a single occurrence (Google Calendar: Hanya acara ini)
    val secondOccurrence = series[1]
    viewModel.openSheet(com.example.model.SheetType.Event, secondOccurrence.id)
    viewModel.saveEvent(
      title = "Kontrol Khusus",
      date = secondOccurrence.date,
      time = "10:00",
      end = "11:00",
      location = "Klinik Cabang",
      type = "Pribadi",
      repeatInterval = 2,
      repeatUnit = "MONTH",
      editScope = com.example.model.EventEditScope.SINGLE
    )
    val afterSingleEdit = viewModel.state.value.events.filter { it.recurrenceGroupId == groupId }
    assertEquals(24, afterSingleEdit.size)
    assertEquals("Kontrol Khusus", afterSingleEdit.find { it.id == secondOccurrence.id }?.title)
    assertEquals("Kontrol Rutin", afterSingleEdit.find { it.id == series[0].id }?.title)

    // 4. Edit ALL occurrences in the series (preserving each occurrence's date)
    val firstOccurrence = series[0]
    viewModel.openSheet(com.example.model.SheetType.Event, firstOccurrence.id)
    viewModel.saveEvent(
      title = "Kontrol Gigi",
      date = firstOccurrence.date,
      time = "09:00",
      end = "10:00",
      location = "Klinik Sentral",
      type = "Pribadi",
      repeatInterval = 2,
      repeatUnit = "MONTH",
      editScope = com.example.model.EventEditScope.ALL
    )
    val afterAllEdit = viewModel.state.value.events.filter { it.recurrenceGroupId == groupId }
    assertEquals(24, afterAllEdit.size)
    org.junit.Assert.assertTrue(afterAllEdit.all { it.title == "Kontrol Gigi" && it.time == "09:00" })
    assertEquals("2026-11-10", afterAllEdit[0].date)
    assertEquals("2027-01-10", afterAllEdit[1].date)

    // 5. Delete single occurrence then delete entire remaining series
    viewModel.deleteEvent(secondOccurrence.id, com.example.model.EventEditScope.SINGLE)
    assertEquals(23, viewModel.state.value.events.count { it.recurrenceGroupId == groupId })

    viewModel.deleteEvent(firstOccurrence.id, com.example.model.EventEditScope.ALL)
    assertEquals(0, viewModel.state.value.events.count { it.recurrenceGroupId == groupId })
  }

  @Test
  fun `verify sleep schedule notifications and sleep quality feedback`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    repository.saveState(com.example.data.CMRDefaults.createInitialState())
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    // Choose a reference time: Monday 2026-11-09 05:00 local time
    val calBase = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 9, 5, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val morningMillis = calBase.timeInMillis

    // Next wake at 06:30 only on Rab (Wednesday) should jump 2 days ahead
    val nextWedWake = com.example.alarm.ReminderScheduler.computeNextSleepOccurrenceMillis(
      timeHHmm = "06:30",
      days = listOf("Rab"),
      nowMillis = morningMillis
    )
    org.junit.Assert.assertNotNull(nextWedWake)
    val wedCal = java.util.Calendar.getInstance().apply { timeInMillis = nextWedWake!! }
    assertEquals(java.util.Calendar.WEDNESDAY, wedCal.get(java.util.Calendar.DAY_OF_WEEK))
    assertEquals(6, wedCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(30, wedCal.get(java.util.Calendar.MINUTE))

    // Today occurrence check for Monday
    val todayMon = com.example.alarm.ReminderScheduler.computeTodaySleepOccurrenceMillis(
      timeHHmm = "06:30",
      days = listOf("Sen", "Sel"),
      nowMillis = morningMillis
    )
    org.junit.Assert.assertNotNull(todayMon)
    val todaySunMismatch = com.example.alarm.ReminderScheduler.computeTodaySleepOccurrenceMillis(
      timeHHmm = "06:30",
      days = listOf("Min"),
      nowMillis = morningMillis
    )
    org.junit.Assert.assertNull(todaySunMismatch)

    // Save sleep schedule and verify persistence
    viewModel.saveSleepSchedule(
      bedtime = "22:30",
      wakeTime = "06:30",
      days = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    )
    val savedSchedule = viewModel.state.value.sleepSchedule
    assertEquals("22:30", savedSchedule.bedtime)
    assertEquals("06:30", savedSchedule.wakeTime)
    assertEquals(7, savedSchedule.days.size)
    org.junit.Assert.assertTrue(savedSchedule.updatedAtMillis > 0L)
    val reloaded = repository.loadState().sleepSchedule
    assertEquals("22:30", reloaded.bedtime)
    assertEquals("06:30", reloaded.wakeTime)

    // Force an earlier updatedAtMillis in state so due-reminder check for a simulated morning at 06:35 catches 06:30 wake notification
    val simulatedWakeAnchor = java.util.Calendar.getInstance().apply {
      timeInMillis = System.currentTimeMillis()
      set(java.util.Calendar.HOUR_OF_DAY, 6)
      set(java.util.Calendar.MINUTE, 35)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val sixAmSameDay = simulatedWakeAnchor - 35L * 60L * 1000L
    // Test computeTodaySleepOccurrenceMillis & syncDueReminders when updatedAtMillis is before 06:30
    // Update updatedAtMillis directly in repo + re-create VM or via a fresh state with introSeen = true
    repository.saveState(
      repository.loadState().copy(
        introSeen = true,
        sleepSchedule = savedSchedule.copy(updatedAtMillis = sixAmSameDay)
      )
    )
    val syncedVm = com.example.viewmodel.CMRViewModel(application)
    syncedVm.syncDueReminders(nowMillis = simulatedWakeAnchor)

    val wakeNotif = syncedVm.state.value.notifications.find {
      it.type == com.example.alarm.ReminderScheduler.TYPE_SLEEP_WAKE
    }
    org.junit.Assert.assertNotNull(wakeNotif)
    assertEquals("Waktunya Bangun · Bagaimana tidurmu?", wakeNotif!!.title)

    // Calling syncDueReminders again at same timestamp must not duplicate
    val countBefore = syncedVm.state.value.notifications.size
    syncedVm.syncDueReminders(nowMillis = simulatedWakeAnchor)
    assertEquals(countBefore, syncedVm.state.value.notifications.size)

    // Tapping wake notification marks it read and recording sleep quality stores SleepLogRecord
    syncedVm.markNotificationRead(wakeNotif.id)
    assertEquals(true, syncedVm.state.value.notifications.find { it.id == wakeNotif.id }?.isRead)

    syncedVm.openSheet(com.example.model.SheetType.SleepQuality)
    syncedVm.recordSleepQuality(4)
    assertEquals(1, syncedVm.state.value.sleepLogs.size)
    assertEquals(4, syncedVm.state.value.sleepLogs.first().quality)
    org.junit.Assert.assertNull(syncedVm.activeSheet.value)
  }

  @Test
  fun `verify class assignment and schedule unified fields, edit, and delete`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    val seededCourse = com.example.model.CourseItem(
      id = 6001L,
      name = "Algoritma Lanjut",
      teacher = "Dosen Uji",
      color = "teal",
      code = "ALG01"
    )
    repository.saveState(com.example.data.CMRDefaults.createInitialState().copy(courses = listOf(seededCourse)))
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    val course = viewModel.state.value.courses.find { it.code == "ALG01" }
    org.junit.Assert.assertNotNull(course)
    val cId = course!!.id

    // 1. Share class assignment with priority, imageUri, and reminder
    viewModel.saveClassAssignment(
      courseId = cId,
      title = "Tugas Graf",
      description = "Implementasi Dijkstra",
      dueDate = "2026-11-20",
      dueTime = "23:59",
      priority = "Tinggi",
      label = "Kelas",
      imageUri = "file:///tmp/graf.jpg",
      reminderMinutesBefore = 30
    )
    val assignment = viewModel.state.value.classAssignments.find { it.title == "Tugas Graf" }
    org.junit.Assert.assertNotNull(assignment)
    assertEquals("Tinggi", assignment!!.priority)
    assertEquals("file:///tmp/graf.jpg", assignment.imageUri)
    assertEquals(30, assignment.reminderMinutesBefore)

    // Edit class assignment via editingId
    viewModel.openSheet(com.example.model.SheetType.AddClassAssignmentSheet, assignment.id)
    viewModel.saveClassAssignment(
      courseId = cId,
      title = "Tugas Graf Revisi",
      description = "Tambah Bellman-Ford",
      dueDate = "2026-11-21",
      dueTime = "20:00",
      priority = "Sedang",
      label = "Praktikum",
      imageUri = null,
      reminderMinutesBefore = 15
    )
    val editedAssignment = viewModel.state.value.classAssignments.find { it.id == assignment.id }
    org.junit.Assert.assertNotNull(editedAssignment)
    assertEquals("Tugas Graf Revisi", editedAssignment!!.title)
    assertEquals("Sedang", editedAssignment.priority)
    assertEquals(15, editedAssignment.reminderMinutesBefore)

    // Verify persistence of assignment fields
    val reloadedAssign = repository.loadState().classAssignments.find { it.id == assignment.id }
    assertEquals("Tugas Graf Revisi", reloadedAssign?.title)
    assertEquals(15, reloadedAssign?.reminderMinutesBefore)

    // 2. Share class schedule with Maps URL & recurrence, verify linked Calendar events
    viewModel.saveClassSchedule(
      courseId = cId,
      title = "Kuliah Tatap Muka",
      date = "2026-11-16",
      startTime = "08:00",
      endTime = "10:00",
      location = "Gedung Fasilkom",
      type = "Kelas",
      isOnline = false,
      mapsUrl = "https://www.google.com/maps/search/?api=1&query=-6.3649,106.8287",
      onlineMeetingUrl = null,
      imageUri = "file:///tmp/poster.jpg",
      reminderMinutesBefore = 10,
      repeatInterval = 1,
      repeatUnit = "WEEK"
    )
    val schedule = viewModel.state.value.classSchedules.find { it.title == "Kuliah Tatap Muka" }
    org.junit.Assert.assertNotNull(schedule)
    org.junit.Assert.assertNotNull(schedule!!.recurrenceGroupId)
    val linkedEventsCount = viewModel.state.value.events.count { it.recurrenceGroupId == schedule.recurrenceGroupId }
    org.junit.Assert.assertTrue(linkedEventsCount > 1)

    // Edit class schedule via editingId -> switch to Online Meet single session
    viewModel.openSheet(com.example.model.SheetType.AddClassScheduleSheet, schedule.id)
    viewModel.saveClassSchedule(
      courseId = cId,
      title = "Kuliah Online Pengganti",
      date = "2026-11-17",
      startTime = "13:00",
      endTime = "14:30",
      location = "Google Meet",
      type = "Kelas",
      isOnline = true,
      mapsUrl = null,
      onlineMeetingUrl = "https://meet.google.com/abc-defg-hij",
      imageUri = null,
      reminderMinutesBefore = 5,
      repeatInterval = 0,
      repeatUnit = "NONE"
    )
    val editedSchedule = viewModel.state.value.classSchedules.find { it.id == schedule.id }
    org.junit.Assert.assertNotNull(editedSchedule)
    assertEquals(true, editedSchedule!!.isOnline)
    assertEquals("https://meet.google.com/abc-defg-hij", editedSchedule.onlineMeetingUrl)
    assertEquals(1, viewModel.state.value.events.count { it.source == "class-schedule" && it.title.contains("Kuliah Online Pengganti") })

    // 3. Delete both class assignment & class schedule (removing linked calendar event)
    viewModel.deleteClassAssignment(assignment.id)
    assertEquals(0, viewModel.state.value.classAssignments.count { it.id == assignment.id })

    viewModel.deleteClassSchedule(schedule.id)
    assertEquals(0, viewModel.state.value.classSchedules.count { it.id == schedule.id })
    assertEquals(0, viewModel.state.value.events.count { it.source == "class-schedule" && it.title.contains("Kuliah Online Pengganti") })
  }

  @Test
  fun `verify Taurus AI suggestedEvents and suggestedTasks persist across restarts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = com.example.data.CMRRepository(context)
    val initial = com.example.data.CMRDefaults.createInitialState()

    val aiMessage = com.example.model.AgentMessageItem(
      id = "taurus-msg-1",
      role = "model",
      text = "Taurus merancang agenda Anda",
      suggestedEvents = listOf(
        com.example.model.CalendarEventItem(
          id = 101L,
          title = "Belajar Algoritma",
          time = "19:00",
          end = "20:30",
          location = "Meja Belajar",
          type = "Belajar",
          date = "2026-11-24",
          source = "ai-agent"
        )
      ),
      suggestedTasks = listOf(
        com.example.model.TaskItem(
          id = 202L,
          title = "Latihan Soal Graf",
          description = "Kerjakan 5 soal",
          label = "Belajar",
          time = "20:00",
          done = false,
          priority = "Tinggi",
          date = "2026-11-24"
        )
      ),
      applied = false,
      isOfflineFallback = true
    )

    repository.saveState(initial.copy(agentMessages = listOf(aiMessage)))
    val loaded = repository.loadState()
    assertEquals(1, loaded.agentMessages.size)
    val restored = loaded.agentMessages.first()
    assertEquals("taurus-msg-1", restored.id)
    assertEquals(true, restored.isOfflineFallback)
    assertEquals(1, restored.suggestedEvents.size)
    assertEquals("Belajar Algoritma", restored.suggestedEvents.first().title)
    assertEquals(1, restored.suggestedTasks.size)
    assertEquals("Latihan Soal Graf", restored.suggestedTasks.first().title)
  }

  @Test
  fun `verify deleted notifications are not re-triggered by syncDueReminders`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    repository.saveState(com.example.data.CMRDefaults.createInitialState())
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    val sdfDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
    val sdfTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val fiveMinsAgo = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MINUTE, -5) }
    val dateStr = sdfDate.format(fiveMinsAgo.time)
    val timeStr = sdfTime.format(fiveMinsAgo.time)

    viewModel.saveTask(
      title = "Tugas Uji Anti-Duplikat",
      description = "",
      date = dateStr,
      time = timeStr,
      priority = "Tinggi",
      label = "Pribadi",
      reminderMinutesBefore = 0
    )

    viewModel.syncDueReminders(System.currentTimeMillis())
    assertEquals(1, viewModel.state.value.notifications.size)
    val notifId = viewModel.state.value.notifications.first().id

    // Delete notification -> syncDueReminders must NOT re-create it
    viewModel.deleteNotification(notifId)
    assertEquals(0, viewModel.state.value.notifications.size)

    viewModel.syncNotificationsFromStorageAndDue()
    assertEquals(0, viewModel.state.value.notifications.size)
  }

  @Test
  fun `verify removeTrack before active index keeps current track index consistent`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    val tracks = listOf(
      com.example.model.TrackItem(1L, "Lagu A", "Artis", uriString = "content://a", isLocal = true),
      com.example.model.TrackItem(2L, "Lagu B", "Artis", uriString = "content://b", isLocal = true),
      com.example.model.TrackItem(3L, "Lagu C", "Artis", uriString = "content://c", isLocal = true)
    )
    repository.saveState(com.example.data.CMRDefaults.createInitialState().copy(tracks = tracks))
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    viewModel.playTrack(2) // Lagu C at index 2
    assertEquals(2, viewModel.state.value.music.trackIndex)

    // Removing Lagu A (index 0) shifts Lagu C to index 1
    viewModel.removeTrack(1L)
    assertEquals(1, viewModel.state.value.music.trackIndex)
    assertEquals("Lagu C", viewModel.state.value.tracks[viewModel.state.value.music.trackIndex].title)
  }

  @Test
  fun `verify navigateBack returns to originating tab instead of always Lainnya`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = com.example.viewmodel.CMRViewModel(application)

    viewModel.navigateToTab(com.example.model.MainTab.Beranda)
    viewModel.navigateToSub(com.example.model.SubRoute.AsistenAI)
    assertEquals(
      com.example.model.ScreenDestination.Sub(com.example.model.SubRoute.AsistenAI),
      viewModel.currentDestination.value
    )

    viewModel.navigateBack()
    assertEquals(
      com.example.model.ScreenDestination.Tab(com.example.model.MainTab.Beranda),
      viewModel.currentDestination.value
    )
  }

  @Test
  fun `verify sleep duration calculation, calendar sync, and Taurus fallback regex`() {
    assertEquals("8j", com.example.data.CMRDefaults.formatSleepDuration("22:00", "06:00"))
    assertEquals("7j 30m", com.example.data.CMRDefaults.formatSleepDuration("22:30", "06:00"))
    assertEquals("2j 15m", com.example.data.CMRDefaults.formatSleepDuration("13:00", "15:15"))

    val service = com.example.ai.AgendaAgentService()
    val result = kotlinx.coroutines.runBlocking {
      service.planAgenda(
        userPrompt = "Jadwalkan belajar matematika jam 09:00 sampai 11:00",
        currentEvents = emptyList(),
        currentTasks = emptyList()
      )
    }
    org.junit.Assert.assertTrue(result.suggestedEvents.any { it.time == "09:00" && it.end == "11:00" })

    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    repository.saveState(com.example.data.CMRDefaults.createInitialState())
    val viewModel = com.example.viewmodel.CMRViewModel(application)
    viewModel.saveStudySchedule("Fisika", "16:00", 30, 5, listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"))
    org.junit.Assert.assertTrue(viewModel.state.value.events.any { it.source == "study-schedule" && it.title.contains("Fisika") })
  }

  @Test
  fun `verify UserFirestoreRepository suggestedAgendaJson codec round-trip and length guard`() {
    val sampleEvents = listOf(
      com.example.model.CalendarEventItem(
        id = 101L,
        title = "Kuliah AI",
        time = "08:00",
        end = "10:00",
        location = "Ruang 301",
        type = "Kelas",
        date = "2026-11-24",
        source = "ai-agent"
      )
    )
    val sampleTasks = listOf(
      com.example.model.TaskItem(
        id = 202L,
        title = "Review Jurnal",
        description = "Ringkas 2 halaman",
        label = "Belajar",
        time = "19:00",
        done = false,
        priority = "Tinggi",
        date = "2026-11-24"
      )
    )

    val encoded = com.example.data.UserFirestoreRepository.encodeSuggestedAgendaJson(
      events = sampleEvents,
      tasks = sampleTasks,
      isOfflineFallback = false,
      modelUsed = "Gemini 3.8 Flash",
      fallbackReason = null
    )
    org.junit.Assert.assertNotNull(encoded)
    org.junit.Assert.assertTrue(encoded!!.length <= com.example.data.UserFirestoreRepository.MAX_SUGGESTED_JSON_LENGTH)

    val decoded = com.example.data.UserFirestoreRepository.decodeSuggestedAgendaJson(encoded)
    assertEquals(1, decoded.events.size)
    assertEquals("Kuliah AI", decoded.events.first().title)
    assertEquals(1, decoded.tasks.size)
    assertEquals("Review Jurnal", decoded.tasks.first().title)
    assertEquals("Gemini 3.8 Flash", decoded.modelUsed)
    assertEquals(false, decoded.isOfflineFallback)

    // Oversized payload must stay within Firestore 15,000-char rule limit
    val hugeTasks = (1..200).map { i ->
      com.example.model.TaskItem(
        id = i.toLong(),
        title = "Tugas Panjang $i",
        description = "Deskripsi sangat panjang ".repeat(15),
        label = "Belajar",
        time = "17:00",
        done = false,
        priority = "Sedang",
        date = "2026-11-25"
      )
    }
    val bounded = com.example.data.UserFirestoreRepository.encodeSuggestedAgendaJson(
      events = emptyList(),
      tasks = hugeTasks,
      isOfflineFallback = true,
      modelUsed = "Mode Offline",
      fallbackReason = "Koneksi internet bermasalah"
    )
    org.junit.Assert.assertNotNull(bounded)
    org.junit.Assert.assertTrue(bounded!!.length <= com.example.data.UserFirestoreRepository.MAX_SUGGESTED_JSON_LENGTH)
  }

  @Test
  fun `verify AgendaAgentService 7-day context summary and fallback diagnostics`() {
    val service = com.example.ai.AgendaAgentService()
    val today = com.example.data.CMRDefaults.toDateKey()
    val summary = service.buildContextSummary(
      todayStr = today,
      currentEvents = listOf(
        com.example.model.CalendarEventItem(
          id = 1L,
          title = "Diskusi Proyek",
          time = "10:00",
          end = "11:30",
          location = "Lab",
          type = "Kelas",
          date = today
        )
      ),
      currentTasks = listOf(
        com.example.model.TaskItem(
          id = 2L,
          title = "Kumpulkan Laporan",
          description = "PDF",
          label = "Kelas",
          time = "20:00",
          done = false,
          priority = "Tinggi",
          date = today
        )
      ),
      classAssignments = listOf(
        com.example.model.ClassAssignmentItem(
          id = 3L,
          courseId = 10L,
          title = "UAS Basis Data",
          dueDate = today,
          dueTime = "23:59",
          priority = "Tinggi",
          completed = false
        )
      ),
      sleepSchedule = com.example.model.SleepScheduleConfig(bedtime = "22:30", wakeTime = "05:30"),
      timezone = "WITA"
    )
    org.junit.Assert.assertTrue(summary.contains("Diskusi Proyek"))
    org.junit.Assert.assertTrue(summary.contains("Kumpulkan Laporan"))
    org.junit.Assert.assertTrue(summary.contains("UAS Basis Data"))
    org.junit.Assert.assertTrue(summary.contains("22:30–05:30"))
    org.junit.Assert.assertTrue(summary.contains("WITA"))

    val fallbackResult = kotlinx.coroutines.runBlocking {
      service.planAgenda(
        userPrompt = "Halo Taurus",
        currentEvents = emptyList(),
        currentTasks = emptyList()
      )
    }
    assertEquals(true, fallbackResult.isOfflineFallback)
    assertEquals("Mode Offline", fallbackResult.modelUsed)
    org.junit.Assert.assertFalse(fallbackResult.fallbackReason.isNullOrBlank())
  }

  @Test
  fun `verify CMRRepository persists agent message modelUsed and fallbackReason`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repository = com.example.data.CMRRepository(context)
    val msg = com.example.model.AgentMessageItem(
      id = "msg-taurus-1",
      role = "model",
      text = "Agenda siap diterapkan.",
      isOfflineFallback = true,
      modelUsed = "Mode Offline",
      fallbackReason = "App Check belum terverifikasi"
    )
    repository.saveState(com.example.data.CMRDefaults.createInitialState().copy(agentMessages = listOf(msg)))

    val loaded = repository.loadState()
    assertEquals(1, loaded.agentMessages.size)
    assertEquals("Mode Offline", loaded.agentMessages.first().modelUsed)
    assertEquals("App Check belum terverifikasi", loaded.agentMessages.first().fallbackReason)
  }

  @Test
  fun `verify firebase_applet_config defaults and AppCheckDiagnostics guard`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("ai-studio-android-remixcod-5a35609c-2f3f-4354-9bf3-5aeb4f9a6357", context.getString(R.string.firestore_database_id))
    assertEquals("gemini-3.8-flash", context.getString(R.string.taurus_primary_model))
    assertEquals("gemini-3.5-flash-lite", context.getString(R.string.taurus_fallback_model))
    assertEquals("Gemini 3.8 Flash", com.example.ai.AgendaAgentService.formatModelDisplayName("gemini-3.8-flash"))
    assertEquals("Gemini 3.5 Flash-Lite", com.example.ai.AgendaAgentService.formatModelDisplayName("gemini-3.5-flash-lite"))

    com.example.util.AppCheckDiagnostics.resetForTesting()
    assertEquals(true, com.example.util.AppCheckDiagnostics.markInstalledIfNeeded())
    assertEquals(false, com.example.util.AppCheckDiagnostics.markInstalledIfNeeded())

    // AuthManager.resolveWebClientId safely returns non-empty Web Client ID when google-services.json has oauth_client, or null without throwing
    val resolvedClientId = com.example.auth.AuthManager.resolveWebClientId(context)
    if (resolvedClientId != null) {
      org.junit.Assert.assertTrue(resolvedClientId.endsWith(".apps.googleusercontent.com"))
    }
  }

  @Test
  fun `verify CMRRepository survives JSON null fields without wiping user state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences("cmr_state_v6", Context.MODE_PRIVATE)
    val jsonWithNulls = """
      {
        "userName": "Tester QA",
        "introSeen": true,
        "tasks": [
          {
            "id": 701,
            "title": "Tugas Null Field",
            "description": "Uji null",
            "label": "Pribadi",
            "time": "10:00",
            "done": false,
            "priority": "Sedang",
            "date": "2026-11-24",
            "createdFromNoteId": null,
            "imageUri": null,
            "reminderMinutesBefore": null
          }
        ],
        "events": [
          {
            "id": 801,
            "title": "Acara Null Source",
            "time": "09:00",
            "end": "10:00",
            "location": "",
            "type": "Pribadi",
            "date": "2026-11-24",
            "source": null
          }
        ]
      }
    """.trimIndent()
    prefs.edit().putString("state_json", jsonWithNulls).commit()

    val loaded = com.example.data.CMRRepository(context).loadState()
    assertEquals("Tester QA", loaded.userName)
    assertEquals(1, loaded.tasks.size)
    org.junit.Assert.assertNull(loaded.tasks.first().createdFromNoteId)
    org.junit.Assert.assertNull(loaded.tasks.first().reminderMinutesBefore)
    assertEquals(1, loaded.events.size)
    org.junit.Assert.assertNull(loaded.events.first().source)
  }

  @Test
  fun `verify sleep alarm buffer prevents double-fire and music seek clamps cleanly`() {
    val cal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 24, 21, 59, 59)
      set(java.util.Calendar.MILLISECOND, 500)
    }
    val earlyFireMillis = cal.timeInMillis
    val allDays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    // Without buffer, 21:59:59.500 would schedule 22:00:00.000 (500ms later)
    val bufferedNext = com.example.alarm.ReminderScheduler.computeNextSleepOccurrenceMillis(
      timeHHmm = "22:00",
      days = allDays,
      nowMillis = earlyFireMillis + 60_000L
    )
    org.junit.Assert.assertNotNull(bufferedNext)
    org.junit.Assert.assertTrue(bufferedNext!! - earlyFireMillis > 12L * 60L * 60L * 1000L)

    // Verify music seek clamping & single auto-sign-in guard
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.CMRRepository(application)
    repository.saveState(
      com.example.data.CMRDefaults.createInitialState().copy(
        tracks = listOf(
          com.example.model.TrackItem(1L, "Lagu Uji", "Artis", duration = 120, uriString = "content://test/1", isLocal = true)
        )
      )
    )
    val vm = com.example.viewmodel.CMRViewModel(application)
    assertEquals(true, vm.shouldAttemptAutoSignIn())
    assertEquals(false, vm.shouldAttemptAutoSignIn())

    vm.setMusicSeek(999)
    assertEquals(120, vm.state.value.music.seekSeconds)
    vm.setMusicSeek(-15)
    assertEquals(0, vm.state.value.music.seekSeconds)
  }

  @Test
  fun `verify v2 FocusHub navigation, task focus link, and dailyGoalMinutes persistence`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.viewmodel.CMRViewModel(application)

    // SubRoute.Tugas and SubRoute.JamBelajar route cleanly to MainTab.Fokus
    vm.navigateToSub(com.example.model.SubRoute.Tugas)
    assertEquals(com.example.model.ScreenDestination.Tab(com.example.model.MainTab.Fokus), vm.currentDestination.value)
    assertEquals(com.example.model.FocusHubTab.TUGAS, vm.focusHubTab.value)

    vm.navigateToSub(com.example.model.SubRoute.JamBelajar)
    assertEquals(com.example.model.ScreenDestination.Tab(com.example.model.MainTab.Fokus), vm.currentDestination.value)
    assertEquals(com.example.model.FocusHubTab.POMODORO, vm.focusHubTab.value)

    // Linking a task to Pomodoro updates state & switches to Pomodoro tab
    vm.startFocusForTask("Makalah IMK Bab 3")
    assertEquals("Makalah IMK Bab 3", vm.state.value.studySchedule.linkedTaskTitle)
    assertEquals(com.example.model.FocusHubTab.POMODORO, vm.focusHubTab.value)

    // Saving dailyGoalMinutes persists through CMRRepository
    vm.saveStudySchedule("Algoritma", "19:00", 30, 10, listOf("Sen", "Rab"), dailyGoalMinutes = 150)
    val reloaded = com.example.data.CMRRepository(application).loadState()
    assertEquals(150, reloaded.studySchedule.dailyGoalMinutes)
    assertEquals("Makalah IMK Bab 3", reloaded.studySchedule.linkedTaskTitle)
  }

  @Test
  fun `verify Taurus AI Dual-Mode REST helpers, runtime API key, and selective apply`() {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val service = com.example.ai.AgendaAgentService.fromContext(application)

    // Runtime API key persistence
    com.example.ai.AgendaAgentService.saveRuntimeApiKey(application, "AIzaTestKey123")
    assertEquals("AIzaTestKey123", com.example.ai.AgendaAgentService.getRuntimeApiKey(application))
    assertEquals(true, service.isDirectApiKeyConfigured())

    // Verify REST request body & response text extraction
    val reqBody = service.buildRestRequestBody(emptyList(), "Jadwalkan belajar besok")
    assertEquals("application/json", reqBody.getJSONObject("generationConfig").getString("responseMimeType"))
    val mockRestResponse = """
      {
        "candidates": [{
          "content": {
            "parts": [{
              "text": "{\"message\":\"Siap!\",\"events\":[{\"title\":\"Belajar IMK\",\"date\":\"2026-12-01\",\"time\":\"09:00\",\"endTime\":\"10:30\",\"location\":\"Kamar\",\"type\":\"Belajar\"}],\"tasks\":[{\"title\":\"Ringkas Bab 4\",\"date\":\"2026-12-01\",\"time\":\"11:00\",\"priority\":\"Tinggi\"}]}"
            }]
          }
        }]
      }
    """.trimIndent()
    val extracted = service.extractTextFromGeminiRestResponse(mockRestResponse)
    org.junit.Assert.assertNotNull(extracted)
    val parsed = service.parseAgendaResponse(extracted!!, "2026-12-01", "Gemini 2.5 Flash · API Key")
    assertEquals("Siap!", parsed.replyMessage)
    assertEquals(1, parsed.suggestedEvents.size)
    assertEquals(1, parsed.suggestedTasks.size)
    assertEquals("Gemini 2.5 Flash · API Key", parsed.modelUsed)

    // Clean up runtime key
    com.example.ai.AgendaAgentService.saveRuntimeApiKey(application, "")
    assertEquals(null, com.example.ai.AgendaAgentService.getRuntimeApiKey(application))

    // Selective apply in ViewModel applies only checked items
    val ev1 = com.example.model.CalendarEventItem(101L, "Kuliah Pagi", "08:00", "10:00", "Kampus", "Kelas", "2026-12-01")
    val ev2 = com.example.model.CalendarEventItem(102L, "Rapat Sore", "15:00", "16:00", "Lab", "Pribadi", "2026-12-01")
    val t1 = com.example.model.TaskItem(201L, "Tugas A", date = "2026-12-01")
    val t2 = com.example.model.TaskItem(202L, "Tugas B", date = "2026-12-01")
    val msg = com.example.model.AgentMessageItem(
      id = "msg_selective_1",
      role = "model",
      text = "Rencana siap",
      suggestedEvents = listOf(ev1, ev2),
      suggestedTasks = listOf(t1, t2)
    )
    com.example.data.CMRRepository(application).saveState(
      com.example.data.CMRDefaults.createInitialState().copy(agentMessages = listOf(msg))
    )
    val vm = com.example.viewmodel.CMRViewModel(application)
    vm.applyAgentAgenda("msg_selective_1", selectedEventIds = setOf(101L), selectedTaskIds = setOf(202L))
    assertEquals(1, vm.state.value.events.size)
    assertEquals("Kuliah Pagi", vm.state.value.events.first().title)
    assertEquals(1, vm.state.value.tasks.size)
    assertEquals("Tugas B", vm.state.value.tasks.first().title)
    assertEquals(true, vm.state.value.agentMessages.first().applied)
  }

  @Test
  fun `verify RhythmEngine scoring, focus streak, conflict detection, and adaptive mood`() {
    val today = java.util.Date()
    val todayKey = com.example.data.CMRDefaults.toDateKey(today)
    val yesterdayKey = com.example.data.CMRDefaults.toDateKey(com.example.data.CMRDefaults.addDays(today, -1))
    val twoDaysAgoKey = com.example.data.CMRDefaults.toDateKey(com.example.data.CMRDefaults.addDays(today, -2))

    val evA = com.example.model.CalendarEventItem(1L, "Kuliah IMK", "09:00", "11:00", "Ruang 301", "Kelas", todayKey)
    val evB = com.example.model.CalendarEventItem(2L, "Rapat Proyek", "10:30", "12:00", "Lab", "Pribadi", todayKey)
    val evC = com.example.model.CalendarEventItem(3L, "Belajar Sore", "15:00", "16:30", "Perpus", "Belajar", todayKey)
    val evSleep = com.example.model.CalendarEventItem(4L, "Jadwal Tidur", "22:00", "06:00", "", "Tidur", todayKey, source = "sleep-schedule")

    val conflicts = com.example.util.RhythmEngine.findConflicts(listOf(evA, evB, evC, evSleep), todayKey)
    assertEquals(1, conflicts.size)
    assertEquals("Kuliah IMK", conflicts.first().first.title)
    assertEquals("Rapat Proyek", conflicts.first().second.title)

    // Preview candidate overlap check against existing events
    val candidate = com.example.model.CalendarEventItem(99L, "Diskusi AI", "10:00", "11:30", "", "Belajar", todayKey)
    val hits = com.example.util.RhythmEngine.findConflictsAgainstExisting(candidate, listOf(evA, evC, evSleep))
    assertEquals(1, hits.size)
    assertEquals("Kuliah IMK", hits.first().title)

    // Focus streak across 3 consecutive days
    val sessions = listOf(
      com.example.model.StudySessionRecord(10L, twoDaysAgoKey, 30, "IMK"),
      com.example.model.StudySessionRecord(11L, yesterdayKey, 45, "IMK"),
      com.example.model.StudySessionRecord(12L, todayKey, 60, "IMK")
    )
    val state = com.example.data.CMRDefaults.createInitialState().copy(
      events = listOf(evA, evB, evC, evSleep),
      studySessions = sessions,
      sleepLogs = listOf(com.example.model.SleepLogRecord(20L, todayKey, 4)),
      dailyMood = "Segar",
      dailyMoodDate = todayKey
    )
    val snapshot = com.example.util.RhythmEngine.computeSnapshot(state, today)
    assertEquals(3, snapshot.focusStreakDays)
    assertEquals(7, snapshot.weeklyPoints.size)
    assertEquals(60, snapshot.todayFocusMinutes)
    assertEquals(135, snapshot.weeklyFocusMinutes)
    assertEquals(1, snapshot.todayConflicts.size)
    assertEquals("Perlu Jeda", snapshot.statusLabel)
    org.junit.Assert.assertTrue(snapshot.overallScore in 0..100)

    // Verify ViewModel mood persistence, adaptive preset, and Zen mode toggle
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.viewmodel.CMRViewModel(application)
    vm.setDailyMood("Lelah")
    assertEquals("Lelah", vm.state.value.dailyMood)
    assertEquals("Lelah", com.example.data.CMRRepository(application).loadState().dailyMood)

    vm.applyAdaptivePomodoroPreset(15, 5)
    assertEquals(15, vm.state.value.studySchedule.focusMinutes)
    assertEquals(5, vm.state.value.studySchedule.breakMinutes)
    assertEquals(15 * 60, vm.focusSecondsLeft.value)

    vm.setZenFocusMode(true)
    assertEquals(true, vm.zenFocusMode.value)
    vm.setZenFocusMode(false)
    assertEquals(false, vm.zenFocusMode.value)
  }

  @Test
  fun `verify QuickCaptureParser, DayTimelineHelper free slots, and Weekly Digest`() {
    val today = java.util.Date()
    val tomorrowKey = com.example.data.CMRDefaults.toDateKey(com.example.data.CMRDefaults.addDays(today, 1))

    // Event capture with Indonesian date & time
    val parsedEvent = com.example.util.QuickCaptureParser.parse("Presentasi IMK besok 10:00-11:30", today)
    org.junit.Assert.assertNotNull(parsedEvent)
    assertEquals(com.example.util.QuickCaptureType.EVENT, parsedEvent!!.type)
    assertEquals("Presentasi IMK", parsedEvent.title)
    assertEquals(tomorrowKey, parsedEvent.dateKey)
    assertEquals("10:00", parsedEvent.startTime)
    assertEquals("11:30", parsedEvent.endTime)
    assertEquals("Kelas", parsedEvent.category)

    // Task capture with priority & period
    val parsedTask = com.example.util.QuickCaptureParser.parse("Kumpulkan tugas laporan besok jam 8 malam penting", today)
    org.junit.Assert.assertNotNull(parsedTask)
    assertEquals(com.example.util.QuickCaptureType.TASK, parsedTask!!.type)
    assertEquals("20:00", parsedTask.startTime)
    assertEquals("Tinggi", parsedTask.priority)
    assertEquals(tomorrowKey, parsedTask.dateKey)

    // Free slot computation on chronological day timeline
    val dayItems = listOf(
      com.example.ui.screens.CalendarCombinedItem(1L, "Kuliah Pagi", tomorrowKey, "08:00", "10:00", "R.101", "Kelas", false),
      com.example.ui.screens.CalendarCombinedItem(2L, "Rapat Siang", tomorrowKey, "13:00", "14:00", "Lab", "Pribadi", false)
    )
    val freeSlots = com.example.ui.components.DayTimelineHelper.computeFreeSlots(dayItems)
    assertEquals(1, freeSlots.size)
    assertEquals(180, freeSlots[0]?.durationMinutes)
    assertEquals("3j", com.example.ui.components.DayTimelineHelper.formatDurationIndonesian(180))

    // Weekly digest text generation & ViewModel quick capture save
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.viewmodel.CMRViewModel(application)
    vm.saveQuickCapture(parsedEvent)
    vm.saveQuickCapture(parsedTask)
    assertEquals(1, vm.state.value.events.count { it.title == "Presentasi IMK" })
    assertEquals(1, vm.state.value.tasks.count { it.priority == "Tinggi" })

    val snap = com.example.util.RhythmEngine.computeSnapshot(vm.state.value, today)
    val digest = com.example.util.RhythmEngine.buildWeeklyDigestText(snap, "Tester", 120)
    org.junit.Assert.assertTrue(digest.contains("Ringkasan Ritme Mingguan ChronoMemo"))
    org.junit.Assert.assertTrue(digest.contains("Skor Ritme Hari Ini"))
  }

  @Test
  fun `verify Calendar free slot ignores tasks, ongoing progress, and event prefill draft`() {
    val dateKey = "2026-12-05"
    val eventMorning = com.example.ui.screens.CalendarCombinedItem(
      id = 101L,
      title = "Kuliah IMK",
      date = dateKey,
      time = "08:00",
      end = "10:00",
      location = "R.204",
      type = "Kelas",
      isTask = false
    )
    val taskMidday = com.example.ui.screens.CalendarCombinedItem(
      id = 102L,
      title = "Kumpulkan Wireframe",
      date = dateKey,
      time = "10:30",
      end = "10:30",
      location = "Prioritas Tinggi",
      type = "Kelas",
      isTask = true,
      isDone = false,
      priority = "Tinggi"
    )
    val eventNoon = com.example.ui.screens.CalendarCombinedItem(
      id = 103L,
      title = "Rapat Kelompok",
      date = dateKey,
      time = "12:00",
      end = "13:00",
      location = "Lab AI",
      type = "Pribadi",
      isTask = false
    )

    // 1. Free slots strictly ignore tasks sandwiched between events
    val slots = com.example.ui.components.DayTimelineHelper.computeFreeSlots(
      listOf(eventMorning, taskMidday, eventNoon)
    )
    assertEquals(1, slots.size)
    assertEquals("10:00", slots[0]?.startTime)
    assertEquals("12:00", slots[0]?.endTime)
    assertEquals(120, slots[0]?.durationMinutes)

    // 2. Duration label & ongoing progress
    assertEquals("2j", com.example.ui.components.DayTimelineHelper.computeEventDurationLabel(eventMorning))
    org.junit.Assert.assertNull(com.example.ui.components.DayTimelineHelper.computeEventDurationLabel(taskMidday))

    // Midpoint of 08:00-10:00 is 09:00 = 540 minutes
    val midProgress = com.example.ui.components.DayTimelineHelper.computeOngoingProgress(
      item = eventMorning,
      isToday = true,
      nowMinutes = 9 * 60
    )
    org.junit.Assert.assertNotNull(midProgress)
    assertEquals(0.5f, midProgress!!, 0.01f)
    org.junit.Assert.assertNull(
      com.example.ui.components.DayTimelineHelper.computeOngoingProgress(eventMorning, isToday = false, nowMinutes = 9 * 60)
    )
    org.junit.Assert.assertNull(
      com.example.ui.components.DayTimelineHelper.computeOngoingProgress(eventMorning, isToday = true, nowMinutes = 11 * 60)
    )
    org.junit.Assert.assertNull(
      com.example.ui.components.DayTimelineHelper.computeOngoingProgress(taskMidday, isToday = true, nowMinutes = 10 * 60 + 30)
    )

    // 3. ViewModel event draft prefill lifecycle
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val vm = com.example.viewmodel.CMRViewModel(application)
    vm.openEventSheetWithPrefill(dateKey = dateKey, startTime = "10:00", endTime = "12:00")
    assertEquals(com.example.model.SheetType.Event, vm.activeSheet.value)
    org.junit.Assert.assertNull(vm.editingId.value)
    assertEquals(dateKey, vm.eventDraftPrefill.value?.dateKey)
    assertEquals("10:00", vm.eventDraftPrefill.value?.startTime)
    assertEquals("12:00", vm.eventDraftPrefill.value?.endTime)

    vm.closeSheet()
    org.junit.Assert.assertNull(vm.activeSheet.value)
    org.junit.Assert.assertNull(vm.eventDraftPrefill.value)
  }

  @Test
  fun `verify Taurus REST fallback chain, in-place reschedule, and reactive API key diagnostics`() {
    // 1. Direct REST model chain preserves configured models first and appends public fallbacks
    val chain = com.example.ai.AgendaAgentService.resolveRestModelChain(
      listOf("gemini-3.8-flash", "gemini-3.5-flash-lite")
    )
    assertEquals(
      listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-2.5-flash", "gemini-2.5-flash-lite"),
      chain
    )
    assertEquals("Gemini 2.5 Flash", com.example.ai.AgendaAgentService.formatModelDisplayName("gemini-2.5-flash"))

    // 2. parseAgendaResponse extracts replacesEventId cleanly
    val service = com.example.ai.AgendaAgentService()
    val rawRescheduleJson = """
      {
        "message": "Jadwal Rapat Proyek digeser ke 13:00 agar tidak bentrok.",
        "events": [{
          "title": "Rapat Proyek",
          "date": "2026-12-08",
          "time": "13:00",
          "endTime": "14:00",
          "location": "Lab",
          "type": "Pribadi",
          "replacesEventId": "501"
        }],
        "tasks": []
      }
    """.trimIndent()
    val parsed = service.parseAgendaResponse(rawRescheduleJson, "2026-12-08", "Gemini 3.8 Flash")
    assertEquals(1, parsed.suggestedEvents.size)
    assertEquals(501L, parsed.suggestedEvents.first().replacesEventId)

    // 3. applyAgentAgenda updates the replaced event in-place without duplicating it
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val existingEvent = com.example.model.CalendarEventItem(
      id = 501L,
      title = "Rapat Proyek",
      time = "09:00",
      end = "10:00",
      location = "Lab",
      type = "Pribadi",
      date = "2026-12-08"
    )
    val rescheduleMsg = com.example.model.AgentMessageItem(
      id = "msg_reschedule_501",
      role = "model",
      text = parsed.replyMessage,
      suggestedEvents = parsed.suggestedEvents
    )
    com.example.data.CMRRepository(application).saveState(
      com.example.data.CMRDefaults.createInitialState().copy(
        events = listOf(existingEvent),
        agentMessages = listOf(rescheduleMsg)
      )
    )
    val vm = com.example.viewmodel.CMRViewModel(application)
    vm.applyAgentAgenda("msg_reschedule_501")
    assertEquals(1, vm.state.value.events.size)
    assertEquals(501L, vm.state.value.events.first().id)
    assertEquals("13:00", vm.state.value.events.first().time)
    assertEquals("14:00", vm.state.value.events.first().end)
    org.junit.Assert.assertNull(vm.state.value.events.first().replacesEventId)

    // 4. Reactive API key StateFlow & Firebase diagnostics
    vm.saveRuntimeGeminiApiKey("AIzaReactiveKey999")
    assertEquals(true, vm.customGeminiApiKeyActive.value)
    assertEquals(true, vm.getFirebaseDiagnostics().isDirectApiKeyActive)
    vm.saveRuntimeGeminiApiKey("")
    assertEquals(false, vm.customGeminiApiKeyActive.value)
    assertEquals(false, vm.getFirebaseDiagnostics().isDirectApiKeyActive)
  }
}
