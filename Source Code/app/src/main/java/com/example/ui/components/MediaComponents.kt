package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.MimeTypeMap
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import coil.compose.AsyncImage
import com.example.ui.theme.CMRPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Persists a user-picked media URI into internal app storage so thumbnails and full-screen previews
 * always remain readable across screens and app restarts without permission failures.
 */
suspend fun persistPickedMedia(
    context: Context,
    uri: Uri,
    prefix: String = "media"
): String = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    } catch (_: Exception) {
    }

    try {
        val mimeType = context.contentResolver.getType(uri)
        val ext = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType)
            ?.takeIf { it.isNotBlank() }
            ?: when {
                mimeType?.startsWith("image/") == true -> "jpg"
                mimeType?.startsWith("video/") == true -> "mp4"
                mimeType?.startsWith("audio/") == true -> "mp3"
                else -> "dat"
            }

        val mediaDir = File(context.filesDir, "cmr_media").apply {
            if (!exists()) mkdirs()
        }
        val destFile = File(mediaDir, "${prefix}_${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (destFile.exists() && destFile.length() > 0L) {
            return@withContext Uri.fromFile(destFile).toString()
        }
    } catch (_: Exception) {
    }
    uri.toString()
}

/**
 * Safely opens an external web URL, ensuring https:// prefix if missing.
 */
fun openExternalUrl(
    context: Context,
    rawUrl: String,
    onError: (String) -> Unit = {}
) {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) {
        onError("Tautan kosong")
        return
    }
    val formatted = if (!trimmed.startsWith("http://", ignoreCase = true) &&
        !trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.contains("://")
    ) {
        "https://$trimmed"
    } else {
        trimmed
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, formatted.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        onError("Gagal membuka tautan: ${e.localizedMessage ?: "Tidak ada aplikasi pendukung"}")
    }
}

/**
 * Opens an image, video, or audio URI in an external Android app using FileProvider for local files.
 */
fun openMediaExternally(
    context: Context,
    uriString: String,
    mimeType: String,
    onError: (String) -> Unit
) {
    try {
        val parsed = uriString.toUri()
        val filePath = parsed.path
        val shareableUri = if (parsed.scheme == "file" && !filePath.isNullOrBlank()) {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(filePath)
            )
        } else {
            parsed
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareableUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Buka media dengan").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (e: Exception) {
        onError("Tidak ada aplikasi untuk membuka media ini: ${e.message}")
    }
}

/**
 * Full-screen interactive photo preview dialog with pinch-to-zoom, pan, double-tap zoom, and external gallery opener.
 */
