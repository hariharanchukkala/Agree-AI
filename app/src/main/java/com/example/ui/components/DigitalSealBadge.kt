package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DigitalSeal
import com.example.model.RiskSeverity
import com.example.ui.theme.AshokaEmerald
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.RiskCrimson

/**
 * Custom Canvas thumb-impression digital seal rendered with concentric biometric ridge arcs
 * and an official verification ring.
 */
@Composable
fun ThumbImpressionSealGraphic(
  modifier: Modifier = Modifier,
  sealColor: Color = MaterialTheme.colorScheme.secondary,
  ringColor: Color = MaterialTheme.colorScheme.primary,
  size: Dp = 92.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val cx = w / 2f
    val cy = h / 2f
    val outerR = minOf(w, h) * 0.46f

    // Outer double verification seal rings
    drawCircle(
      color = ringColor.copy(alpha = 0.25f),
      radius = outerR,
      style = Stroke(width = 3f),
    )
    drawCircle(
      color = ringColor.copy(alpha = 0.7f),
      radius = outerR * 0.88f,
      style = Stroke(width = 2f),
    )

    // Subtle 12-tick radial verification notches
    for (i in 0 until 12) {
      val angleRad = Math.toRadians(i * 30.0)
      val r1 = outerR * 0.90f
      val r2 = outerR * 0.98f
      drawLine(
        color = ringColor.copy(alpha = 0.45f),
        start = Offset(cx + (r1 * kotlin.math.cos(angleRad)).toFloat(), cy + (r1 * kotlin.math.sin(angleRad)).toFloat()),
        end = Offset(cx + (r2 * kotlin.math.cos(angleRad)).toFloat(), cy + (r2 * kotlin.math.sin(angleRad)).toFloat()),
        strokeWidth = 2f,
        cap = StrokeCap.Round,
      )
    }

    // Concentric thumb-impression biometric ridge arcs
    val ridgeRadii = listOf(0.16f, 0.28f, 0.40f, 0.52f, 0.64f)
    ridgeRadii.forEachIndexed { idx, factor ->
      val rx = outerR * factor * 0.82f
      val ry = outerR * factor * 1.05f
      val topLeft = Offset(cx - rx, cy - ry)
      val arcSize = Size(rx * 2f, ry * 2f)

      drawArc(
        color = sealColor.copy(alpha = 0.9f - idx * 0.08f),
        startAngle = 205f + (idx * 10f),
        sweepAngle = 190f - (idx * 12f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 3.2f, cap = StrokeCap.Round),
      )
      drawArc(
        color = sealColor.copy(alpha = 0.78f - idx * 0.08f),
        startAngle = 35f + (idx * 6f),
        sweepAngle = 140f - (idx * 8f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 3.2f, cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
fun VerifiedDigitalSealCard(
  seal: DigitalSeal,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        ThumbImpressionSealGraphic(size = 84.dp)
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = "Verified Digital Seal",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Verified Digital Seal",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = seal.signerName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Aadhaar XXXX-XXXX-${seal.aadhaarLastFour} · ${seal.sealSerialNumber}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      SealDetailRow("Auth Method", seal.authMethod)
      SealDetailRow("eSign Txn Ref", seal.aadhaarTxnId)
      SealDetailRow("Timestamp", seal.timestampIso)
      SealDetailRow("Device Bound", "${seal.deviceName} (${seal.deviceFingerprintHash})")
      SealDetailRow("Document SHA-256", seal.documentSha256.take(24) + "…")
    }
  }
}

@Composable
private fun SealDetailRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.width(122.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
fun riskAccentColor(severity: RiskSeverity): Color = when (severity) {
  RiskSeverity.HIGH -> RiskCrimson
  RiskSeverity.MISSING -> CautionAmber
  RiskSeverity.MEDIUM -> CautionAmber
  RiskSeverity.SAFE -> AshokaEmerald
}

@Composable
fun RiskSeverityLabel(severity: RiskSeverity, modifier: Modifier = Modifier) {
  val color = riskAccentColor(severity)
  val icon = when (severity) {
    RiskSeverity.HIGH -> Icons.Rounded.ErrorOutline
    RiskSeverity.MISSING, RiskSeverity.MEDIUM -> Icons.Rounded.WarningAmber
    RiskSeverity.SAFE -> Icons.Rounded.CheckCircle
  }
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = severity.label,
      tint = color,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = severity.label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = color,
    )
  }
}

@Composable
fun BiometricReadyBadge(biometricAvailable: Boolean, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .background(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(
        imageVector = Icons.Rounded.Fingerprint,
        contentDescription = null,
        tint = if (biometricAvailable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = if (biometricAvailable) {
          "Phone biometric sensor ready for hardware-bound signing"
        } else {
          "Device PIN / passkey fallback active (enroll fingerprint in Android Settings for biometric lock)"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
