package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.MilestoneTag
import com.example.model.Project
import com.example.model.ProjectStatus
import com.example.model.ShiftLabel
import com.example.model.Worker
import com.example.model.WorkerSpecialty
import com.example.model.WorkerStatus
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectFormDialog(
  initialProject: Project?,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    location: String,
    clientName: String,
    status: ProjectStatus,
    progressPercent: Long,
    targetDate: String,
    notes: String,
  ) -> Unit,
) {
  var name by remember { mutableStateOf(initialProject?.name ?: "") }
  var location by remember { mutableStateOf(initialProject?.location ?: "") }
  var clientName by remember { mutableStateOf(initialProject?.clientName ?: "") }
  var status by remember { mutableStateOf(initialProject?.statusEnum ?: ProjectStatus.ACTIVE) }
  var progress by remember {
    mutableFloatStateOf((initialProject?.progressPercent ?: 0L).toFloat())
  }
  var targetDate by remember {
    mutableStateOf(initialProject?.targetDate?.ifBlank { offsetIsoDate(30) } ?: offsetIsoDate(30))
  }
  var notes by remember { mutableStateOf(initialProject?.notes ?: "") }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Text(
        text = if (initialProject == null) "Proyek Baru" else "Edit Proyek",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it.take(80)
            validationError = null
          },
          label = { Text("Nama Proyek *") },
          placeholder = { Text("Contoh: Renovasi Ruko Arjawinangun") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_name_input"),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it.take(120) },
          label = { Text("Lokasi Proyek") },
          placeholder = { Text("Jl. Pahlawan, Arjawinangun") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_location_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = clientName,
            onValueChange = { clientName = it.take(80) },
            label = { Text("Klien / Pemilik") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = targetDate,
            onValueChange = { targetDate = it.take(20) },
            label = { Text("Target (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Text(
          text = "Status Proyek",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          ProjectStatus.entries.forEach { option ->
            FilterChip(
              selected = status == option,
              onClick = {
                status = option
                if (option == ProjectStatus.COMPLETED) progress = 100f
              },
              label = { Text(option.labelId) },
            )
          }
        }
        if (status == ProjectStatus.COMPLETED) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "Catatan: Proyek berstatus Selesai akan dikunci permanen sebagai arsip.",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Progres Awal", style = MaterialTheme.typography.labelLarge)
            Text(
              text = "${progress.roundToLong()}%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = progress,
            onValueChange = { progress = it },
            valueRange = 0f..100f,
            steps = 19,
          )
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it.take(400) },
          label = { Text("Catatan Lapangan") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        if (validationError != null) {
          Text(
            text = validationError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isEmpty()) {
            validationError = "Nama proyek wajib diisi."
            return@Button
          }
          onSave(
            name.trim(),
            location.trim(),
            clientName.trim(),
            status,
            progress.roundToLong().coerceIn(0L, 100L),
            targetDate.trim(),
            notes.trim(),
          )
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("save_project_button"),
      ) {
        Text(if (isSubmitting) "Menyimpan..." else "Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Batal")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkerFormDialog(
  initialWorker: Worker?,
  projects: List<Project>,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    specialty: WorkerSpecialty,
    phone: String,
    dailyWage: Long,
    workerStatus: WorkerStatus,
    assignedProject: Project?,
  ) -> Unit,
) {
  var name by remember { mutableStateOf(initialWorker?.name ?: "") }
  var specialty by remember {
    mutableStateOf(initialWorker?.specialtyEnum ?: WorkerSpecialty.TUKANG_BATU)
  }
  var phone by remember { mutableStateOf(initialWorker?.phone ?: "") }
  var wageText by remember {
    mutableStateOf((initialWorker?.dailyWage ?: 150_000L).toString())
  }
  var workerStatus by remember {
    mutableStateOf(initialWorker?.statusEnum ?: WorkerStatus.AVAILABLE)
  }
  var selectedProject by remember {
    mutableStateOf(
      projects.firstOrNull { it.id == initialWorker?.assignedProjectId }
    )
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Text(
        text = if (initialWorker == null) "Tambah Tukang" else "Edit Data Tukang",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it.take(60)
            validationError = null
          },
          label = { Text("Nama Tukang *") },
          placeholder = { Text("Contoh: Kang Tarjo") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("worker_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = wageText,
            onValueChange = { input ->
              wageText = input.filter { it.isDigit() }.take(8)
              validationError = null
            },
            label = { Text("Upah / Hari (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("worker_wage_input"),
          )
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it.take(25) },
            label = { Text("No. HP / WA") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Text("Keahlian", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          WorkerSpecialty.entries.forEach { option ->
            FilterChip(
              selected = specialty == option,
              onClick = { specialty = option },
              label = { Text(option.labelId) },
            )
          }
        }
        Text("Status Saat Ini", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          WorkerStatus.entries.forEach { option ->
            FilterChip(
              selected = workerStatus == option,
              onClick = { workerStatus = option },
              label = { Text(option.labelId) },
            )
          }
        }
        val activeProjects = projects.filter { it.statusEnum != ProjectStatus.COMPLETED }
        if (activeProjects.isNotEmpty()) {
          Text("Penugasan Proyek (Opsional)", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = selectedProject == null,
              onClick = { selectedProject = null },
              label = { Text("Belum Ditugaskan") },
            )
            activeProjects.forEach { proj ->
              FilterChip(
                selected = selectedProject?.id == proj.id,
                onClick = {
                  selectedProject = proj
                  if (workerStatus == WorkerStatus.AVAILABLE) {
                    workerStatus = WorkerStatus.ON_SITE
                  }
                },
                label = { Text(proj.name) },
              )
            }
          }
        }
        if (validationError != null) {
          Text(
            text = validationError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isEmpty()) {
            validationError = "Nama tukang wajib diisi."
            return@Button
          }
          val wage = wageText.toLongOrNull() ?: 0L
          if (wage > 10_000_000L) {
            validationError = "Nominal upah maksimal Rp 10.000.000."
            return@Button
          }
          onSave(name.trim(), specialty, phone.trim(), wage, workerStatus, selectedProject)
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("save_worker_button"),
      ) {
        Text(if (isSubmitting) "Menyimpan..." else "Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Batal")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleFormDialog(
  projects: List<Project>,
  workers: List<Worker>,
  defaultDate: String,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    project: Project,
    worker: Worker,
    workDate: String,
    shiftLabel: ShiftLabel,
    taskTitle: String,
  ) -> Unit,
) {
  val activeProjects = remember(projects) {
    projects.filter { it.statusEnum != ProjectStatus.COMPLETED }.ifEmpty { projects }
  }
  var selectedProject by remember { mutableStateOf(activeProjects.firstOrNull()) }
  var selectedWorker by remember { mutableStateOf(workers.firstOrNull()) }
  var workDate by remember { mutableStateOf(defaultDate) }
  var shiftLabel by remember { mutableStateOf(ShiftLabel.PAGI_SORE) }
  var taskTitle by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = { Text("Jadwal Kerja Tukang", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (activeProjects.isEmpty() || workers.isEmpty()) {
          Text(
            text = "Tambahkan minimal 1 proyek dan 1 tukang terlebih dahulu sebelum membuat jadwal kerja.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        } else {
          Text("Pilih Proyek", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            activeProjects.forEach { proj ->
              FilterChip(
                selected = selectedProject?.id == proj.id,
                onClick = { selectedProject = proj },
                label = { Text(proj.name) },
              )
            }
          }
          Text("Pilih Tukang", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            workers.forEach { worker ->
              FilterChip(
                selected = selectedWorker?.id == worker.id,
                onClick = { selectedWorker = worker },
                label = { Text("${worker.name} (${worker.specialtyEnum.shortCode})") },
              )
            }
          }
          Text("Tanggal Kerja", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val today = todayIsoDate()
            val tomorrow = offsetIsoDate(1)
            val dayAfter = offsetIsoDate(2)
            FilterChip(
              selected = workDate == today,
              onClick = { workDate = today },
              label = { Text("Hari Ini") },
            )
            FilterChip(
              selected = workDate == tomorrow,
              onClick = { workDate = tomorrow },
              label = { Text("Besok") },
            )
            FilterChip(
              selected = workDate == dayAfter,
              onClick = { workDate = dayAfter },
              label = { Text("Lusa") },
            )
          }
          OutlinedTextField(
            value = workDate,
            onValueChange = {
              workDate = it.take(10)
              validationError = null
            },
            label = { Text("Tanggal (YYYY-MM-DD) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("schedule_date_input"),
          )
          Text("Shift Kerja", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShiftLabel.entries.forEach { shift ->
              FilterChip(
                selected = shiftLabel == shift,
                onClick = { shiftLabel = shift },
                label = { Text("${shift.labelId} (${shift.timeWindow})") },
              )
            }
          }
          OutlinedTextField(
            value = taskTitle,
            onValueChange = {
              taskTitle = it.take(120)
              validationError = null
            },
            label = { Text("Pekerjaan / Tugas Harian *") },
            placeholder = { Text("Contoh: Pemasangan bata dinding lantai 1") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("schedule_task_input"),
          )
        }
        if (validationError != null) {
          Text(
            text = validationError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val proj = selectedProject
          val worker = selectedWorker
          if (proj == null || worker == null) {
            validationError = "Proyek dan tukang harus dipilih."
            return@Button
          }
          if (!workDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
            validationError = "Format tanggal harus YYYY-MM-DD (misal 2026-11-28)."
            return@Button
          }
          if (taskTitle.trim().isEmpty()) {
            validationError = "Uraian pekerjaan wajib diisi."
            return@Button
          }
          onSave(proj, worker, workDate, shiftLabel, taskTitle.trim())
        },
        enabled = !isSubmitting && activeProjects.isNotEmpty() && workers.isNotEmpty(),
        modifier = Modifier.testTag("save_schedule_button"),
      ) {
        Text(if (isSubmitting) "Menyimpan..." else "Jadwalkan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Batal")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressLogDialog(
  project: Project,
  defaultAuthorName: String,
  defaultWorkerCount: Int,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    description: String,
    authorName: String,
    progressAfter: Long,
    workerCount: Long,
    milestoneTag: MilestoneTag,
    markCompletedIf100: Boolean,
  ) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var authorName by remember { mutableStateOf(defaultAuthorName.ifBlank { "Mandor" }) }
  var progressAfter by remember { mutableFloatStateOf(project.progressPercent.toFloat()) }
  var workerCountText by remember {
    mutableStateOf(defaultWorkerCount.coerceAtLeast(1).toString())
  }
  var milestoneTag by remember { mutableStateOf(MilestoneTag.STRUKTUR) }
  var markCompletedIf100 by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = {
      Column {
        Text("Catat Progres Lapangan", style = MaterialTheme.typography.titleLarge)
        Text(
          text = project.name,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Tahapan Konstruksi", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          MilestoneTag.entries.forEach { tag ->
            FilterChip(
              selected = milestoneTag == tag,
              onClick = { milestoneTag = tag },
              label = { Text(tag.labelId) },
            )
          }
        }
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Pembaruan Progres", style = MaterialTheme.typography.labelLarge)
            Text(
              text = "${progressAfter.roundToLong()}%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = progressAfter,
            onValueChange = { progressAfter = it },
            valueRange = 0f..100f,
            steps = 19,
          )
        }
        if (progressAfter.roundToLong() >= 100L) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = markCompletedIf100,
              onCheckedChange = { markCompletedIf100 = it },
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Tandai proyek Selesai (dikunci permanen)",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it.take(100)
            validationError = null
          },
          label = { Text("Ringkasan Pekerjaan *") },
          placeholder = { Text("Contoh: Pengecoran dak lantai 2 selesai") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("progress_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it.take(500) },
          label = { Text("Detail Lapangan / Kendala") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = authorName,
            onValueChange = { authorName = it.take(60) },
            label = { Text("Pelapor") },
            singleLine = true,
            modifier = Modifier.weight(1.4f),
          )
          OutlinedTextField(
            value = workerCountText,
            onValueChange = { workerCountText = it.filter { c -> c.isDigit() }.take(3) },
            label = { Text("Jml Tukang") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        if (validationError != null) {
          Text(
            text = validationError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().isEmpty()) {
            validationError = "Ringkasan pekerjaan wajib diisi."
            return@Button
          }
          val count = (workerCountText.toLongOrNull() ?: 1L).coerceIn(0L, 200L)
          onSave(
            title.trim(),
            description.trim(),
            authorName.trim().ifEmpty { "Mandor" },
            progressAfter.roundToLong().coerceIn(0L, 100L),
            count,
            milestoneTag,
            markCompletedIf100 && progressAfter.roundToLong() >= 100L,
          )
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("save_progress_button"),
      ) {
        Text(if (isSubmitting) "Mengirim..." else "Kirim Progres")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSubmitting) {
        Text("Batal")
      }
    },
  )
}