@Composable
fun FullScreenPhotoPreviewDialog(
    imageUri: String,
    title: String = "Pratinjau Foto",
    onDismiss: () -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Zoomable full-screen image with clamped panning
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            if (newScale > 1f) {
                                val maxOffsetX = (containerSize.width * (newScale - 1f) / 2f).coerceAtLeast(0f)
                                val maxOffsetY = (containerSize.height * (newScale - 1f) / 2f).coerceAtLeast(0f)
                                offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.2f
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        ),
                    contentScale = ContentScale.Fit
                )
            }

            // Top overlay controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = { openMediaExternally(context, imageUri, "image/*", onError) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka di Galeri", fontSize = 12.sp)
                }
            }

            // Bottom zoom hint
            Text(
                text = if (scale > 1.05f) "Ketuk 2x untuk reset ukuran" else "Cubit untuk memperbesar · Ketuk 2x untuk zoom",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Full-screen in-app video preview dialog using VideoView with MediaController and external player fallback.
 */
@Composable
fun FullScreenVideoPreviewDialog(
    videoUri: String,
    onDismiss: () -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {}
            videoViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        videoViewRef = this
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(videoUri.toUri())
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            onError("Video tidak dapat diputar di pemutar internal. Coba buka di pemutar lain.")
                            true
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                    Text("Putar Video", color = Color.White, fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = { openMediaExternally(context, videoUri, "video/*", onError) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pemutar Lain", fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Extracts a clean place name and shareable Google Maps URL from a Google Maps WebView URL,
 * page title, DOM heading, or fallback search query.
 */
fun parseGoogleMapsSelection(
    url: String?,
    pageTitle: String?,
    fallbackQuery: String = "",
    domPlaceName: String = ""
): Pair<String, String> {
    val cleanTitle = pageTitle
        ?.replace(" - Google Maps", "", ignoreCase = true)
        ?.replace(" - Google Search", "", ignoreCase = true)
        ?.replace("Google Maps", "", ignoreCase = true)
        ?.trim()
        ?.takeIf {
            it.isNotBlank() &&
                !it.startsWith("http") &&
                !it.equals("about:blank", ignoreCase = true) &&
                !it.equals("Consent", ignoreCase = true) &&
                !it.equals("Sebelum Anda melanjutkan ke Google Maps", ignoreCase = true)
        }

    val cleanDom = domPlaceName
        .replace("Google Maps", "", ignoreCase = true)
        .trim()
        .takeIf { it.isNotBlank() && it.length <= 120 }

    var extractedName = ""
    var extractedCoords: String? = null
    if (!url.isNullOrBlank()) {
        // Case 1: https://www.google.com/maps/place/Nama+Tempat/@...
        val placeMatch = Regex("/maps/place/([^/@?]+)").find(url)
        if (placeMatch != null) {
            extractedName = try {
                URLDecoder.decode(placeMatch.groupValues[1], "UTF-8").replace("+", " ").trim()
            } catch (_: Exception) {
                placeMatch.groupValues[1].replace("+", " ").trim()
            }
        }
        // Case 2: query= or q= parameter
        if (extractedName.isBlank()) {
            try {
                val parsed = url.toUri()
                val q = parsed.getQueryParameter("query") ?: parsed.getQueryParameter("q")
                if (!q.isNullOrBlank()) {
                    extractedName = q.trim()
                }
            } catch (_: Exception) {}
        }
        // Case 3: @lat,lng in URL
        val coordMatch = Regex("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").find(url)
        if (coordMatch != null) {
            val lat = coordMatch.groupValues[1]
            val lng = coordMatch.groupValues[2]
            extractedCoords = "$lat,$lng"
        }
    }

    val finalName = when {
        extractedName.isNotBlank() -> extractedName
        cleanDom != null -> cleanDom
        cleanTitle != null -> cleanTitle
        fallbackQuery.isNotBlank() -> fallbackQuery.trim()
        extractedCoords != null -> {
            val parts = extractedCoords.split(",")
            val latShort = parts.getOrNull(0)?.toDoubleOrNull()?.let { String.format(Locale.US, "%.4f", it) } ?: ""
            val lngShort = parts.getOrNull(1)?.toDoubleOrNull()?.let { String.format(Locale.US, "%.4f", it) } ?: ""
            "Lokasi ($latShort, $lngShort)"
        }
        else -> "Lokasi Dipilih di Google Maps"
    }

    val finalUrl = when {
        !url.isNullOrBlank() &&
            (url.contains("google.com/maps") || url.contains("maps.google.") || url.contains("maps.app.goo.gl") || url.contains("goo.gl/maps")) &&
            !url.endsWith("/maps") && !url.endsWith("/maps/") -> url
        extractedCoords != null && finalName.startsWith("Lokasi (") ->
            "https://www.google.com/maps/search/?api=1&query=${Uri.encode(extractedCoords)}"
        fallbackQuery.isNotBlank() ->
            "https://www.google.com/maps/search/?api=1&query=${Uri.encode(fallbackQuery.trim())}"
        !finalName.equals("Lokasi Dipilih di Google Maps", ignoreCase = true) ->
            "https://www.google.com/maps/search/?api=1&query=${Uri.encode(finalName)}"
        else -> "https://www.google.com/maps"
    }

    return finalName to finalUrl
}

data class PlaceSearchResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double
)

private val mapHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

private suspend fun searchPlacesOnline(query: String): List<PlaceSearchResult> = withContext(Dispatchers.IO) {
    val encoded = Uri.encode(query.trim())
    // 1. Try OpenStreetMap Nominatim
    try {
        val req = Request.Builder()
            .url("https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&limit=6&addressdetails=1&accept-language=id")
            .header("User-Agent", "ChronoMemoAndroid/1.0")
            .build()
        mapHttpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                val out = mutableListOf<PlaceSearchResult>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val displayName = obj.optString("display_name")
                    val shortName = obj.optString("name").ifBlank {
                        displayName.substringBefore(",").trim()
                    }.ifBlank { "Lokasi" }
                    val subtitle = displayName.removePrefix(shortName).trimStart(',', ' ').ifBlank { displayName }
                    out.add(PlaceSearchResult(shortName, subtitle, lat, lon))
                }
                if (out.isNotEmpty()) return@withContext out
            }
        }
    } catch (_: Exception) {
    }

    // 2. Fallback: Photon Komoot
    try {
        val req = Request.Builder()
            .url("https://photon.komoot.io/api/?q=$encoded&limit=6")
            .header("User-Agent", "ChronoMemoAndroid/1.0")
            .build()
        mapHttpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                val features = JSONObject(body).optJSONArray("features") ?: JSONArray()
                val out = mutableListOf<PlaceSearchResult>()
                for (i in 0 until features.length()) {
                    val feat = features.optJSONObject(i) ?: continue
                    val coords = feat.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    val lon = coords.optDouble(0, Double.NaN)
                    val lat = coords.optDouble(1, Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    val props = feat.optJSONObject("properties") ?: continue
                    val name = props.optString("name").ifBlank { props.optString("street") }.ifBlank { "Lokasi" }
                    val parts = listOfNotNull(
                        props.optString("street").takeIf { it.isNotBlank() && it != name },
                        props.optString("city").takeIf { it.isNotBlank() },
                        props.optString("state").takeIf { it.isNotBlank() },
                        props.optString("country").takeIf { it.isNotBlank() }
                    )
                    out.add(PlaceSearchResult(name, parts.joinToString(", "), lat, lon))
                }
                return@withContext out
            }
        }
    } catch (_: Exception) {
    }
    emptyList()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Search-focused location picker dialog:
 * - User searches place name / address (with instant debounced lookup & explicit Search action)
 * - Displays matching list of places with full addresses from Nominatim + Photon
 * - Selecting any item returns its clean name and Google Maps URL directly
 */
