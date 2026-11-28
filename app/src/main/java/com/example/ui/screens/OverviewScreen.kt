package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AttendanceStatus
import com.example.model.ProgressLog
import com.example.model.Project
import com.example.model.ProjectStatus
import com.example.model.WorkSchedule
import com.example.model.Worker
import com.example.model.WorkerStatus
import com.example.ui.components.BlueprintProgressRing
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.MetricTileCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.attendanceStatusColors
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.projectStatusColors
import com.example.ui.components.todayIsoDate
import com.example.ui.theme.BlueprintNavy
import com.example.ui.theme.BlueprintNavyLight
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SteelTeal
import com.example.ui.theme.TerracottaPrimary

@Composable
fun OverviewScreen(
  userDisplayName: String,
  projects: List<Project>,
  workers: List<Worker>,
  schedules: List<WorkSchedule>,
  progressLogs: List<ProgressLog>,
  onOpenProject: (Project) -> Unit,
  onAddProject: () -> Unit,
  onAddSchedule: () -> Unit,
  onLogProgress: (Project) -> Unit,
  onMarkScheduleAttendance: (WorkSchedule, AttendanceStatus) -> Unit,
  onNavigateTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val today = remember { todayIsoDate() }
  val activeProjects = remember(projects) {
    projects.filter { it.statusEnum == ProjectStatus.ACTIVE || it.statusEnum == ProjectStatus.PLANNING }
  }
  val onSiteWorkers = remember(workers) {
    workers.count { it.statusEnum == WorkerStatus.ON_SITE }
  }
  val todaySchedules = remember(schedules, today) {
    schedules.filter { it.workDate == today }
  }
  val todayPresent = remember(todaySchedules) {
    todaySchedules.count {
      it.attendanceEnum == AttendanceStatus.HADIR || it.attendanceEnum == AttendanceStatus.SELESAI
    }
  }
  val estimatedTodayPayroll = remember(todaySchedules, workers) {
    val workerWages = workers.associateBy({ it.id }, { it.dailyWage })
    todaySchedules
      .filter {
        it.attendanceEnum == AttendanceStatus.HADIR || it.attendanceEnum == AttendanceStatus.SELESAI
      }
      .sumOf { workerWages[it.workerId] ?: 0L }
  }
  val averageProgress = remember(activeProjects) {
    if (activeProjects.isEmpty()) 0
    else activeProjects.sumOf { it.progressPercent.toInt() } / activeProjects.size
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Live Blueprint Command Banner
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors = listOf(BlueprintNavy, BlueprintNavyLight)
                )
              )
              .padding(18.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Halo, ${userDisplayName.ifBlank { "Mandor" }}",
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Pantauan Proyek • $today",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.78f),
                )
              }
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = SafetyGreen.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, SafetyGreen.copy(alpha = 0.6f)),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                  Box(
                    modifier = Modifier.size(7.dp).clip(CircleShape).background(SafetyGreen)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "LIVE SYNC",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onAddSchedule,
                modifier = Modifier.weight(1f).testTag("overview_add_schedule_button"),
                shape = MaterialTheme.shapes.small,
              ) {
                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Jadwalkan Tukang", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = onAddProject,
                modifier = Modifier.weight(1f).testTag("overview_add_project_button"),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = "+ Proyek Baru",
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // 2x2 Real-Time KPI Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTileCard(
            title = "Proyek Aktif",
            value = "${activeProjects.size}",
            subtitle = "Rata-rata $averageProgress% selesai",
            icon = Icons.Rounded.Apartment,
            accentColor = TerracottaPrimary,
            modifier = Modifier.weight(1f),
          )
          MetricTileCard(
            title = "Tukang di Proyek",
            value = "$onSiteWorkers / ${workers.size}",
            subtitle = "Personel lapangan aktif",
            icon = Icons.Rounded.Engineering,
            accentColor = SteelTeal,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTileCard(
            title = "Absensi Hari Ini",
            value = "$todayPresent / ${todaySchedules.size}",
            subtitle = "Hadir & selesai shift",
            icon = Icons.Rounded.CalendarToday,
            accentColor = SafetyGreen,
            modifier = Modifier.weight(1f),
          )
          MetricTileCard(
            title = "Estimasi Upah",
            value = formatRupiah(estimatedTodayPayroll),
            subtitle = "Berdasarkan hadir hari ini",
            icon = Icons.Rounded.Payments,
            accentColor = SafetyAmber,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Active Projects Carousel / Empty Onboarding
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Progres Proyek Berjalan",
          style = MaterialTheme.typography.titleLarge,
        )
        if (projects.isNotEmpty()) {
          TextButton(onClick = { onNavigateTab(1) }) {
            Text("Semua (${projects.size})")
          }
        }
      }
    }

    if (projects.isEmpty()) {
      item {
        EmptyIllustrationCard(
          imageRes = R.drawable.img_empty_projects,
          title = "Belum Ada Proyek Konstruksi",
          subtitle =
            "Buat proyek pertama Anda untuk mulai menugaskan tukang dan memantau progres pekerjaan secara real-time.",
          actionLabel = "+ Tambah Proyek Pertama",
          onAction = onAddProject,
          actionTag = "empty_overview_add_project",
        )
      }
    } else {
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(projects.take(6), key = { it.id }) { project ->
            val (badgeBg, badgeFg) = projectStatusColors(project.statusEnum)
            Card(
              modifier =
                Modifier.width(276.dp)
                  .clickable { onOpenProject(project) }
                  .testTag("overview_project_card_${project.id}"),
              shape = MaterialTheme.shapes.medium,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  BlueprintProgressRing(progressPercent = project.progressPercent.toInt())
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPillBadge(
                      label = project.statusEnum.labelId,
                      containerColor = badgeBg,
                      contentColor = badgeFg,
                    )
                    Text(
                      text = project.name,
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = project.location.ifBlank { "Lokasi belum diisi" },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                LinearProgressIndicator(
                  progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                )
                if (project.statusEnum != ProjectStatus.COMPLETED) {
                  OutlinedButton(
                    onClick = { onLogProgress(project) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Icon(
                      Icons.Rounded.TrendingUp,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Catat Progres")
                  }
                }
              }
            }
          }
        }
      }
    }

    // Today's Quick Attendance Section
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Jadwal Tukang Hari Ini",
          style = MaterialTheme.typography.titleLarge,
        )
        TextButton(onClick = { onNavigateTab(2) }) {
          Text("Kelola Jadwal")
        }
      }
    }

    if (todaySchedules.isEmpty()) {
      item {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Belum ada shift hari ini", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Jadwalkan tukang untuk memantau kehadiran.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(onClick = onAddSchedule) { Text("+ Jadwal") }
          }
        }
      }
    } else {
      items(todaySchedules.take(5), key = { it.id }) { sched ->
        val (bg, fg) = attendanceStatusColors(sched.attendanceEnum)
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = sched.workerName,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                StatusPillBadge(
                  label = sched.attendanceEnum.labelId,
                  containerColor = bg,
                  contentColor = fg,
                )
              }
              Text(
                text = "${sched.projectName} • ${sched.taskTitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (sched.attendanceEnum == AttendanceStatus.SCHEDULED) {
              Button(
                onClick = { onMarkScheduleAttendance(sched, AttendanceStatus.HADIR) },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hadir", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }
    }

    // Recent Real-Time Progress Logs Feed
    if (progressLogs.isNotEmpty()) {
      item {
        Text(
          text = "Laporan Progres Terbaru",
          style = MaterialTheme.typography.titleLarge,
        )
      }
      items(progressLogs.take(5), key = { it.id }) { log ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = log.projectName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              StatusPillBadge(
                label = "${log.milestoneEnum.labelId} • ${log.progressAfter}%",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            Text(text = log.title, style = MaterialTheme.typography.titleSmall)
            if (log.description.isNotBlank()) {
              Text(
                text = log.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${log.authorName} • ${log.workerCount} tukang • ${formatTimestampShort(log.createdAt)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }
}
