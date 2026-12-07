package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.NoteItem
import com.example.model.SheetType
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.i18n.tr
import com.example.ui.theme.CMRDanger
import com.example.ui.theme.CMRObsidian
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.noteBrush
import com.example.viewmodel.CMRViewModel

@Composable
fun NotesScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val search by viewModel.noteSearch.collectAsState()
    val filter by viewModel.noteFilter.collectAsState()
    var noteToDelete by remember { mutableStateOf<NoteItem?>(null) }

    noteToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Hapus Catatan?") },
            text = {
                Text("Catatan \"${target.title.ifBlank { "Tanpa judul" }}\" akan dihapus.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteNote(target.id)
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }

    val sortedNotes = remember(state.notes) {
        state.notes.sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAt })
    }

    val filteredNotes = remember(sortedNotes, search, filter) {
        sortedNotes.filter { note ->
            val matchesSearch = (note.title + " " + note.body).contains(search, ignoreCase = true)
            val matchesFilter = when (filter) {
                "Semua" -> true
                "Disematkan" -> note.pinned
                else -> note.label == filter
            }
            matchesSearch && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("notes_screen_container")
    ) {
        // Search Bar (Ref 1 Clean Pill Input)
        OutlinedTextField(
            value = search,
            onValueChange = { viewModel.setNoteSearch(it) },
            placeholder = { Text(tr("Cari judul atau isi catatan", "Search note titles or content")) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = CMRPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .testTag("note_search_input"),
            shape = RoundedCornerShape(22.dp)
        )

        // Filters (Obsidian x Surface Pill Chips)
        val activePillBg = cmrActivePillContainerColor()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Semua" to tr("Semua", "All"),
                "Disematkan" to tr("Disematkan", "Pinned"),
                "Pribadi" to tr("Pribadi", "Personal"),
                "Kelas" to tr("Kelas", "Class"),
                "Belajar" to tr("Belajar", "Study"),
                "Ide" to tr("Ide", "Ideas")
            ).forEach { (f, displayLabel) ->
                val selected = filter == f
                Surface(
                    onClick = { viewModel.setNoteFilter(f) },
                    shape = CircleShape,
                    color = if (selected) activePillBg else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = if (selected) 4.dp else 1.dp
                ) {
                    Text(
                        text = displayLabel,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Note Grid
        if (filteredNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    CapybaraMascot(
                        mood = CapybaraMood.CHILL_FLOAT,
                        size = 116.dp
                    )
                    Text(
                        text = if (state.notes.isNotEmpty()) {
                            tr("Tidak ada catatan yang cocok.", "No matching notes found.")
                        } else {
                            tr("Catatan pertamamu menunggu untuk ditulis.", "Your first note is waiting to be written.")
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredNotes, key = { it.id }) { note ->
                    Surface(
                        onClick = { viewModel.openSheet(SheetType.Note, note.id) },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .height(174.dp)
                            .shadow(8.dp, RoundedCornerShape(22.dp), spotColor = CMRObsidian.copy(alpha = 0.2f)),
                        color = Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(noteBrush(note.color))
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = note.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (note.pinned) {
                                            Icon(Icons.Default.PushPin, contentDescription = "Disematkan", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(
                                            onClick = { noteToDelete = note },
                                            modifier = Modifier
                                                .size(30.dp)
                                                .background(Color.Black.copy(alpha = 0.22f), CircleShape)
                                                .testTag("delete_note_card_${note.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Hapus Catatan",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = note.title.ifBlank { "Tanpa judul" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = note.body.ifBlank { "Belum ada isi." },
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val dateLabel = CMRDefaults.formatIndonesianDate(note.updatedAt, "d MMM")
                                        Text(
                                            text = if (!note.noteTime.isNullOrBlank()) "$dateLabel · ${note.noteTime}" else dateLabel,
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                        if (note.reminderEnabled && !note.noteTime.isNullOrBlank()) {
                                            Icon(
                                                Icons.Default.NotificationsActive,
                                                contentDescription = "Pengingat Aktif",
                                                tint = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (note.images.isNotEmpty()) {
                                            Icon(Icons.Default.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                                        }
                                        if (note.videos.isNotEmpty()) {
                                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                                        }
                                        if (note.audios.isNotEmpty()) {
                                            Icon(Icons.Default.AudioFile, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                                        }
                                        if (note.links.isNotEmpty()) {
                                            Icon(Icons.Default.Link, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.openSheet(SheetType.Note) },
            shape = CircleShape,
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(52.dp)
                .testTag("notes_new_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = activePillBg,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(tr("Catatan baru", "New note"), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
