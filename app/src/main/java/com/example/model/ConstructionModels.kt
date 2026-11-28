package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProjectStatus(val labelId: String) {
  PLANNING("Perencanaan"),
  ACTIVE("Berjalan"),
  PAUSED("Ditunda"),
  COMPLETED("Selesai");

  companion object {
    fun fromRaw(raw: String?): ProjectStatus =
      entries.firstOrNull { it.name == raw } ?: ACTIVE
  }
}

enum class WorkerSpecialty(val labelId: String, val shortCode: String) {
  MANDOR("Mandor", "MDR"),
  TUKANG_BATU("Tukang Batu", "BATU"),
  TUKANG_KAYU("Tukang Kayu", "KAYU"),
  TUKANG_BESI("Tukang Besi", "BESI"),
  TUKANG_LISTRIK("Tukang Listrik", "LSTR"),
  TUKANG_CAT("Tukang Cat", "CAT"),
  KENEK("Kenek / Pembantu", "KNK");

  companion object {
    fun fromRaw(raw: String?): WorkerSpecialty =
      entries.firstOrNull { it.name == raw } ?: TUKANG_BATU
  }
}

enum class WorkerStatus(val labelId: String) {
  AVAILABLE("Siaga"),
  ON_SITE("Di Proyek"),
  OFF_DUTY("Libur");

  companion object {
    fun fromRaw(raw: String?): WorkerStatus =
      entries.firstOrNull { it.name == raw } ?: AVAILABLE
  }
}

enum class ShiftLabel(val labelId: String, val timeWindow: String) {
  PAGI_SORE("Full Day", "07:30 - 16:30"),
  LEMBUR("Lembur", "07:30 - 20:00"),
  SETENGAH_HARI("Setengah Hari", "07:30 - 12:00");

  companion object {
    fun fromRaw(raw: String?): ShiftLabel =
      entries.firstOrNull { it.name == raw } ?: PAGI_SORE
  }
}

enum class AttendanceStatus(val labelId: String) {
  SCHEDULED("Terjadwal"),
  HADIR("Hadir"),
  IZIN("Izin"),
  SELESAI("Selesai");

  companion object {
    fun fromRaw(raw: String?): AttendanceStatus =
      entries.firstOrNull { it.name == raw } ?: SCHEDULED
  }
}

enum class MilestoneTag(val labelId: String) {
  PONDASI("Pondasi"),
  STRUKTUR("Struktur"),
  DINDING("Dinding"),
  ATAP("Atap"),
  MEP("Listrik & Pipa"),
  FINISHING("Finishing");

  companion object {
    fun fromRaw(raw: String?): MilestoneTag =
      entries.firstOrNull { it.name == raw } ?: STRUKTUR
  }
}

@Keep
@IgnoreExtraProperties
data class Project(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val location: String = "",
  val clientName: String = "",
  val status: String = ProjectStatus.ACTIVE.name,
  val progressPercent: Long = 0L,
  val targetDate: String = "",
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: ProjectStatus
    get() = ProjectStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Worker(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val specialty: String = WorkerSpecialty.TUKANG_BATU.name,
  val phone: String = "",
  val dailyWage: Long = 150_000L,
  val workerStatus: String = WorkerStatus.AVAILABLE.name,
  val assignedProjectId: String = "",
  val assignedProjectName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val specialtyEnum: WorkerSpecialty
    get() = WorkerSpecialty.fromRaw(specialty)

  val statusEnum: WorkerStatus
    get() = WorkerStatus.fromRaw(workerStatus)
}

@Keep
@IgnoreExtraProperties
data class WorkSchedule(
  @DocumentId val id: String = "",
  val userId: String = "",
  val projectId: String = "",
  val projectName: String = "",
  val workerId: String = "",
  val workerName: String = "",
  val workerSpecialty: String = WorkerSpecialty.TUKANG_BATU.name,
  val workDate: String = "",
  val shiftLabel: String = ShiftLabel.PAGI_SORE.name,
  val taskTitle: String = "",
  val attendanceStatus: String = AttendanceStatus.SCHEDULED.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val specialtyEnum: WorkerSpecialty
    get() = WorkerSpecialty.fromRaw(workerSpecialty)

  val shiftEnum: ShiftLabel
    get() = ShiftLabel.fromRaw(shiftLabel)

  val attendanceEnum: AttendanceStatus
    get() = AttendanceStatus.fromRaw(attendanceStatus)
}

@Keep
@IgnoreExtraProperties
data class ProgressLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val projectId: String = "",
  val projectName: String = "",
  val title: String = "",
  val description: String = "",
  val authorName: String = "",
  val progressAfter: Long = 0L,
  val workerCount: Long = 1L,
  val milestoneTag: String = MilestoneTag.STRUKTUR.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val milestoneEnum: MilestoneTag
    get() = MilestoneTag.fromRaw(milestoneTag)
}
