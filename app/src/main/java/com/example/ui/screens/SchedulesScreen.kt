package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AttendanceStatus
import com.example.model.Project
import com.example.model.WorkSchedule
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.attendanceStatusColors
import com.example.ui.components.formatReadableIsoDate
import com.example.ui.components.offsetIsoDate
import com.example.ui.components.todayIsoDate

private enum class DateFilterMode(val label: String) {
  TODAY("Hari Ini"),
  TOMORROW("Besok"),
  ALL("Semua Tanggal"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedulesScreen(
  schedules: List<WorkSchedule>,
  projects: List<Project>,
  onAddSchedule: (defaultDate: String) -> Unit,
  onUpdateAttendance: (WorkSchedule, AttendanceStatus) -> Unit,
  onDeleteSchedule: (WorkSchedule) -> Unit,
  modifier: Modifier = Modifier,
) {
  var dateMode by remember { mutableStateOf(DateFilterMode.TODAY) }
  var selectedProjectId by remember { mutableStateOf<String?>(null) }
  var confirmFinalizeSchedule by remember { mutableStateOf<WorkSchedule?>(null) }

  val today = remember { todayIsoDate() }
  val tomorrow = remember { offsetIsoDate(1) }

  val filteredSchedules = remember(schedules, dateMode, selectedProjectId, today, tomorrow) {
    schedules.filter { sched ->
      val matchesDate =
        when (dateMode) {
          DateFilterMode.TODAY -> sched.workDate == today
          DateFilterMode.TOMORROW -> sched.workDate == tomorrow
          DateFilterMode.ALL -> true
        }
      val matchesProject = selectedProjectId == null || sched.projectId == selectedProjectId
      matchesDate && matchesProject
    }
  }

  if (confirmFinalizeSchedule != null) {
    val target = confirmFinalizeSchedule!!
    AlertDialog(
      onDismissRequest = { confirmFinalizeSchedule = null },
      title = { Text("Selesaikan Shift Tukang?") },
      text = {
        Text(
          "Shift ${target.workerName} pada ${formatReadableIsoDate(target.workDate)} akan ditandai Selesai dan dikunci untuk pencatatan upah."
        )
      },
      confirmButton = {
        Button(onClick = {
          confirmFinalizeSchedule = null
          onUpdateAttendance(target, AttendanceStatus.SELESAI)
        }) {
          Text("Ya, Selesai")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmFinalizeSchedule = null }) { Text("Batal") }
      },
    )
  }

  val defaultNewDate =
    when (dateMode) {
      DateFilterMode.TOMORROW -> tomorrow
      else -> today
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          DateFilterMode.entries.forEach { mode ->
            FilterChip(
              selected = dateMode == mode,
              onClick = { dateMode = mode },
              label = { Text(mode.label) },
              modifier = Modifier.testTag("schedule_date_filter_${mode.name}"),
            )
          }
        }
        if (projects.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = selectedProjectId == null,
              onClick = { selectedProjectId = null },
              label = { Text("Semua Proyek") },
            )
            projects.take(5).forEach { proj ->
              FilterChip(
                selected = selectedProjectId == proj.id,
                onClick = {
                  selectedProjectId = if (selectedProjectId == proj.id) null else proj.id
                },
                label = { Text(proj.name) },
              )
            }
          }
        }
      }
    }

    // Attendance summary ribbon
    item {
      val hadirCount =
        filteredSchedules.count {
          it.attendanceEnum == AttendanceStatus.HADIR || it.attendanceEnum == AttendanceStatus.SELESAI
        }
      val izinCount = filteredSchedules.count { it.attendanceEnum == AttendanceStatus.IZIN }
      val pendingCount = filteredSchedules.count { it.attendanceEnum == AttendanceStatus.SCHEDULED }

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          SummaryCountItem("Terjadwal", pendingCount)
          SummaryCountItem("Hadir / Selesai", hadirCount)
          SummaryCountItem("Izin", izinCount)
        }
      }
    }

    if (filteredSchedules.isEmpty()) {
      item {
        EmptyIllustrationCard(
          imageRes = R.drawable.img_empty_workers,
          title = "Belum Ada Jadwal Kerja",
          subtitle =
            "Susun jadwal tukang harian per proyek agar kehadiran dan pembagian tugas terpantau rapi.",
          actionLabel = "+ Buat Jadwal Kerja",
          onAction = { onAddSchedule(defaultNewDate) },
          actionTag = "empty_schedules_add_button",
        )
      }
    } else {
      items(filteredSchedules, key = { it.id }) { sched ->
        val (bg, fg) = attendanceStatusColors(sched.attendanceEnum)
        Card(
          modifier = Modifier.fillMaxWidth().testTag("schedule_card_${sched.id}"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                  contentColor = MaterialTheme.colorScheme.tertiary,
                ) {
                  Text(
                    text = sched.specialtyEnum.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = sched.workerName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = sched.projectName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              StatusPillBadge(
                label = sched.attendanceEnum.labelId,
                containerColor = bg,
                contentColor = fg,
              )
            }

            Text(
              text = sched.taskTitle,
              style = MaterialTheme.typography.bodyMedium,
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Rounded.AccessTime,
                  contentDescription = null,
                  modifier = Modifier.size(14.dp),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "${formatReadableIsoDate(sched.workDate)} • ${sched.shiftEnum.labelId} (${sched.shiftEnum.timeWindow})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (sched.attendanceEnum != AttendanceStatus.SELESAI) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (sched.attendanceEnum != AttendanceStatus.HADIR) {
                    OutlinedButton(
                      onClick = { onUpdateAttendance(sched, AttendanceStatus.HADIR) },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Hadir", style = MaterialTheme.typography.labelLarge)
                    }
                  }
                  if (sched.attendanceEnum != AttendanceStatus.IZIN) {
                    OutlinedButton(
                      onClick = { onUpdateAttendance(sched, AttendanceStatus.IZIN) },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Icon(Icons.Rounded.EventBusy, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Izin", style = MaterialTheme.typography.labelLarge)
                    }
                  }
                  Button(
                    onClick = { confirmFinalizeSchedule = sched },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Selesai", style = MaterialTheme.typography.labelLarge)
                  }
                }
              } else {
                Text(
                  text = "Shift selesai & terkunci",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { onDeleteSchedule(sched) },
                modifier = Modifier.size(40.dp),
              ) {
                Icon(
                  Icons.Rounded.Delete,
                  contentDescription = "Hapus jadwal",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}

@Composable
private fun SummaryCountItem(label: String, count: Int) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = "$count",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
