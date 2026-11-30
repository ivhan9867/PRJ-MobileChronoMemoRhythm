package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.CMRDefaults
import com.example.ui.theme.CMRPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Converts a "yyyy-MM-dd" string to UTC midnight millis as required by Material 3 DatePickerState,
 * avoiding local-timezone off-by-one day shifts.
 */
fun dateKeyToUtcMillis(dateKey: String): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
    }
    val parts = dateKey.trim().split("-")
    val year = parts.getOrNull(0)?.toIntOrNull()
    val month = parts.getOrNull(1)?.toIntOrNull()
    val day = parts.getOrNull(2)?.toIntOrNull()
    if (year != null && month != null && day != null && month in 1..12 && day in 1..31) {
        utcCal.set(year, month - 1, day, 0, 0, 0)
        utcCal.set(Calendar.MILLISECOND, 0)
        return utcCal.timeInMillis
    }
    val localToday = Calendar.getInstance()
    utcCal.set(
        localToday.get(Calendar.YEAR),
        localToday.get(Calendar.MONTH),
        localToday.get(Calendar.DAY_OF_MONTH),
        0,
        0,
        0
    )
    utcCal.set(Calendar.MILLISECOND, 0)
    return utcCal.timeInMillis
}

/**
 * Converts UTC midnight millis from Material 3 DatePickerState back to "yyyy-MM-dd".
 */
fun utcMillisToDateKey(utcMillis: Long): String {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        utcCal.get(Calendar.YEAR),
        utcCal.get(Calendar.MONTH) + 1,
        utcCal.get(Calendar.DAY_OF_MONTH)
    )
}

fun dateKeyToLocalDate(dateKey: String): Date? {
    return try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey.trim())
    } catch (_: Exception) {
        null
    }
}

fun parseTimeHHmmOrDefault(
    time: String,
    defaultHour: Int = 9,
    defaultMinute: Int = 0
): Pair<Int, Int> {
    val parts = time.trim().split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()
    val m = parts.getOrNull(1)?.toIntOrNull()
    return if (h != null && m != null && h in 0..23 && m in 0..59) {
        h to m
    } else {
        defaultHour.coerceIn(0, 23) to defaultMinute.coerceIn(0, 59)
    }
}

fun formatTimeHHmm(hour: Int, minute: Int): String {
    return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CMRDatePickerDialog(
    initialDateKey: String,
    title: String = "Pilih Tanggal",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialMillis = remember(initialDateKey) { dateKeyToUtcMillis(initialDateKey) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val selected = datePickerState.selectedDateMillis ?: initialMillis
                    onConfirm(utcMillisToDateKey(selected))
                },
                colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                modifier = Modifier.testTag("date_picker_confirm_button")
            ) {
                Text("Pilih", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("date_picker_dismiss_button")
            ) {
                Text("Batal")
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = DatePickerDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            colors = DatePickerDefaults.colors(
                selectedDayContainerColor = CMRPrimary,
                selectedDayContentColor = Color.White,
                todayDateBorderColor = CMRPrimary,
                todayContentColor = CMRPrimary,
                selectedYearContainerColor = CMRPrimary,
                selectedYearContentColor = Color.White,
                currentYearContentColor = CMRPrimary
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CMRTimePickerDialog(
    initialTime: String,
    title: String = "Pilih Waktu",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val (initHour, initMinute) = remember(initialTime) { parseTimeHHmmOrDefault(initialTime) }
    val timePickerState = rememberTimePickerState(
        initialHour = initHour,
        initialMinute = initMinute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { useKeyboardInput = !useKeyboardInput },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("time_picker_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Outlined.Schedule else Icons.Outlined.Keyboard,
                            contentDescription = if (useKeyboardInput) "Gunakan jam analog" else "Ketik jam manual",
                            tint = CMRPrimary
                        )
                    }
                }

                val pickerColors = TimePickerDefaults.colors(
                    clockDialSelectedContentColor = Color.White,
                    selectorColor = CMRPrimary,
                    timeSelectorSelectedContainerColor = CMRPrimary.copy(alpha = 0.16f),
                    timeSelectorSelectedContentColor = CMRPrimary
                )

                if (useKeyboardInput) {
                    TimeInput(
                        state = timePickerState,
                        colors = pickerColors
                    )
                } else {
                    TimePicker(
                        state = timePickerState,
                        colors = pickerColors
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("time_picker_dismiss_button")
                    ) {
                        Text("Batal")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(formatTimeHHmm(timePickerState.hour, timePickerState.minute))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                        modifier = Modifier.testTag("time_picker_confirm_button")
                    ) {
                        Text("Pilih", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DatePickerField(
    label: String,
    dateKey: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    dialogTitle: String = "Pilih $label"
) {
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        CMRDatePickerDialog(
            initialDateKey = dateKey,
            title = dialogTitle,
            onDismiss = { showDialog = false },
            onConfirm = { picked ->
                onDateSelected(picked)
                showDialog = false
            }
        )
    }

    val displayDate = remember(dateKey) {
        val formatted = CMRDefaults.formatIndonesianDate(dateKey, "EEE, d MMM yyyy")
        formatted.ifBlank { dateKey }
    }

    Surface(
        onClick = { showDialog = true },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier.defaultMinSize(minHeight = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = label,
                tint = CMRPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayDate,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TimePickerField(
    label: String,
    time: String,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    dialogTitle: String = "Pilih $label"
) {
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        CMRTimePickerDialog(
            initialTime = time,
            title = dialogTitle,
            onDismiss = { showDialog = false },
            onConfirm = { picked ->
                onTimeSelected(picked)
                showDialog = false
            }
        )
    }

    Surface(
        onClick = { showDialog = true },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = modifier.defaultMinSize(minHeight = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = label,
                tint = CMRPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = time.ifBlank { "--:--" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
