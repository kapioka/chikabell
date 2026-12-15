package com.chikabell.app.ui.locations

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chikabell.app.domain.model.NotificationPeriod
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun NotificationPeriodFields(form: LocationFormState, onChange: (LocationFormState) -> Unit, enabled: Boolean) {
    val context = LocalContext.current
    val period = NotificationPeriod.parse(form.periodSpec)
    val zone = period?.zone ?: ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    fun select(label: String, selected: LocalDate, apply: (LocalDate) -> Unit) {
        DatePickerDialog(context, { _, year, month, day ->
            apply(LocalDate.of(year, month + 1, day))
        }, selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
            setTitle(label)
        }.show()
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("通知する期間", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = period == null, onClick = { onChange(form.copy(periodSpec = null)) },
                label = { Text("ずっと") }, enabled = enabled)
            FilterChip(selected = period != null, onClick = {
                if (period == null) onChange(form.copy(periodSpec = NotificationPeriod(today, today, zone).encode()))
            }, label = { Text("期間を指定") }, enabled = enabled)
        }
        if (period != null) {
            OutlinedButton(enabled = enabled, onClick = {
                select("開始日", period.first) { chosen ->
                    onChange(form.copy(periodSpec = NotificationPeriod(chosen, maxOf(chosen, period.last), zone).encode()))
                }
            }) { Text("開始日：${period.first}") }
            OutlinedButton(enabled = enabled, onClick = {
                select("終了日", period.last) { chosen ->
                    onChange(form.copy(periodSpec = NotificationPeriod(minOf(period.first, chosen), chosen, zone).encode()))
                }
            }) { Text("終了日：${period.last}") }
            Text("終了日まで有効（${zone.id}）。終了後は「終了した地点」に移ります。",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
