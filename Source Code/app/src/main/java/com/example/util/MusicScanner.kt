package com.example.util

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import com.example.model.TrackItem
import java.util.LinkedList

object MusicScanner {
    private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "aac", "flac", "ogg", "opus", "wma", "mid")
    private val COLOR_PALETTE = listOf("sage", "peach", "lilac", "blue")

    /**
     * Recursively scans a tree URI selected via ActivityResultContracts.OpenDocumentTree()
     * to discover and parse all audio files inside the folder and its subdirectories.
     */
    fun scanFolder(context: Context, treeUri: Uri): List<TrackItem> {
        val foundTracks = mutableListOf<TrackItem>()
        val contentResolver = context.contentResolver

        try {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val queue = LinkedList<String>()
            queue.add(rootDocId)

            var scannedDirsCount = 0
            val maxDirs = 40 // Safe upper bound to prevent infinite loops in cyclic links
            val maxTracks = 500 // Safe upper bound to prevent excessive scanning / OOM

            while (queue.isNotEmpty() && scannedDirsCount < maxDirs && foundTracks.size < maxTracks) {
                val currentDocId = queue.poll() ?: break
                scannedDirsCount++

                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                )

                contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    if (idCol < 0) return@use

                    while (cursor.moveToNext() && foundTracks.size < maxTracks) {
                        val docId = cursor.getString(idCol) ?: continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "Audio" else "Audio"
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (scannedDirsCount < maxDirs) {
                                queue.add(docId)
                            }
                        } else {
                            val ext = name.substringAfterLast('.', "").lowercase()
                            val isAudio = mime.startsWith("audio/") || AUDIO_EXTENSIONS.contains(ext)
                            if (isAudio) {
                                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val track = extractTrackMetadata(context, fileUri, name, foundTracks.size)
                                foundTracks.add(track)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("MusicScanner", "Error scanning folder: ${e.message}", e)
        }

        return foundTracks
    }

    /**
     * Parses multiple individual audio files chosen via ActivityResultContracts.OpenMultipleDocuments().
     */
    fun scanMultipleFiles(context: Context, uris: List<Uri>): List<TrackItem> {
        val foundTracks = mutableListOf<TrackItem>()
        uris.forEachIndexed { index, uri ->
            val displayName = getFileNameFromUri(context, uri) ?: "Lagu ${index + 1}"
            val track = extractTrackMetadata(context, uri, displayName, index)
            foundTracks.add(track)
        }
        return foundTracks
    }

    private fun extractTrackMetadata(context: Context, uri: Uri, fallbackName: String, index: Int): TrackItem {
        var title = fallbackName.substringBeforeLast('.')
        var artist = "Audio Lokal"
        var durationSec = 180

        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            val metaTitle = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val metaArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val metaDuration = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()

            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()
            if (metaDuration != null && metaDuration > 0) {
                durationSec = (metaDuration / 1000).toInt().coerceAtLeast(1)
            }
        } catch (_: Exception) {
            // Use fallback name and default duration
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }

        val color = COLOR_PALETTE[index % COLOR_PALETTE.size]
        return TrackItem(
            id = System.currentTimeMillis() + index,
            title = title,
            artist = artist,
            color = color,
            duration = durationSec,
            uriString = uri.toString(),
            isLocal = true
        )
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var name: String? = null
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0)
                }
            }
        } catch (_: Exception) {}
        return name ?: uri.lastPathSegment
    }
}
