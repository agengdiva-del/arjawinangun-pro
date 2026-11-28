package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceStatus
import com.example.model.ProjectStatus
import com.example.model.WorkerStatus
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.OnAlertRedContainer
import com.example.ui.theme.OnSafetyAmberContainer
import com.example.ui.theme.OnSafetyGreenContainer
import com.example.ui.theme.OnSteelTealContainer
import com.example.ui.theme.OnTerracottaContainer
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberContainer
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyGreenContainer
import com.example.ui.theme.SteelTeal
import com.example.ui.theme.SteelTealContainer
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaPrimary
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun formatRupiah(amount: Long): String {
  val formatter = NumberFormat.getIntegerInstance(Locale("id", "ID"))
  return "Rp ${formatter.format(amount)}"
}

fun todayIsoDate(): String = offsetIsoDate(0)

fun offsetIsoDate(daysOffset: Int): String {
  val cal = Calendar.getInstance()
  cal.add(Calendar.DAY_OF_YEAR, daysOffset)
  return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun formatReadableIsoDate(isoDate: String): String {
  if (isoDate.isBlank()) return "-"
  if (isoDate == todayIsoDate()) return "Hari Ini ($isoDate)"
  if (isoDate == offsetIsoDate(1)) return "Besok ($isoDate)"
  return try {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
    if (parsed != null) {
      SimpleDateFormat("EEE, dd MMM yyyy", Locale("id", "ID")).format(parsed)
    } else {
      isoDate
    }
  } catch (_: Exception) {
    isoDate
  }
}

fun formatTimestampShort(timestamp: Timestamp?): String {
  val date = (timestamp ?: Timestamp.now()).toDate()
  return SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(date)
}

@Composable
fun projectStatusColors(status: ProjectStatus): Pair<Color, Color> =
  when (status) {
    ProjectStatus.PLANNING -> SteelTealContainer to OnSteelTealContainer
    ProjectStatus.ACTIVE -> TerracottaContainer to OnTerracottaContainer
    ProjectStatus.PAUSED -> SafetyAmberContainer to OnSafetyAmberContainer
    ProjectStatus.COMPLETED -> SafetyGreenContainer to OnSafetyGreenContainer
  }

@Composable
fun workerStatusColors(status: WorkerStatus): Pair<Color, Color> =
  when (status) {
    WorkerStatus.AVAILABLE -> SteelTealContainer to OnSteelTealContainer
    WorkerStatus.ON_SITE -> SafetyGreenContainer to OnSafetyGreenContainer
    WorkerStatus.OFF_DUTY -> AlertRedContainer to OnAlertRedContainer
  }

@Composable
fun attendanceStatusColors(status: AttendanceStatus): Pair<Color, Color> =
  when (status) {
    AttendanceStatus.SCHEDULED -> SafetyAmberContainer to OnSafetyAmberContainer
    AttendanceStatus.HADIR -> SteelTealContainer to OnSteelTealContainer
    AttendanceStatus.IZIN -> AlertRedContainer to OnAlertRedContainer
    AttendanceStatus.SELESAI -> SafetyGreenContainer to OnSafetyGreenContainer
  }

@Composable
fun StatusPillBadge(
  label: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
    contentColor = contentColor,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun BlueprintProgressRing(
  progressPercent: Int,
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
  strokeWidth: Dp = 6.dp,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  progressColor: Color =
    when {
      progressPercent >= 100 -> SafetyGreen
      progressPercent >= 50 -> TerracottaPrimary
      else -> SteelTeal
    },
) {
  val clamped = progressPercent.coerceIn(0, 100)
  val animatedFraction by
    animateFloatAsState(
      targetValue = clamped / 100f,
      animationSpec = spring(stiffness = 280f),
      label = "progressRing",
    )

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.size(size)) {
      val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = stroke,
      )
      drawArc(
        color = progressColor,
        startAngle = -90f,
        sweepAngle = 360f * animatedFraction,
        useCenter = false,
        style = stroke,
      )
    }
    Text(
      text = "$clamped%",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun MetricTileCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier =
            Modifier.size(30.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun EmptyIllustrationCard(
  @DrawableRes imageRes: Int,
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
  actionTag: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = imageRes),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(14.dp)),
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onAction,
        modifier = Modifier.testTag(actionTag),
        shape = MaterialTheme.shapes.small,
      ) {
        Text(text = actionLabel)
      }
    }
  }
}
