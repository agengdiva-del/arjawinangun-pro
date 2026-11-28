package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Worker
import com.example.model.WorkerStatus
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatRupiah
import com.example.ui.components.workerStatusColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkersScreen(
  workers: List<Worker>,
  onAddWorker: () -> Unit,
  onEditWorker: (Worker) -> Unit,
  onQuickStatusChange: (Worker, WorkerStatus) -> Unit,
  onDeleteWorker: (Worker) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf<WorkerStatus?>(null) }
  var workerToDelete by remember { mutableStateOf<Worker?>(null) }

  if (workerToDelete != null) {
    val target = workerToDelete!!
    AlertDialog(
      onDismissRequest = { workerToDelete = null },
      title = { Text("Hapus Data Tukang?") },
      text = { Text("${target.name} akan dihapus dari daftar tim tukang Anda.") },
      confirmButton = {
        Button(onClick = {
          workerToDelete = null
          onDeleteWorker(target)
        }) {
          Text("Hapus")
        }
      },
      dismissButton = {
        TextButton(onClick = { workerToDelete = null }) { Text("Batal") }
      },
    )
  }

  val filteredWorkers = remember(workers, searchQuery, statusFilter) {
    workers.filter { w ->
      val matchesStatus = statusFilter == null || w.statusEnum == statusFilter
      val matchesQuery =
        searchQuery.isBlank() ||
          w.name.contains(searchQuery, ignoreCase = true) ||
          w.specialtyEnum.labelId.contains(searchQuery, ignoreCase = true) ||
          w.assignedProjectName.contains(searchQuery, ignoreCase = true)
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
        placeholder = { Text("Cari nama tukang atau keahlian...") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("worker_search_input"),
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
          label = { Text("Semua (${workers.size})") },
        )
        WorkerStatus.entries.forEach { st ->
          val count = workers.count { it.statusEnum == st }
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = if (statusFilter == st) null else st },
            label = { Text("${st.labelId} ($count)") },
          )
        }
      }
    }

    if (filteredWorkers.isEmpty()) {
      item {
        EmptyIllustrationCard(
          imageRes = R.drawable.img_empty_workers,
          title = if (workers.isEmpty()) "Belum Ada Data Tukang" else "Tukang Tidak Ditemukan",
          subtitle =
            if (workers.isEmpty())
              "Daftarkan mandor, tukang batu, kayu, besi, dan kenek lengkap dengan upah hariannya."
            else "Coba ubah filter status atau kata kunci pencarian.",
          actionLabel = "+ Tambah Tukang Bangunan",
          onAction = onAddWorker,
          actionTag = "empty_workers_add_button",
        )
      }
    } else {
      items(filteredWorkers, key = { it.id }) { worker ->
        val (bg, fg) = workerStatusColors(worker.statusEnum)
        Card(
          modifier = Modifier.fillMaxWidth().testTag("worker_card_${worker.id}"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = worker.specialtyEnum.shortCode,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = worker.name,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${worker.specialtyEnum.labelId} • ${formatRupiah(worker.dailyWage)}/hr",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusPillBadge(
                label = worker.statusEnum.labelId,
                containerColor = bg,
                contentColor = fg,
              )
            }

            if (worker.assignedProjectName.isNotBlank() || worker.phone.isNotBlank()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    if (worker.assignedProjectName.isNotBlank())
                      "Lokasi: ${worker.assignedProjectName}"
                    else "Belum ditugaskan ke proyek",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (worker.phone.isNotBlank()) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.Phone,
                      contentDescription = null,
                      modifier = Modifier.size(13.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = worker.phone,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WorkerStatus.entries.forEach { st ->
                  FilterChip(
                    selected = worker.statusEnum == st,
                    onClick = {
                      if (worker.statusEnum != st) {
                        onQuickStatusChange(worker, st)
                      }
                    },
                    label = { Text(st.labelId, style = MaterialTheme.typography.labelSmall) },
                  )
                }
              }
              Row {
                IconButton(
                  onClick = { onEditWorker(worker) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit tukang",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(
                  onClick = { workerToDelete = worker },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Hapus tukang",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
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
