package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConstructionRepository
import com.example.model.AttendanceStatus
import com.example.model.MilestoneTag
import com.example.model.ProgressLog
import com.example.model.Project
import com.example.model.ProjectStatus
import com.example.model.ShiftLabel
import com.example.model.WorkSchedule
import com.example.model.Worker
import com.example.model.WorkerSpecialty
import com.example.model.WorkerStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

data class FeedbackMessage(
  val text: String,
  val isError: Boolean = false,
)

class ConstructionViewModel(
  private val repository: ConstructionRepository,
  val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Gagal memuat $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Gagal memuat $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val projectsState: StateFlow<UiState<List<Project>>> =
    repository.observeProjects().toUiStateFlow("proyek")

  val workersState: StateFlow<UiState<List<Worker>>> =
    repository.observeWorkers().toUiStateFlow("data tukang")

  val schedulesState: StateFlow<UiState<List<WorkSchedule>>> =
    repository.observeSchedules().toUiStateFlow("jadwal kerja")

  val progressLogsState: StateFlow<UiState<List<ProgressLog>>> =
    repository.observeProgressLogs().toUiStateFlow("log progres")

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _feedback = MutableStateFlow<FeedbackMessage?>(null)
  val feedback: StateFlow<FeedbackMessage?> = _feedback.asStateFlow()

  fun clearFeedback() {
    _feedback.value = null
  }

  fun createProject(
    name: String,
    location: String,
    clientName: String,
    status: ProjectStatus,
    progressPercent: Long,
    targetDate: String,
    notes: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.createProject(
          name = name,
          location = location,
          clientName = clientName,
          status = status,
          progressPercent = progressPercent,
          targetDate = targetDate,
          notes = notes,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value = FeedbackMessage("Proyek \"$name\" berhasil ditambahkan.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menyimpan proyek.", isError = true)
        },
      )
    }
  }

  fun updateProject(
    projectId: String,
    name: String,
    location: String,
    clientName: String,
    status: ProjectStatus,
    progressPercent: Long,
    targetDate: String,
    notes: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.updateProject(
          projectId = projectId,
          name = name,
          location = location,
          clientName = clientName,
          status = status,
          progressPercent = progressPercent,
          targetDate = targetDate,
          notes = notes,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value = FeedbackMessage("Perubahan proyek \"$name\" tersimpan.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal memperbarui proyek.", isError = true)
        },
      )
    }
  }

  fun deleteProject(project: Project) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.deleteProject(project.id)
      _isSubmitting.value = false
      result.fold(
        onSuccess = { _feedback.value = FeedbackMessage("Proyek \"${project.name}\" dihapus.") },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menghapus proyek.", isError = true)
        },
      )
    }
  }

  fun createWorker(
    name: String,
    specialty: WorkerSpecialty,
    phone: String,
    dailyWage: Long,
    workerStatus: WorkerStatus,
    assignedProject: Project?,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.createWorker(
          name = name,
          specialty = specialty,
          phone = phone,
          dailyWage = dailyWage,
          workerStatus = workerStatus,
          assignedProjectId = assignedProject?.id ?: "",
          assignedProjectName = assignedProject?.name ?: "",
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value = FeedbackMessage("Tukang \"$name\" ditambahkan ke tim.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menambahkan tukang.", isError = true)
        },
      )
    }
  }

  fun updateWorker(
    workerId: String,
    name: String,
    specialty: WorkerSpecialty,
    phone: String,
    dailyWage: Long,
    workerStatus: WorkerStatus,
    assignedProject: Project?,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.updateWorker(
          workerId = workerId,
          name = name,
          specialty = specialty,
          phone = phone,
          dailyWage = dailyWage,
          workerStatus = workerStatus,
          assignedProjectId = assignedProject?.id ?: "",
          assignedProjectName = assignedProject?.name ?: "",
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value = FeedbackMessage("Data tukang \"$name\" diperbarui.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal memperbarui data tukang.", isError = true)
        },
      )
    }
  }

  fun updateWorkerQuickStatus(
    worker: Worker,
    nextStatus: WorkerStatus,
    assignedProject: Project? = null,
  ) {
    viewModelScope.launch {
      val projId =
        assignedProject?.id
          ?: if (nextStatus == WorkerStatus.ON_SITE) worker.assignedProjectId else ""
      val projName =
        assignedProject?.name
          ?: if (nextStatus == WorkerStatus.ON_SITE) worker.assignedProjectName else ""
      val result =
        repository.updateWorkerStatus(
          workerId = worker.id,
          workerStatus = nextStatus,
          assignedProjectId = projId,
          assignedProjectName = projName,
        )
      result.fold(
        onSuccess = {
          _feedback.value = FeedbackMessage("${worker.name}: ${nextStatus.labelId}")
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal mengubah status tukang.", isError = true)
        },
      )
    }
  }

  fun deleteWorker(worker: Worker) {
    viewModelScope.launch {
      val result = repository.deleteWorker(worker.id)
      result.fold(
        onSuccess = { _feedback.value = FeedbackMessage("Tukang \"${worker.name}\" dihapus.") },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menghapus tukang.", isError = true)
        },
      )
    }
  }

  fun createSchedule(
    project: Project,
    worker: Worker,
    workDate: String,
    shiftLabel: ShiftLabel,
    taskTitle: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.createSchedule(
          project = project,
          worker = worker,
          workDate = workDate,
          shiftLabel = shiftLabel,
          taskTitle = taskTitle,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value =
            FeedbackMessage("Jadwal ${worker.name} di ${project.name} tersimpan.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menyimpan jadwal.", isError = true)
        },
      )
    }
  }

  fun updateScheduleAttendance(schedule: WorkSchedule, status: AttendanceStatus) {
    viewModelScope.launch {
      val result = repository.updateScheduleAttendance(schedule.id, status)
      result.fold(
        onSuccess = {
          _feedback.value =
            FeedbackMessage("${schedule.workerName} ditandai ${status.labelId}.")
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal memperbarui absensi.", isError = true)
        },
      )
    }
  }

  fun deleteSchedule(schedule: WorkSchedule) {
    viewModelScope.launch {
      val result = repository.deleteSchedule(schedule.id)
      result.fold(
        onSuccess = { _feedback.value = FeedbackMessage("Jadwal kerja dihapus.") },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menghapus jadwal.", isError = true)
        },
      )
    }
  }

  fun logProjectProgress(
    project: Project,
    title: String,
    description: String,
    authorName: String,
    progressAfter: Long,
    workerCount: Long,
    milestoneTag: MilestoneTag,
    markCompletedIf100: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.logProjectProgress(
          project = project,
          title = title,
          description = description,
          authorName = authorName,
          progressAfter = progressAfter,
          workerCount = workerCount,
          milestoneTag = milestoneTag,
          markCompletedIf100 = markCompletedIf100,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _feedback.value =
            FeedbackMessage("Progres ${project.name} diperbarui ke $progressAfter%.")
          onSuccess()
        },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal mencatat progres.", isError = true)
        },
      )
    }
  }

  fun deleteProgressLog(log: ProgressLog) {
    viewModelScope.launch {
      val result = repository.deleteProgressLog(log.id)
      result.fold(
        onSuccess = { _feedback.value = FeedbackMessage("Catatan progres dihapus.") },
        onFailure = { e ->
          _feedback.value =
            FeedbackMessage(e.localizedMessage ?: "Gagal menghapus catatan.", isError = true)
        },
      )
    }
  }

  private companion object {
    const val TAG = "ConstructionVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
