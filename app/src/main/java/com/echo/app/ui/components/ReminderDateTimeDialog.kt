package com.echo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import java.util.Calendar
import java.util.TimeZone

/**
 * Two-step monochrome DatePicker -> TimePicker dialog for custom reminder scheduling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDateTimeDialog(
    initialMillis: Long = System.currentTimeMillis() + 3_600_000L,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var pickedDateUtcMillis by remember { mutableStateOf<Long?>(null) }

    if (pickedDateUtcMillis == null) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            shape = EchoShapes.Card,
            colors = DatePickerDefaults.colors(
                containerColor = EchoColors.SurfaceElevated,
            ),
            confirmButton = {
                PillButton(
                    label = "Next",
                    onClick = {
                        pickedDateUtcMillis = datePickerState.selectedDateMillis ?: initialMillis
                    },
                    prominent = true,
                )
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = EchoColors.TextSecondary)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = EchoColors.SurfaceElevated,
                    titleContentColor = EchoColors.TextSecondary,
                    headlineContentColor = EchoColors.TextPrimary,
                    weekdayContentColor = EchoColors.TextTertiary,
                    subheadContentColor = EchoColors.TextSecondary,
                    navigationContentColor = EchoColors.TextPrimary,
                    yearContentColor = EchoColors.TextSecondary,
                    currentYearContentColor = EchoColors.TextPrimary,
                    selectedYearContentColor = EchoColors.Background,
                    selectedYearContainerColor = EchoColors.TextPrimary,
                    dayContentColor = EchoColors.TextPrimary,
                    disabledDayContentColor = EchoColors.TextTertiary,
                    selectedDayContentColor = EchoColors.Background,
                    selectedDayContainerColor = EchoColors.TextPrimary,
                    todayContentColor = EchoColors.TextPrimary,
                    todayDateBorderColor = EchoColors.BorderStrong,
                    dividerColor = EchoColors.BorderSubtle,
                ),
            )
        }
    } else {
        val cal = remember(initialMillis) {
            Calendar.getInstance().apply { timeInMillis = initialMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false,
        )

        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = EchoColors.SurfaceElevated,
            titleContentColor = EchoColors.TextPrimary,
            textContentColor = EchoColors.TextSecondary,
            shape = EchoShapes.Card,
            title = {
                Text(
                    text = "CHOOSE TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextSecondary,
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = EchoColors.Surface,
                            clockDialSelectedContentColor = EchoColors.Background,
                            clockDialUnselectedContentColor = EchoColors.TextPrimary,
                            selectorColor = EchoColors.TextPrimary,
                            containerColor = EchoColors.SurfaceElevated,
                            periodSelectorBorderColor = EchoColors.Border,
                            periodSelectorSelectedContainerColor = EchoColors.TextPrimary,
                            periodSelectorUnselectedContainerColor = EchoColors.Surface,
                            periodSelectorSelectedContentColor = EchoColors.Background,
                            periodSelectorUnselectedContentColor = EchoColors.TextSecondary,
                            timeSelectorSelectedContainerColor = EchoColors.SurfaceGlassStrong,
                            timeSelectorUnselectedContainerColor = EchoColors.Surface,
                            timeSelectorSelectedContentColor = EchoColors.TextPrimary,
                            timeSelectorUnselectedContentColor = EchoColors.TextSecondary,
                        ),
                    )
                }
            },
            confirmButton = {
                PillButton(
                    label = "Set reminder",
                    onClick = {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedDateUtcMillis!!
                        }
                        val localCal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onConfirm(localCal.timeInMillis)
                    },
                    prominent = true,
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                    TextButton(onClick = { pickedDateUtcMillis = null }) {
                        Text("Back", color = EchoColors.TextSecondary)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = EchoColors.TextSecondary)
                    }
                }
            },
        )
    }
}
