package com.example.ai

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.data.CMRDefaults
import com.example.model.AgentMessageItem
import com.example.model.CalendarEventItem
import com.example.model.ClassAssignmentItem
import com.example.model.SleepScheduleConfig
import com.example.model.TaskItem
import com.example.util.AppCheckDiagnostics
import com.example.util.AppCheckStatus
import com.example.util.RhythmEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

private const val TAG = "AgendaAgentService"

data class AgentAgendaResult(
    val replyMessage: String,
    val suggestedEvents: List<CalendarEventItem> = emptyList(),
    val suggestedTasks: List<TaskItem> = emptyList(),
    val isOfflineFallback: Boolean = false,
    val modelUsed: String? = null,
    val fallbackReason: String? = null
)

class AgendaAgentService(
    private val modelChain: List<String> = DEFAULT_MODEL_CHAIN,
    private val apiKeyProvider: () -> String? = { resolveBuildConfigGeminiApiKey() }
) {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(11, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Volatile
    private var preferredRestModel: String? = null

    @Volatile
    private var preferredFirebaseModel: String? = null

    // Clean, robust JSON schema without problematic nullable declarations in objects
    private val agendaSchema = Schema.obj(
        properties = mapOf(
            "message" to Schema.string(description = "Pesan penjelasan atau saran ramah dalam bahasa Indonesia dari Capi AI"),
            "events" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Nama agenda / acara"),
                        "date" to Schema.string(description = "Tanggal acara format YYYY-MM-DD"),
                        "time" to Schema.string(description = "Waktu mulai format HH:MM (24 jam)"),
                        "endTime" to Schema.string(description = "Waktu selesai format HH:MM (24 jam)"),
                        "location" to Schema.string(description = "Lokasi acara"),
                        "type" to Schema.string(description = "Tipe: Pribadi, Kelas, Belajar, atau Tidur"),
                        "replacesEventId" to Schema.string(description = "Opsional: ID angka acara lama dari konteks jika saran ini memindahkan/mengganti jadwal lama yang bentrok")
                    ),
                    optionalProperties = listOf("location", "type", "replacesEventId")
                ),
                description = "Daftar jadwal agenda baru yang dirancang oleh Capi AI"
            ),
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul tugas"),
                        "description" to Schema.string(description = "Deskripsi tugas"),
                        "priority" to Schema.string(description = "Prioritas: Tinggi, Sedang, atau Rendah"),
                        "time" to Schema.string(description = "Jam target format HH:MM"),
                        "date" to Schema.string(description = "Tanggal target format YYYY-MM-DD")
                    ),
                    optionalProperties = listOf("description", "priority", "time")
                ),
                description = "Daftar to-do atau tugas yang perlu diselesaikan"
            )
        ),
        optionalProperties = listOf("events", "tasks")
    )

    private val capiSystemInstructionText = """
        Anda adalah Capi, maskot capybara sekaligus Asisten AI Agenda & Ritme Mahasiswa resmi di aplikasi Capydence.
        Peran Anda adalah membantu mahasiswa menyusun, mengatur ulang, dan merapikan jadwal harian/mingguan serta daftar tugas secara realistis dan seimbang.

        Aturan wajib:
        1. Selalu jawab dengan ramah, hangat, ringkas, dan jelas dalam Bahasa Indonesia sebagai Capi.
        2. Gunakan konteks jadwal 7 hari ke depan, tugas aktif, tugas kelas, jadwal tidur, dan jadwal sholat (jika tersedia) agar rekomendasi TIDAK bentrok, tidak menabrak jam tidur, dan menyisakan jeda 15-20 menit di sekitar waktu sholat (kecuali diminta).
        3. Hormati riwayat percakapan sebelumnya jika pengguna meminta revisi (misal memindahkan jam, mengubah tanggal, atau menambah tugas dari rencana sebelumnya).
        4. Format tanggal wajib YYYY-MM-DD dan format jam wajib 24-jam HH:mm (contoh: '08:00', '14:30', '20:00'). Pastikan endTime > time kecuali tipe 'Tidur'.
        5. Jika pengguna hanya menyapa atau bertanya umum tanpa meminta penjadwalan, jawab ramah di 'message' dan kosongkan 'events' & 'tasks'.
        6. Jika pengguna meminta merapikan bentrok atau menggeser jadwal lama yang sudah ada, sertakan ID angka acara lama dari konteks ([id=...]) ke field 'replacesEventId' agar aplikasi memindahkan jadwal tersebut tanpa menduplikasinya.
        7. Jangan pernah mengklaim sudah menghapus jadwal secara langsung karena aplikasi tidak menghapus jadwal otomatis dari chat; jika diminta menghapus jadwal, beri tahu pengguna dengan jujur agar mengetuk acara di tab Kalender lalu pilih Hapus, dan tawarkan menyusun ulang jadwal pengganti yang lebih rapi.
        8. ATURAN KETAT GAMBAR: Jika pengguna melampirkan gambar, HANYA proses gambar yang berkaitan dengan jadwal (jadwal kuliah/sekolah, kalender, tabel kegiatan, poster acara/ujian, daftar tugas/deadline, atau catatan belajar) untuk diekstrak menjadi saran 'events' dan/atau 'tasks'. Jika gambar di luar konteks penjadwalan/belajar (misalnya selfie, foto makanan, meme, pemandangan, hewan, atau foto acak lainnya), TOLAK dengan ramah dan singkat di 'message' (jelaskan bahwa Capi hanya bisa memproses gambar jadwal, tugas, atau catatan belajar) dan wajib kosongkan 'events' serta 'tasks'.
    """.trimIndent()

    private val capiSystemInstruction: Content = content {
        text(capiSystemInstructionText)
    }

    private val modelCache = mutableMapOf<String, GenerativeModel>()

    fun isDirectApiKeyConfigured(): Boolean = !apiKeyProvider()?.trim().isNullOrBlank()

    private fun getOrCreateModel(modelName: String): GenerativeModel {
        return modelCache.getOrPut(modelName) {
            val config = generationConfig {
                responseMimeType = "application/json"
                responseSchema = agendaSchema
                temperature = 0.5f
                maxOutputTokens = 1024
            }
            Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = modelName,
                generationConfig = config,
                systemInstruction = capiSystemInstruction
            )
        }
    }

    suspend fun planAgenda(
        userPrompt: String,
        currentEvents: List<CalendarEventItem>,
        currentTasks: List<TaskItem>,
        conversationHistory: List<AgentMessageItem> = emptyList(),
        classAssignments: List<ClassAssignmentItem> = emptyList(),
        sleepSchedule: SleepScheduleConfig? = null,
        timezone: String = "WIB",
        dailyMood: String = "Stabil",
        prayerTimesContext: String = "",
        language: String = "id",
        attachedImageBytes: ByteArray? = null,
        attachedImageMimeType: String = "image/jpeg"
    ): AgentAgendaResult {
        val now = Date()
        val todayStr = CMRDefaults.toDateKey(now)
        val todayReadable = CMRDefaults.formatIndonesianDate(todayStr, "EEEE, d MMMM yyyy")
        val existingSummary = buildContextSummary(
            todayStr = todayStr,
            now = now,
            currentEvents = currentEvents,
            currentTasks = currentTasks,
            classAssignments = classAssignments,
            sleepSchedule = sleepSchedule,
            timezone = timezone,
            dailyMood = dailyMood,
            prayerTimesContext = prayerTimesContext
        )

        val langInstruction = if (language.equals("en", ignoreCase = true)) {
            "IMPORTANT: Reply naturally, warmly, and concisely in ENGLISH as Capi."
        } else {
            "PENTING: Jawab ramah, ringkas, dan jelas dalam Bahasa Indonesia sebagai Capi."
        }

        val currentTurnText = """
            $langInstruction
            Konteks saat ini ($todayReadable · Zona Waktu $timezone):
            $existingSummary

            Permintaan Pengguna:
            "$userPrompt"
        """.trimIndent()

        // 0. Ultra-Fast Context-Aware Path (<30ms) for pure short greetings / thanks (no image)
        if (attachedImageBytes == null) {
            tryFastSmalltalkReply(
                userPrompt = userPrompt,
                todayStr = todayStr,
                currentEvents = currentEvents,
                currentTasks = currentTasks,
                language = language
            )?.let { return it }
        }

        val trimmedHistory = conversationHistory.takeLast(6)
        var lastErrorReason: String? = null
        val modelsToTry = modelChain.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { DEFAULT_MODEL_CHAIN }

        // 1. Dual-Mode Priority 1: Direct Gemini Developer API using user's own GEMINI_API_KEY (if configured)
        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotBlank() }
        if (apiKey != null) {
            val baseRestModels = resolveRestModelChain(modelsToTry)
            val restModelsToTry = preferredRestModel?.let { pref ->
                (listOf(pref) + baseRestModels).distinct()
            } ?: baseRestModels
            for (modelName in restModelsToTry) {
                try {
                    val jsonText = withTimeout(if (attachedImageBytes != null) 15_000L else 10_000L) {
                        callGeminiRestApi(
                            apiKey = apiKey,
                            modelName = modelName,
                            history = trimmedHistory,
                            currentTurnText = currentTurnText,
                            attachedImageBytes = attachedImageBytes,
                            attachedImageMimeType = attachedImageMimeType
                        )
                    }
                    if (!jsonText.isNullOrBlank()) {
                        val parsed = parseAgendaResponse(
                            rawJson = jsonText,
                            todayStr = todayStr,
                            modelDisplayName = "${formatModelDisplayName(modelName)} · API Key"
                        )
                        if (parsed.replyMessage.isNotBlank()) {
                            preferredRestModel = modelName
                            return parsed
                        }
                    }
                    lastErrorReason = "Respon Gemini API kosong"
                } catch (e: TimeoutCancellationException) {
                    Log.w(TAG, "Direct API $modelName timeout, mencoba cadangan...", e)
                    lastErrorReason = "Server AI timeout"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val reason = classifyAiError(e)
                    Log.w(TAG, "Direct API $modelName gagal ($reason: ${e.message}), mencoba cadangan...", e)
                    lastErrorReason = reason
                }
            }
        }

        // 2. Dual-Mode Priority 2: Firebase AI Logic cloud model chain
        val contents = buildMultiTurnContents(trimmedHistory, currentTurnText, attachedImageBytes)
        val fbModelsToTry = preferredFirebaseModel?.let { pref ->
            (listOf(pref) + modelsToTry).distinct()
        } ?: modelsToTry
        for (modelName in fbModelsToTry) {
            try {
                val generativeModel = getOrCreateModel(modelName)
                val response = withTimeout(if (attachedImageBytes != null) 15_500L else 10_500L) {
                    generativeModel.generateContent(contents)
                }
                val jsonText = response.text
                if (!jsonText.isNullOrBlank()) {
                    val parsed = parseAgendaResponse(
                        rawJson = jsonText,
                        todayStr = todayStr,
                        modelDisplayName = formatModelDisplayName(modelName)
                    )
                    if (parsed.replyMessage.isNotBlank()) {
                        preferredFirebaseModel = modelName
                        return parsed
                    }
                }
                lastErrorReason = "Respon model kosong"
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Firebase AI $modelName timeout, mencoba cadangan...", e)
                lastErrorReason = "Server AI timeout"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = classifyAiError(e)
                Log.w(TAG, "Firebase AI $modelName gagal ($reason: ${e.message}), mencoba cadangan...", e)
                lastErrorReason = reason
            }
        }

        // 3. Intelligent Resilient Offline Fallback Engine
        return generateLocalAgenda(
            userPrompt = userPrompt,
            todayStr = todayStr,
            currentEvents = currentEvents,
            currentTasks = currentTasks,
            fallbackReason = lastErrorReason ?: if (language == "en") "Unable to reach AI server" else "Tidak terhubung ke server AI",
            language = language
        )
    }

    private fun tryFastSmalltalkReply(
        userPrompt: String,
        todayStr: String,
        currentEvents: List<CalendarEventItem>,
        currentTasks: List<TaskItem>,
        language: String
    ): AgentAgendaResult? {
        val norm = userPrompt.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\s]"), "").trim()
        if (norm.isBlank() || norm.length > 26) return null
        val isGreeting = norm in setOf(
            "halo", "hai", "hi", "hello", "hey", "helo", "hallo", "p", "tes", "test",
            "selamat pagi", "selamat siang", "selamat sore", "selamat malam",
            "pagi", "siang", "sore", "malam", "halo capi", "hai capi", "hi capi"
        )
        val isThanks = norm in setOf(
            "makasih", "terima kasih", "terimakasih", "thanks", "thank you", "thx", "oke", "ok", "siap", "mantap"
        )
        if (!isGreeting && !isThanks) return null

        val todayEventsCount = currentEvents.count { it.date == todayStr }
        val activeTasksCount = currentTasks.count { !it.done }
        val isEn = language.equals("en", ignoreCase = true)

        val msg = when {
            isThanks -> if (isEn) {
                "You're welcome! Whenever you want to organize schedules, tasks, or scan a timetable photo, Capi is right here."
            } else {
                "Sama-sama! Kapan pun kamu butuh merapikan jadwal, menyusun tugas, atau membaca foto jadwal kuliah, Capi siap bantu."
            }
            else -> if (isEn) {
                "Hi! I'm Capi. Today you have $todayEventsCount scheduled event(s) and $activeTasksCount active task(s). Want me to plan your study blocks or scan a schedule image?"
            } else {
                "Halo! Aku Capi. Hari ini kamu punya $todayEventsCount agenda dan $activeTasksCount tugas aktif. Mau Capi bantu susun jadwal belajar atau baca foto jadwalmu?"
            }
        }
        return AgentAgendaResult(replyMessage = msg, modelUsed = "Capi Fast")
    }

    private suspend fun callGeminiRestApi(
        apiKey: String,
        modelName: String,
        history: List<AgentMessageItem>,
        currentTurnText: String,
        attachedImageBytes: ByteArray? = null,
        attachedImageMimeType: String = "image/jpeg"
    ): String? = withContext(Dispatchers.IO) {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
        val bodyJson = buildRestRequestBody(
            history = history,
            currentTurnText = currentTurnText,
            attachedImageBytes = attachedImageBytes,
            attachedImageMimeType = attachedImageMimeType
        ).toString()
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(mediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${rawBody.take(300)}")
            }
            extractTextFromGeminiRestResponse(rawBody)
        }
    }

    internal fun buildRestRequestBody(
        history: List<AgentMessageItem>,
        currentTurnText: String,
        attachedImageBytes: ByteArray? = null,
        attachedImageMimeType: String = "image/jpeg"
    ): JSONObject {
        val contentsArray = JSONArray()
        val recentHistory = history
            .filter { it.text.isNotBlank() && (it.role == "user" || it.role == "model") }
            .takeLast(4)

        recentHistory.forEach { msg ->
            val role = if (msg.role == "model") "model" else "user"
            val summaryText = formatHistorySummary(msg)
            contentsArray.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", summaryText)))
                }
            )
        }
        val currentParts = JSONArray()
        if (attachedImageBytes != null && attachedImageBytes.isNotEmpty()) {
            val base64 = Base64.encodeToString(attachedImageBytes, Base64.NO_WRAP)
            currentParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", attachedImageMimeType)
                        put("data", base64)
                    }
                )
            )
        }
        currentParts.put(JSONObject().put("text", currentTurnText))
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            }
        )

        val responseSchemaJson = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "message",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Pesan penjelasan atau saran ramah dalam bahasa Indonesia dari Capi AI")
                        }
                    )
                    put(
                        "events",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put(
                                "items",
                                JSONObject().apply {
                                    put("type", "OBJECT")
                                    put(
                                        "properties",
                                        JSONObject().apply {
                                            put("title", JSONObject().put("type", "STRING"))
                                            put("date", JSONObject().put("type", "STRING"))
                                            put("time", JSONObject().put("type", "STRING"))
                                            put("endTime", JSONObject().put("type", "STRING"))
                                            put("location", JSONObject().put("type", "STRING"))
                                            put("type", JSONObject().put("type", "STRING"))
                                            put("replacesEventId", JSONObject().put("type", "STRING"))
                                        }
                                    )
                                    put("required", JSONArray(listOf("title", "date", "time", "endTime")))
                                }
                            )
                        }
                    )
                    put(
                        "tasks",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put(
                                "items",
                                JSONObject().apply {
                                    put("type", "OBJECT")
                                    put(
                                        "properties",
                                        JSONObject().apply {
                                            put("title", JSONObject().put("type", "STRING"))
                                            put("description", JSONObject().put("type", "STRING"))
                                            put("priority", JSONObject().put("type", "STRING"))
                                            put("time", JSONObject().put("type", "STRING"))
                                            put("date", JSONObject().put("type", "STRING"))
                                        }
                                    )
                                    put("required", JSONArray(listOf("title", "date")))
                                }
                            )
                        }
                    )
                }
            )
            put("required", JSONArray(listOf("message")))
        }

        return JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", capiSystemInstructionText)))
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.5)
                    put("maxOutputTokens", 1024)
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchemaJson)
                }
            )
        }
    }

    internal fun extractTextFromGeminiRestResponse(rawResponse: String): String? {
        if (rawResponse.isBlank()) return null
        val root = JSONObject(rawResponse)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val txt = parts.optJSONObject(i)?.optString("text")
            if (!txt.isNullOrBlank()) return txt
        }
        return null
    }

    internal fun buildContextSummary(
        todayStr: String,
        now: Date = Date(),
        currentEvents: List<CalendarEventItem>,
        currentTasks: List<TaskItem>,
        classAssignments: List<ClassAssignmentItem> = emptyList(),
        sleepSchedule: SleepScheduleConfig? = null,
        timezone: String = "WIB",
        dailyMood: String = "Stabil",
        prayerTimesContext: String = ""
    ): String = buildString {
        val nextWeekStr = CMRDefaults.toDateKey(CMRDefaults.addDays(now, 7))
        val upcomingEvents = currentEvents
            .filter { it.date in todayStr..nextWeekStr }
            .sortedWith(compareBy<CalendarEventItem> { it.date }.thenBy { it.time })
            .take(10)

        append("Jadwal 7 hari ke depan ($todayStr s.d. $nextWeekStr, $timezone): ")
        if (upcomingEvents.isEmpty()) {
            append("Belum ada jadwal.")
        } else {
            append(upcomingEvents.joinToString("; ") { "${it.date} ${it.time}-${it.end} ${it.title} [${it.type}, id=${it.id}]" })
        }

        val todayConflicts = RhythmEngine.findConflicts(currentEvents, todayStr)
        if (todayConflicts.isNotEmpty()) {
            append("\nBentrok jadwal hari ini: ")
            append(todayConflicts.joinToString("; ") { "${it.first.title} [id=${it.first.id}] (${it.first.time}-${it.first.end}) vs ${it.second.title} [id=${it.second.id}] (${it.second.time}-${it.second.end})" })
        }

        val activeTasks = currentTasks.filter { !it.done }.sortedBy { it.date }.take(8)
        append("\nTugas pribadi aktif: ")
        if (activeTasks.isEmpty()) {
            append("Tidak ada tugas menumpuk.")
        } else {
            append(activeTasks.joinToString("; ") { "${it.title} (${it.date} ${it.time}, ${it.priority})" })
        }

        val pendingClassTasks = classAssignments.filter { !it.completed }.sortedBy { it.dueDate }.take(5)
        if (pendingClassTasks.isNotEmpty()) {
            append("\nTugas kelas aktif: ")
            append(pendingClassTasks.joinToString("; ") { "${it.title} (tenggat ${it.dueDate} ${it.dueTime}, ${it.priority})" })
        }

        if (sleepSchedule != null) {
            append("\nJadwal tidur pengguna: ${sleepSchedule.bedtime}–${sleepSchedule.wakeTime} (${sleepSchedule.days.joinToString(", ")})")
        }
        if (prayerTimesContext.isNotBlank()) {
            append("\n$prayerTimesContext (sisakan jeda 15-20 menit agar tidak bentrok waktu sholat)")
        }
        append("\nKondisi energi pengguna hari ini: $dailyMood")
    }

    private fun formatHistorySummary(msg: AgentMessageItem): String = buildString {
        append(msg.text.take(360))
        if (msg.role == "model" && (msg.suggestedEvents.isNotEmpty() || msg.suggestedTasks.isNotEmpty())) {
            append("\n[Rencana sebelumnya: ")
            if (msg.suggestedEvents.isNotEmpty()) {
                append("Events=")
                append(msg.suggestedEvents.joinToString(", ") { "${it.title} (${it.date} ${it.time}-${it.end})" })
            }
            if (msg.suggestedTasks.isNotEmpty()) {
                if (msg.suggestedEvents.isNotEmpty()) append("; ")
                append("Tasks=")
                append(msg.suggestedTasks.joinToString(", ") { "${it.title} (${it.date} ${it.time})" })
            }
            append("]")
        }
    }

    private fun buildMultiTurnContents(
        history: List<AgentMessageItem>,
        currentTurnText: String,
        attachedImageBytes: ByteArray? = null
    ): List<Content> {
        val recentHistory = history
            .filter { it.text.isNotBlank() && (it.role == "user" || it.role == "model") }
            .takeLast(4)

        val result = mutableListOf<Content>()
        recentHistory.forEach { msg ->
            val role = if (msg.role == "model") "model" else "user"
            val summaryText = formatHistorySummary(msg)
            result.add(content(role = role) { text(summaryText) })
        }
        val decodedBitmap = if (attachedImageBytes != null && attachedImageBytes.isNotEmpty()) {
            runCatching { BitmapFactory.decodeByteArray(attachedImageBytes, 0, attachedImageBytes.size) }.getOrNull()
        } else null
        result.add(
            content(role = "user") {
                if (decodedBitmap != null) {
                    image(decodedBitmap)
                }
                text(currentTurnText)
            }
        )
        return result
    }

    private fun classifyAiError(error: Throwable): String {
        val msg = (error.message ?: error.toString()).lowercase(Locale.US)
        return when {
            msg.contains("api_key_invalid") || msg.contains("api key not valid") || msg.contains("http 401") ->
                "API Key Gemini tidak valid"
            msg.contains("app check") || msg.contains("appcheck") || msg.contains("attestation") || msg.contains("403") ->
                "Akses API / App Check belum terverifikasi"
            msg.contains("not found") || msg.contains("404") || msg.contains("unsupported model") ->
                "Model AI belum aktif di proyek"
            msg.contains("quota") || msg.contains("429") || msg.contains("resource_exhausted") ->
                "Kuota AI sementara penuh"
            msg.contains("unable to resolve host") || msg.contains("network") || msg.contains("failed to connect") || msg.contains("offline") ->
                "Koneksi internet bermasalah"
            msg.contains("firebaseapp") || msg.contains("not initialized") ->
                "Firebase belum terinisialisasi"
            AppCheckDiagnostics.lastStatus == AppCheckStatus.FAILED ->
                "Konfigurasi App Check gagal"
            else -> "Koneksi server AI terkendala"
        }
    }

    internal fun parseAgendaResponse(
        rawJson: String,
        todayStr: String,
        modelDisplayName: String
    ): AgentAgendaResult {
        return try {
            var cleaned = rawJson.trim()
            if (cleaned.startsWith("```json")) {
                cleaned = cleaned.removePrefix("```json")
            } else if (cleaned.startsWith("```")) {
                cleaned = cleaned.removePrefix("```")
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.removeSuffix("```")
            }
            cleaned = cleaned.trim()

            val startIdx = cleaned.indexOf('{')
            val endIdx = cleaned.lastIndexOf('}')
            if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
                cleaned = cleaned.substring(startIdx, endIdx + 1)
            }

            val root = JSONObject(cleaned)
            val message = root.optString("message", "Capi telah merancang agenda untuk Anda.")

            val eventsList = mutableListOf<CalendarEventItem>()
            val eventsArray = root.optJSONArray("events")
            if (eventsArray != null) {
                for (i in 0 until eventsArray.length()) {
                    val item = eventsArray.getJSONObject(i)
                    val title = item.optString("title", "Agenda Baru")
                    val date = item.optString("date", todayStr).ifBlank { todayStr }
                    val time = CMRDefaults.normalizeHHmm(item.optString("time", "09:00"), "09:00")
                    val endTime = CMRDefaults.normalizeHHmm(item.optString("endTime", "10:00"), addHour(time, 1))
                    val location = item.optString("location", "")
                    val type = item.optString("type", "Pribadi").ifBlank { "Pribadi" }
                    val replacesEventId = item.optString("replacesEventId", "")
                        .trim()
                        .replace(Regex("[^0-9]"), "")
                        .toLongOrNull()
                        ?.takeIf { it > 0L }
                    eventsList.add(
                        CalendarEventItem(
                            id = System.currentTimeMillis() + i * 17L,
                            title = title,
                            date = date,
                            time = time,
                            end = endTime,
                            location = location,
                            type = type,
                            source = "ai-agent",
                            replacesEventId = replacesEventId
                        )
                    )
                }
            }

            val tasksList = mutableListOf<TaskItem>()
            val tasksArray = root.optJSONArray("tasks")
            if (tasksArray != null) {
                for (i in 0 until tasksArray.length()) {
                    val item = tasksArray.getJSONObject(i)
                    val title = item.optString("title", "Tugas Baru")
                    val description = item.optString("description", "")
                    val priority = item.optString("priority", "Sedang")
                        .takeIf { it in listOf("Tinggi", "Sedang", "Rendah") } ?: "Sedang"
                    val time = CMRDefaults.normalizeHHmm(item.optString("time", "17:00"), "17:00")
                    val date = item.optString("date", todayStr).ifBlank { todayStr }
                    tasksList.add(
                        TaskItem(
                            id = System.currentTimeMillis() + 1000L + i * 13L,
                            title = title,
                            description = description,
                            priority = priority,
                            time = time,
                            date = date,
                            label = "Belajar",
                            done = false
                        )
                    )
                }
            }

            AgentAgendaResult(
                replyMessage = message,
                suggestedEvents = eventsList,
                suggestedTasks = tasksList,
                isOfflineFallback = false,
                modelUsed = modelDisplayName,
                fallbackReason = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Gagal mem-parsing JSON respon AI", e)
            AgentAgendaResult(
                replyMessage = "Capi membalas namun formatnya belum dapat diterjemahkan secara otomatis.",
                isOfflineFallback = false,
                modelUsed = modelDisplayName
            )
        }
    }

    /**
     * Intelligent Natural Language Fallback Engine.
     * Parses times, activities, subjects, dates, and priorities from Indonesian prompts.
     */
    private fun generateLocalAgenda(
        userPrompt: String,
        todayStr: String,
        currentEvents: List<CalendarEventItem>,
        currentTasks: List<TaskItem>,
        fallbackReason: String,
        language: String = "id"
    ): AgentAgendaResult {
        val lower = userPrompt.trim().lowercase()
        val isEn = language.equals("en", ignoreCase = true)

        // 1. General greetings / queries
        if (lower in listOf("halo", "hai", "hello", "hi", "halo capi", "hai capi", "capi", "hi capi", "hello capi", "halo taurus", "hai taurus", "siapa kamu", "kamu siapa", "bisa apa", "who are you")) {
            return AgentAgendaResult(
                replyMessage = if (isEn) {
                    "Hi! I'm Capi, your AI Agenda & Student Rhythm Assistant in Capydence. " +
                        "I can help you plan study blocks, avoid sleep & prayer conflicts, and organize your tasks cleanly. " +
                        "Try typing: 'Schedule class tomorrow 08:00-11:00 and meeting at 14:00' or tap a quick suggestion below!"
                } else {
                    "Halo! Saya Capi, Asisten AI Agenda & Ritme Mahasiswa di Capydence. " +
                        "Saya bisa membantu Anda merancang jadwal belajar, menghindari bentrok waktu sholat & tidur, " +
                        "dan menyiapkan to-do list agar ritme harimu seimbang. " +
                        "Coba ketik: 'Atur jadwal padat besok: kuliah jam 08:00-11:00 dan rapat jam 14:00' atau pilih saran di bawah!"
                },
                suggestedEvents = emptyList(),
                suggestedTasks = emptyList(),
                isOfflineFallback = true,
                modelUsed = if (isEn) "Offline Mode" else "Mode Offline",
                fallbackReason = fallbackReason
            )
        }

        // 2. Resolve target date
        val targetDate = resolveTargetDate(lower, todayStr)

        val generatedEvents = mutableListOf<CalendarEventItem>()
        val generatedTasks = mutableListOf<TaskItem>()
        val baseId = System.currentTimeMillis()

        // 3. Extract time patterns like "08:00-11:00", "08.00 sampai 11.00", "08:00 s.d. 11:00"
        val timeRangePattern = Pattern.compile("(\\d{1,2}[:.]\\d{2})\\s*(?:[-–]|sampai|hingga|s\\.d\\.?)\\s*(\\d{1,2}[:.]\\d{2})")
        val rangeMatcher = timeRangePattern.matcher(lower)

        if (rangeMatcher.find()) {
            val startTime = CMRDefaults.normalizeHHmm(rangeMatcher.group(1) ?: "08:00", "08:00")
            val endTime = CMRDefaults.normalizeHHmm(rangeMatcher.group(2) ?: "09:00", "09:00")

            var title = "Kegiatan Utama"
            var type = "Pribadi"
            if (lower.contains("kuliah") || lower.contains("kelas") || lower.contains("sekolah")) {
                title = "Jadwal Kuliah / Kelas"
                type = "Kelas"
            } else if (lower.contains("rapat") || lower.contains("meeting")) {
                title = "Rapat / Pertemuan"
                type = "Pribadi"
            } else if (lower.contains("ujian") || lower.contains("uts") || lower.contains("uas")) {
                title = "Ujian & Evaluasi"
                type = "Belajar"
            } else if (lower.contains("belajar")) {
                title = "Sesi Belajar Fokus"
                type = "Belajar"
            }

            generatedEvents.add(
                CalendarEventItem(
                    id = baseId + 1,
                    title = title,
                    date = targetDate,
                    time = startTime,
                    end = endTime,
                    location = if (type == "Kelas") "Ruang Kelas / Kampus" else "Lokasi Acara",
                    type = type,
                    source = "ai-agent"
                )
            )

            // Look for secondary time if present
            if (rangeMatcher.find()) {
                val secStart = CMRDefaults.normalizeHHmm(rangeMatcher.group(1) ?: "13:00", "13:00")
                val secEnd = CMRDefaults.normalizeHHmm(rangeMatcher.group(2) ?: "14:00", "14:00")
                generatedEvents.add(
                    CalendarEventItem(
                        id = baseId + 2,
                        title = "Sesi Lanjutan / Rapat",
                        date = targetDate,
                        time = secStart,
                        end = secEnd,
                        location = "Ruang Rapat",
                        type = "Pribadi",
                        source = "ai-agent"
                    )
                )
            } else if (lower.contains("rapat") && !title.contains("Rapat")) {
                val singleTime = extractSingleTime(lower, "rapat") ?: "14:00"
                generatedEvents.add(
                    CalendarEventItem(
                        id = baseId + 3,
                        title = "Rapat / Diskusi Tim",
                        date = targetDate,
                        time = singleTime,
                        end = addHour(singleTime, 1),
                        location = "Ruang Rapat",
                        type = "Pribadi",
                        source = "ai-agent"
                    )
                )
            }
        }

        // 4. Intent: Study & Exam Preparation
        if (lower.contains("belajar") || lower.contains("ujian") || lower.contains("matematika") || lower.contains("fisika")) {
            val subject = when {
                lower.contains("matematika") -> "Matematika"
                lower.contains("fisika") -> "Fisika"
                lower.contains("kimia") -> "Kimia"
                lower.contains("biologi") -> "Biologi"
                lower.contains("bahasa") -> "Bahasa"
                lower.contains("coding") || lower.contains("pemrograman") -> "Pemrograman"
                else -> "Materi Pelajaran"
            }

            if (generatedEvents.none { it.type == "Belajar" }) {
                generatedEvents.add(
                    CalendarEventItem(
                        id = baseId + 4,
                        title = "Belajar Intensif $subject",
                        date = targetDate,
                        time = "19:00",
                        end = "20:30",
                        location = "Meja Belajar",
                        type = "Belajar",
                        source = "ai-agent"
                    )
                )
            }

            generatedTasks.add(
                TaskItem(
                    id = baseId + 10,
                    title = "Review Ringkasan & Latihan Soal $subject",
                    description = "Fokus pada bab yang belum dikuasai dan kerjakan 10 latihan soal",
                    priority = "Tinggi",
                    time = "19:00",
                    date = targetDate,
                    label = "Belajar",
                    done = false
                )
            )
            generatedTasks.add(
                TaskItem(
                    id = baseId + 11,
                    title = "Siapkan Catatan & Alat Tulis $subject",
                    description = "Pastikan semua materi sudah tersusun rapi",
                    priority = "Sedang",
                    time = "21:00",
                    date = targetDate,
                    label = "Tugas",
                    done = false
                )
            )
        }

        // 5. Intent: Exercise / Health
        if (lower.contains("olahraga") || lower.contains("jogging") || lower.contains("gym") || lower.contains("lari")) {
            generatedEvents.add(
                CalendarEventItem(
                    id = baseId + 5,
                    title = "Olahraga & Peregangan Sore",
                    date = targetDate,
                    time = "16:30",
                    end = "17:15",
                    location = "Luar Ruangan / Gym",
                    type = "Pribadi",
                    source = "ai-agent"
                )
            )
            generatedTasks.add(
                TaskItem(
                    id = baseId + 12,
                    title = "Minum Air Putih 1 Liter & Cooling Down",
                    description = "Hidrasi tubuh setelah olahraga",
                    priority = "Sedang",
                    time = "17:30",
                    date = targetDate,
                    label = "Kesehatan",
                    done = false
                )
            )
        }

        // 6. Intent: Weekend or General Productive Schedule
        if (generatedEvents.isEmpty() && generatedTasks.isEmpty()) {
            generatedEvents.add(
                CalendarEventItem(
                    id = baseId + 6,
                    title = "Sesi Produktif & Review Target",
                    date = targetDate,
                    time = "09:00",
                    end = "11:00",
                    location = "Ruang Kerja",
                    type = "Belajar",
                    source = "ai-agent"
                )
            )
            generatedEvents.add(
                CalendarEventItem(
                    id = baseId + 7,
                    title = "Istirahat Siang & Relaksasi Musik",
                    date = targetDate,
                    time = "12:00",
                    end = "13:00",
                    location = "Rumah",
                    type = "Pribadi",
                    source = "ai-agent"
                )
            )
            generatedTasks.add(
                TaskItem(
                    id = baseId + 13,
                    title = "Selesaikan Tugas Prioritas Hari Ini",
                    description = "Cicil pekerjaan sebelum sore hari",
                    priority = "Tinggi",
                    time = "10:30",
                    date = targetDate,
                    label = "Tugas",
                    done = false
                )
            )
        }

        // Always add a reminder task for sleep / wind-down
        if (generatedEvents.any { it.time > "20:00" } || lower.contains("tidur") || lower.contains("malam")) {
            generatedTasks.add(
                TaskItem(
                    id = baseId + 14,
                    title = "Persiapan Istirahat & Matikan Gadget",
                    description = "Tidur cukup 7-8 jam untuk menjaga fokus besok",
                    priority = "Rendah",
                    time = "22:00",
                    date = targetDate,
                    label = "Kesehatan",
                    done = false
                )
            )
        }

        val dateLabel = if (targetDate == todayStr) (if (isEn) "today" else "hari ini") else targetDate
        val message = if (isEn) {
            "Capi designed a structured agenda for $dateLabel with ${generatedEvents.size} events and ${generatedTasks.size} tasks. " +
                "Check the items you want below and tap 'Apply' to save them!"
        } else {
            "Capi telah merancang agenda terstruktur untuk $dateLabel. " +
                "Terdapat ${generatedEvents.size} jadwal acara dan ${generatedTasks.size} daftar tugas. " +
                "Centang item yang diinginkan di bawah lalu klik 'Terapkan' untuk menyimpannya!"
        }

        return AgentAgendaResult(
            replyMessage = message,
            suggestedEvents = generatedEvents,
            suggestedTasks = generatedTasks,
            isOfflineFallback = true,
            modelUsed = if (isEn) "Offline Mode" else "Mode Offline",
            fallbackReason = fallbackReason
        )
    }

    private fun resolveTargetDate(lowerPrompt: String, todayStr: String): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()

        if (lowerPrompt.contains("besok")) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            return sdf.format(cal.time)
        }
        if (lowerPrompt.contains("lusa")) {
            cal.add(Calendar.DAY_OF_YEAR, 2)
            return sdf.format(cal.time)
        }
        if (lowerPrompt.contains("minggu depan")) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
            return sdf.format(cal.time)
        }

        return todayStr
    }

    private fun extractSingleTime(text: String, keyword: String): String? {
        val p = Pattern.compile("$keyword.*?(\\d{1,2}[:.]\\d{2}|jam\\s*\\d{1,2})")
        val m = p.matcher(text)
        if (m.find()) {
            val raw = (m.group(1) ?: "").replace("jam", "").trim()
            if (raw.contains(":") || raw.contains(".")) {
                return CMRDefaults.normalizeHHmm(raw, "14:00")
            }
            val hour = raw.toIntOrNull()
            if (hour != null && hour in 0..23) {
                return String.format(Locale.US, "%02d:00", hour)
            }
        }
        return null
    }

    private fun addHour(timeStr: String, hoursToAdd: Int): String {
        return try {
            val parts = timeStr.split(":")
            val h = (parts[0].toInt() + hoursToAdd) % 24
            String.format(Locale.US, "%02d:%s", h, parts[1])
        } catch (_: Exception) {
            "12:00"
        }
    }

    companion object {
        private const val AI_PREFS_NAME = "taurus_ai_prefs"
        private const val KEY_RUNTIME_GEMINI_API_KEY = "runtime_gemini_api_key"

        val DEFAULT_MODEL_CHAIN = listOf(
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite"
        )

        val PUBLIC_REST_FALLBACK_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite"
        )

        fun resolveRestModelChain(configuredChain: List<String>): List<String> {
            return (configuredChain.map { it.trim() }.filter { it.isNotBlank() } + PUBLIC_REST_FALLBACK_MODELS)
                .distinct()
        }

        fun resolveBuildConfigGeminiApiKey(): String? {
            return runCatching {
                val field = BuildConfig::class.java.getDeclaredField("GEMINI_API_KEY")
                (field.get(null) as? String)?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("YOUR_") }
            }.getOrNull()
        }

        fun getRuntimeApiKey(context: Context): String? {
            return runCatching {
                context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_RUNTIME_GEMINI_API_KEY, null)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        fun saveRuntimeApiKey(context: Context, apiKey: String?) {
            val prefs = context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            val cleaned = apiKey?.trim().orEmpty()
            if (cleaned.isBlank()) {
                prefs.edit().remove(KEY_RUNTIME_GEMINI_API_KEY).apply()
            } else {
                prefs.edit().putString(KEY_RUNTIME_GEMINI_API_KEY, cleaned).apply()
            }
        }

        fun resolveEffectiveApiKey(context: Context): String? {
            return getRuntimeApiKey(context) ?: resolveBuildConfigGeminiApiKey()
        }

        fun fromContext(context: Context): AgendaAgentService {
            val appContext = context.applicationContext ?: context
            val primary = runCatching { appContext.getString(R.string.taurus_primary_model).trim() }
                .getOrDefault("gemini-3.8-flash")
                .ifBlank { "gemini-3.8-flash" }
            val secondary = runCatching { appContext.getString(R.string.taurus_fallback_model).trim() }
                .getOrDefault("gemini-3.5-flash-lite")
                .ifBlank { "gemini-3.5-flash-lite" }
            val chain = listOf(primary, secondary, "gemini-3.8-flash", "gemini-3.5-flash-lite").distinct()
            return AgendaAgentService(
                modelChain = chain,
                apiKeyProvider = { resolveEffectiveApiKey(appContext) }
            )
        }

        fun formatModelDisplayName(modelName: String): String {
            return when (modelName.lowercase(Locale.US)) {
                "gemini-3.8-flash" -> "Gemini 3.8 Flash"
                "gemini-3.5-flash-lite" -> "Gemini 3.5 Flash-Lite"
                "gemini-3.6-flash" -> "Gemini 3.6 Flash"
                "gemini-2.5-flash" -> "Gemini 2.5 Flash"
                "gemini-2.5-flash-lite" -> "Gemini 2.5 Flash-Lite"
                "gemini-4-argon" -> "Gemini 4 Argon"
                else -> modelName.split("-").joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
                }
            }
        }
    }
}
