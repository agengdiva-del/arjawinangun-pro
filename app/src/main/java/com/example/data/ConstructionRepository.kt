package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ConstructionRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }
    return uid
  }

  private fun projectsRef(uid: String) =
    db.collection("users").document(uid).collection("projects")

  private fun workersRef(uid: String) =
    db.collection("users").document(uid).collection("workers")

  private fun schedulesRef(uid: String) =
    db.collection("users").document(uid).collection("schedules")

  private fun progressLogsRef(uid: String) =
    db.collection("users").document(uid).collection("progress_logs")

  private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String): Flow<T> = catch { error ->
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, OperationType.LIST, path)
    }
    throw error
  }

  fun observeProjects(): Flow<List<Project>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/projects"
    emitAll(
      projectsRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, path)
    )
  }

  fun observeWorkers(): Flow<List<Worker>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/workers"
    emitAll(
      workersRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Worker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .logFirestoreErrors(uid, path)
    )
  }

  fun observeSchedules(): Flow<List<WorkSchedule>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/schedules"
    emitAll(
      schedulesRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(WorkSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<WorkSchedule> { it.workDate }
                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .logFirestoreErrors(uid, path)
    )
  }

  fun observeProgressLogs(): Flow<List<ProgressLog>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/progress_logs"
    emitAll(
      progressLogsRef(uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ProgressLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, path)
    )
  }

  suspend fun createProject(
    name: String,
    location: String,
    clientName: String,
    status: ProjectStatus,
    progressPercent: Long,
    targetDate: String,
    notes: String,
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(80)
      require(cleanName.isNotEmpty()) { "Nama proyek wajib diisi." }
      val cleanLocation = location.trim().take(120)
      val cleanClient = clientName.trim().take(80)
      val cleanTargetDate = targetDate.trim().take(20)
      val cleanNotes = notes.trim().take(400)
      val clampedProgress = progressPercent.coerceIn(0L, 100L)

      val docRef = projectsRef(uid).document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "name" to cleanName,
          "location" to cleanLocation,
          "clientName" to cleanClient,
          "status" to status.name,
          "progressPercent" to clampedProgress,
          "targetDate" to cleanTargetDate,
          "notes" to cleanNotes,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateProject(
    projectId: String,
    name: String,
    location: String,
    clientName: String,
    status: ProjectStatus,
    progressPercent: Long,
    targetDate: String,
    notes: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
    return try {
      val uid = requireUserId()
      require(projectId.isNotBlank()) { "ID proyek tidak valid." }
      val cleanName = name.trim().take(80)
      require(cleanName.isNotEmpty()) { "Nama proyek wajib diisi." }
      val docRef = projectsRef(uid).document(projectId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "name" to cleanName,
            "location" to location.trim().take(120),
            "clientName" to clientName.trim().take(80),
            "status" to status.name,
            "progressPercent" to progressPercent.coerceIn(0L, 100L),
            "targetDate" to targetDate.trim().take(20),
            "notes" to notes.trim().take(400),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateProjectProgress(
    projectId: String,
    progressPercent: Long,
    status: ProjectStatus,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
    return try {
      val uid = requireUserId()
      require(projectId.isNotBlank()) { "ID proyek tidak valid." }
      val docRef = projectsRef(uid).document(projectId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "progressPercent" to progressPercent.coerceIn(0L, 100L),
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteProject(projectId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
    return try {
      val uid = requireUserId()
      require(projectId.isNotBlank()) { "ID proyek tidak valid." }
      val docRef = projectsRef(uid).document(projectId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createWorker(
    name: String,
    specialty: WorkerSpecialty,
    phone: String,
    dailyWage: Long,
    workerStatus: WorkerStatus,
    assignedProjectId: String = "",
    assignedProjectName: String = "",
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workers"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(60)
      require(cleanName.isNotEmpty()) { "Nama tukang wajib diisi." }
      val clampedWage = dailyWage.coerceIn(0L, 10_000_000L)
      val docRef = workersRef(uid).document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "name" to cleanName,
          "specialty" to specialty.name,
          "phone" to phone.trim().take(25),
          "dailyWage" to clampedWage,
          "workerStatus" to workerStatus.name,
          "assignedProjectId" to assignedProjectId.trim().take(128),
          "assignedProjectName" to assignedProjectName.trim().take(80),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateWorker(
    workerId: String,
    name: String,
    specialty: WorkerSpecialty,
    phone: String,
    dailyWage: Long,
    workerStatus: WorkerStatus,
    assignedProjectId: String,
    assignedProjectName: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workers/$workerId"
    return try {
      val uid = requireUserId()
      require(workerId.isNotBlank()) { "ID tukang tidak valid." }
      val cleanName = name.trim().take(60)
      require(cleanName.isNotEmpty()) { "Nama tukang wajib diisi." }
      val docRef = workersRef(uid).document(workerId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "name" to cleanName,
            "specialty" to specialty.name,
            "phone" to phone.trim().take(25),
            "dailyWage" to dailyWage.coerceIn(0L, 10_000_000L),
            "workerStatus" to workerStatus.name,
            "assignedProjectId" to assignedProjectId.trim().take(128),
            "assignedProjectName" to assignedProjectName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateWorkerStatus(
    workerId: String,
    workerStatus: WorkerStatus,
    assignedProjectId: String,
    assignedProjectName: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workers/$workerId"
    return try {
      val uid = requireUserId()
      require(workerId.isNotBlank()) { "ID tukang tidak valid." }
      val docRef = workersRef(uid).document(workerId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "workerStatus" to workerStatus.name,
            "assignedProjectId" to assignedProjectId.trim().take(128),
            "assignedProjectName" to assignedProjectName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteWorker(workerId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workers/$workerId"
    return try {
      val uid = requireUserId()
      require(workerId.isNotBlank()) { "ID tukang tidak valid." }
      val docRef = workersRef(uid).document(workerId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createSchedule(
    project: Project,
    worker: Worker,
    workDate: String,
    shiftLabel: ShiftLabel,
    taskTitle: String,
    attendanceStatus: AttendanceStatus = AttendanceStatus.SCHEDULED,
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schedules"
    return try {
      val uid = requireUserId()
      require(project.id.isNotBlank()) { "Pilih proyek terlebih dahulu." }
      require(worker.id.isNotBlank()) { "Pilih tukang terlebih dahulu." }
      require(workDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
        "Format tanggal harus YYYY-MM-DD."
      }
      val cleanTask = taskTitle.trim().take(120)
      require(cleanTask.isNotEmpty()) { "Uraian tugas wajib diisi." }

      val docRef = schedulesRef(uid).document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "projectId" to project.id,
          "projectName" to project.name.trim().take(80).ifEmpty { "Proyek" },
          "workerId" to worker.id,
          "workerName" to worker.name.trim().take(60).ifEmpty { "Tukang" },
          "workerSpecialty" to worker.specialtyEnum.name,
          "workDate" to workDate,
          "shiftLabel" to shiftLabel.name,
          "taskTitle" to cleanTask,
          "attendanceStatus" to attendanceStatus.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateScheduleAttendance(
    scheduleId: String,
    attendanceStatus: AttendanceStatus,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schedules/$scheduleId"
    return try {
      val uid = requireUserId()
      require(scheduleId.isNotBlank()) { "ID jadwal tidak valid." }
      val docRef = schedulesRef(uid).document(scheduleId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "attendanceStatus" to attendanceStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteSchedule(scheduleId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/schedules/$scheduleId"
    return try {
      val uid = requireUserId()
      require(scheduleId.isNotBlank()) { "ID jadwal tidak valid." }
      val docRef = schedulesRef(uid).document(scheduleId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun logProjectProgress(
    project: Project,
    title: String,
    description: String,
    authorName: String,
    progressAfter: Long,
    workerCount: Long,
    milestoneTag: MilestoneTag,
    markCompletedIf100: Boolean = false,
  ): Result<String> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/progress_logs"
    return try {
      val uid = requireUserId()
      require(project.id.isNotBlank()) { "Pilih proyek terlebih dahulu." }
      require(project.statusEnum != ProjectStatus.COMPLETED) {
        "Proyek yang sudah selesai tidak dapat diubah lagi."
      }
      val cleanTitle = title.trim().take(100)
      require(cleanTitle.isNotEmpty()) { "Judul progres wajib diisi." }
      val cleanAuthor = authorName.trim().take(60).ifEmpty { "Mandor" }
      val clampedProgress = progressAfter.coerceIn(0L, 100L)
      val clampedWorkers = workerCount.coerceIn(0L, 200L)

      val logRef = progressLogsRef(uid).document()
      val projRef = projectsRef(uid).document(project.id)
      docPath = logRef.path

      val nextStatus =
        if (markCompletedIf100 && clampedProgress >= 100L) {
          ProjectStatus.COMPLETED.name
        } else if (project.statusEnum == ProjectStatus.PLANNING && clampedProgress > 0L) {
          ProjectStatus.ACTIVE.name
        } else {
          project.statusEnum.name
        }

      val batch = db.batch()
      batch.set(
        logRef,
        mapOf(
          "userId" to uid,
          "projectId" to project.id,
          "projectName" to project.name.trim().take(80).ifEmpty { "Proyek" },
          "title" to cleanTitle,
          "description" to description.trim().take(500),
          "authorName" to cleanAuthor,
          "progressAfter" to clampedProgress,
          "workerCount" to clampedWorkers,
          "milestoneTag" to milestoneTag.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        projRef,
        mapOf(
          "progressPercent" to clampedProgress,
          "status" to nextStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(logRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteProgressLog(logId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/progress_logs/$logId"
    return try {
      val uid = requireUserId()
      require(logId.isNotBlank()) { "ID log tidak valid." }
      val docRef = progressLogsRef(uid).document(logId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