@Composable
fun GoogleMapsPickerDialog(
    initialQuery: String,
    initialMapsUrl: String = "",
    onDismiss: () -> Unit,
    onLocationPicked: (locationName: String, mapsUrl: String) -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var searchNotice by remember { mutableStateOf<String?>(null) }

    fun mapsUrlFor(lat: Double, lon: Double): String =
        String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", lat, lon)

    fun triggerPlaceSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            searchNotice = "Masukkan nama tempat atau alamat terlebih dahulu."
            return
        }
        // If user pasted a Google Maps URL directly, extract and apply immediately
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            val (parsedName, parsedUrl) = parseGoogleMapsSelection(trimmed, "", trimmed)
            onLocationPicked(parsedName, parsedUrl)
            return
        }

        isSearching = true
        hasSearched = true
        searchNotice = null
        scope.launch {
            val results = searchPlacesOnline(trimmed)
            isSearching = false
            searchResults = results
            if (results.isEmpty()) {
                searchNotice = "Lokasi \"$trimmed\" tidak ditemukan. Coba kata kunci lain yang lebih lengkap."
            }
        }
    }

    // Auto-search as the user types (debounced) or if an initial query is provided
    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.length < 3 || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return@LaunchedEffect
        }
        delay(450)
        isSearching = true
        hasSearched = true
        searchNotice = null
        val results = searchPlacesOnline(trimmed)
        isSearching = false
        searchResults = results
        if (results.isEmpty()) {
            searchNotice = "Lokasi \"$trimmed\" tidak ditemukan. Coba kata kunci lain."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        val density = LocalDensity.current
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            dialogWindow?.let { win ->
                WindowCompat.setDecorFitsSystemWindows(win, false)
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                @Suppress("DEPRECATION")
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                ViewCompat.requestApplyInsets(view)
            }
        }

        val activityInsets = remember(context) {
            context.findActivity()?.window?.decorView?.let { ViewCompat.getRootWindowInsets(it) }
        }
        val actTopDp = with(density) {
            (activityInsets?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0).toDp()
        }
        val actBottomDp = with(density) {
            (activityInsets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0).toDp()
        }
        val safeTopDp = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
        val safeBottomDp = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
        val effectiveTopPadding = maxOf(safeTopDp, actTopDp)
        val effectiveBottomPadding = maxOf(safeBottomDp, actBottomDp)

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = effectiveTopPadding, bottom = effectiveBottomPadding)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                    Text(
                        text = "Cari Lokasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama tempat, gedung, atau alamat...", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    searchResults = emptyList()
                                    searchNotice = null
                                    hasSearched = false
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerPlaceSearch(searchQuery) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("maps_search_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { triggerPlaceSearch(searchQuery) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("maps_search_button")
                    ) {
                        Text("Cari", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (isSearching) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CMRPrimary
                    )
                }

                searchNotice?.let { noticeText ->
                    Text(
                        text = noticeText,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // Pure list of matching places and their addresses
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (searchResults.isNotEmpty()) {
                        items(searchResults) { place ->
                            Surface(
                                onClick = {
                                    onLocationPicked(place.name, mapsUrlFor(place.lat, place.lon))
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = CMRPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = place.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (place.subtitle.isNotBlank()) {
                                            Text(
                                                text = place.subtitle,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onLocationPicked(place.name, mapsUrlFor(place.lat, place.lon))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Pilih", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
