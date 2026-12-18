package dev.tripmory.feature.trips

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tripmory.R
import java.time.LocalDate

/**
 * Material3 date range picker wrapped in a dialog. Dates are inclusive whole
 * local days; the picker only works with UTC-midnight millis, so the selection
 * is converted through [toUtcEpochMillis] / [toUtcLocalDate].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScanRangePickerDialog(
    initialStartDate: LocalDate,
    initialEndDateInclusive: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (startDate: LocalDate, endDateInclusive: LocalDate) -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartDate.toUtcEpochMillis(),
        initialSelectedEndDateMillis = initialEndDateInclusive.toUtcEpochMillis(),
    )
    val selectedStart = state.selectedStartDateMillis
    val selectedEnd = state.selectedEndDateMillis
    val canConfirm = selectedStart != null && selectedEnd != null && selectedStart <= selectedEnd

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    val start = selectedStart ?: return@TextButton
                    val end = selectedEnd ?: return@TextButton
                    onConfirm(start.toUtcLocalDate(), end.toUtcLocalDate())
                },
            ) {
                Text(
                    text = stringResource(R.string.scan_range_custom_confirm),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.scan_range_custom_cancel))
            }
        },
    ) {
        DateRangePicker(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp),
            showModeToggle = false,
            title = {
                Text(
                    text = stringResource(R.string.scan_range_custom_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            headline = {
                Text(
                    text = customRangeHeadline(
                        startMillis = state.selectedStartDateMillis,
                        endMillis = state.selectedEndDateMillis,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
        )
    }
}

@Composable
private fun customRangeHeadline(startMillis: Long?, endMillis: Long?): String {
    val start = startMillis?.toUtcLocalDate()
    val end = endMillis?.toUtcLocalDate()
    return when {
        start == null -> stringResource(R.string.scan_range_custom_headline_empty)
        end == null -> stringResource(
            R.string.scan_range_custom_headline_start,
            formatScanDate(start),
        )
        else -> stringResource(
            R.string.scan_range_custom_headline_range,
            formatScanDate(start),
            formatScanDate(end),
        )
    }
}
