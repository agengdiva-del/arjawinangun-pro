package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ProgressLog
import com.example.model.Project
import com.example.model.ProjectStatus
import com.example.model.WorkSchedule
import com.example.model.Worker
import com.example.ui.components.BlueprintProgressRing
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.attendanceStatusColors
import com.example.ui.components.formatReadableIsoDate
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.projectStatusColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
  projects: List<Project>,
  workers: List<Worker>,
  schedules: List<WorkSchedule>,
  progressLogs: List<ProgressLog>,
  selectedProjectId: String?,
  onSelectProject: (String?) -> Unit,
  onAddProject: () -> Unit,
  onEditProject: (Project) -> Unit,
  onDeleteProject: (Project) -> Unit,
  onLogProgress: (Project) -> Unit,
  onDeleteProgressLog: (ProgressLog) -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedProject = remember(projects, selectedProjectId) {
    projects.firstOrNull { it.id == selectedProjectId }
  }

  if (selectedProject != null) {
    ProjectDetailView(
      project = selectedProject,
      workers = workers.filter { it.assignedProjectId == selectedProject.id },
      schedules = schedules.filter { it.projectId == selectedProject.id },
      logs = progressLogs.filter { it.projectId == selectedProject.id },
      onBack = { onSelectProject(null) },
      onEdit = { onEditProject(selectedProject) },
      onDelete = {
        onDeleteProject(selectedProject)
        onSelectProject(null)
      },
      onLogProgress = { onLogProgress(selectedProject) },
      onDeleteLog = onDeleteProgressLog,
      modifier = modifier,
    )
    return
  }

  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<ProjectStatus?>(null) }

  val filteredProjects = remember(projects, searchQuery, statusFilter) {
    projects.filter { proj ->
      val matchesStatus = statusFilter == null || proj.statusEnum == statusFilter
      val matchesQuery =
        searchQuery.isBlank() ||
          proj.name.contains(searchQuery, ignoreCase = true) ||
          proj.location.contains(searchQuery, ignoreCase = true) ||
          proj.clientName.contains(searchQuery, ignoreCase = true)
      matchesStatus && matchesQuery
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text("Cari proyek atau lokasi...") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("project_search_input"),
      )
    }

    item {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = statusFilter == null,
          onClick = { statusFilter = null },
          label = { Text("Semua (${projects.size})") },
        )
        ProjectStatus.entries.forEach { st ->
          val count = projects.count { it.statusEnum == st }
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = if (statusFilter == st) null else st },
            label = { Text("${st.labelId} ($count)") },
          )
        }
      }
    }

    if (filteredProjects.isEmpty()) {
      item {
        EmptyIllustrationCard(
          imageRes = R.drawable.img_empty_projects,
          title = if (projects.isEmpty()) "Daftar Proyek Kosong" else "Proyek Tidak Ditemukan",
          subtitle =
            if (projects.isEmpty())
              "Tambahkan proyek bangunan untuk melacak jadwal tukang, progres, dan target selesai."
            else "Coba ubah filter status atau kata kunci pencarian.",
          actionLabel = "+ Buat Proyek Baru",
          onAction = onAddProject,
          actionTag = "empty_projects_add_button",
        )
      }
    } else {
      items(filteredProjects, key = { it.id }) { project ->
        val (badgeBg, badgeFg) = projectStatusColors(project.statusEnum)
        val assignedCount = workers.count { it.assignedProjectId == project.id }
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onSelectProject(project.id) }
              .testTag("project_card_${project.id}"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              BlueprintProgressRing(progressPercent = project.progressPercent.toInt())
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  StatusPillBadge(
                    label = project.statusEnum.labelId,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                  )
                  if (assignedCount > 0) {
                    StatusPillBadge(
                      label = "$assignedCount tukang",
                      containerColor = MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = project.name,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (project.location.isNotBlank()) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.LocationOn,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = project.location,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
            LinearProgressIndicator(
              progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  if (project.targetDate.isNotBlank()) "Target: ${formatReadableIsoDate(project.targetDate)}"
                  else "Klien: ${project.clientName.ifBlank { "-" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              if (project.statusEnum != ProjectStatus.COMPLETED) {
                TextButton(
                  onClick = { onLogProgress(project) },
                  modifier = Modifier.testTag("log_progress_btn_${project.id}"),
                ) {
                  Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Update Progres")
                }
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
private fun ProjectDetailView(
  project: Project,
  workers: List<Worker>,
  schedules: List<WorkSchedule>,
  logs: List<ProgressLog>,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onLogProgress: () -> Unit,
  onDeleteLog: (ProgressLog) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var showDeleteConfirm by remember { mutableStateOf(false) }
  val (badgeBg, badgeFg) = projectStatusColors(project.statusEnum)

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Hapus Proyek?") },
      text = { Text("Proyek \"${project.name}\" akan dihapus dari daftar proyek aktif Anda.") },
      confirmButton = {
        Button(onClick = {
          showDeleteConfirm = false
          onDelete()
        }) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
      },
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("project_detail_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
          }
          Text("Detail Proyek", style = MaterialTheme.typography.titleLarge)
        }
        Row {
          if (project.statusEnum != ProjectStatus.COMPLETED) {
            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_project_icon")) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit proyek")
            }
          }
          IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_project_icon")) {
            Icon(Icons.Rounded.Delete, contentDescription = "Hapus proyek", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            BlueprintProgressRing(progressPercent = project.progressPercent.toInt(), size = 72.dp, strokeWidth = 7.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              StatusPillBadge(label = project.statusEnum.labelId, containerColor = badgeBg, contentColor = badgeFg)
              Text(project.name, style = MaterialTheme.typography.headlineSmall)
              if (project.location.isNotBlank()) {
                Text(
                  text = project.location,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          if (project.clientName.isNotBlank() || project.targetDate.isNotBlank()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Klien: ${project.clientName.ifBlank { "-" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Target: ${formatReadableIsoDate(project.targetDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (project.notes.isNotBlank()) {
            Text(text = project.notes, style = MaterialTheme.typography.bodyMedium)
          }
          if (project.statusEnum != ProjectStatus.COMPLETED) {
            Button(
              onClick = onLogProgress,
              modifier = Modifier.fillMaxWidth().testTag("detail_log_progress_button"),
              shape = MaterialTheme.shapes.small,
            ) {
              Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Catat Progres Lapangan")
            }
          } else {
            OutlinedButton(
              onClick = {},
              enabled = false,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Proyek Selesai (Arsip Terkunci)")
            }
          }
        }
      }
    }

    item {
      Text("Tukang Ditugaskan (${workers.size})", style = MaterialTheme.typography.titleMedium)
    }
    if (workers.isEmpty()) {
      item {
        Text(
          text = "Belum ada tukang yang ditugaskan langsung ke proyek ini.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(workers, key = { it.id }) { worker ->
        Card(
          shape = MaterialTheme.shapes.small,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
              Text(worker.name, style = MaterialTheme.typography.titleSmall)
              Text(worker.specialtyEnum.labelId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPillBadge(
              label = worker.statusEnum.labelId,
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }

    item {
      Text("Jadwal Kerja Proyek (${schedules.size})", style = MaterialTheme.typography.titleMedium)
    }
    if (schedules.isEmpty()) {
      item {
        Text(
          text = "Belum ada jadwal kerja untuk proyek ini.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(schedules.take(8), key = { it.id }) { sched ->
        val (sBg, sFg) = attendanceStatusColors(sched.attendanceEnum)
        Card(
          shape = MaterialTheme.shapes.small,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${sched.workerName} • ${formatReadableIsoDate(sched.workDate)}", style = MaterialTheme.typography.titleSmall)
              Text(sched.taskTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPillBadge(label = sched.attendanceEnum.labelId, containerColor = sBg, contentColor = sFg)
          }
        }
      }
    }

    item {
      Text("Riwayat Progres (${logs.size})", style = MaterialTheme.typography.titleMedium)
    }
    if (logs.isEmpty()) {
      item {
        Text(
          text = "Belum ada catatan progres lapangan.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(logs, key = { it.id }) { log ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPillBadge(
                label = "${log.milestoneEnum.labelId} • ${log.progressAfter}%",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              IconButton(onClick = { onDeleteLog(log) }, modifier = Modifier.size(32.dp)) {
                Icon(
                  Icons.Rounded.Delete,
                  contentDescription = "Hapus log",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Text(log.title, style = MaterialTheme.typography.titleSmall)
            if (log.description.isNotBlank()) {
              Text(log.description, style = MaterialTheme.typography.bodySmall)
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
