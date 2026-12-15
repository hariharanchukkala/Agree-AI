package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.AgreementRecord
import com.example.model.AgreementStatus
import com.example.service.SecuritySealService
import com.example.ui.components.BiometricReadyBadge

private enum class VaultFilter(val label: String) {
  ALL("All"),
  SIGNED("Sealed"),
  DRAFTS("Drafts & Reviewed"),
  SCANNED("Scanned"),
}

@Composable
fun VaultScreen(
  agreements: List<AgreementRecord>,
  onOpenAgreement: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val bioCapability = remember { SecuritySealService.checkBiometricCapability(context) }
  var query by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(VaultFilter.ALL) }

  val filtered = remember(agreements, query, selectedFilter) {
    agreements.filter { item ->
      val matchesFilter = when (selectedFilter) {
        VaultFilter.ALL -> true
        VaultFilter.SIGNED -> item.status == AgreementStatus.SIGNED
        VaultFilter.DRAFTS -> item.status != AgreementStatus.SIGNED
        VaultFilter.SCANNED -> item.sourceType == "OCR_SCAN"
      }
      val matchesQuery = query.isBlank() ||
        item.title.contains(query, ignoreCase = true) ||
        item.partyAName.contains(query, ignoreCase = true) ||
        item.partyBName.contains(query, ignoreCase = true) ||
        item.locationCity.contains(query, ignoreCase = true)
      matchesFilter && matchesQuery
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 28.dp),
  ) {
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(
          text = "Offline Agreement Vault",
          style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${agreements.size} saved on this phone · ${agreements.count { it.status == AgreementStatus.SIGNED }} sealed",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
        BiometricReadyBadge(
          biometricAvailable = bioCapability != SecuritySealService.BiometricCapability.NOT_ENROLLED_OR_UNAVAILABLE,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search by title, person, or city") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(VaultFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Surface(
              onClick = { selectedFilter = filter },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
              ),
            ) {
              Text(
                text = filter.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
              )
            }
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Text("No matching agreements", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Try clearing the search query or switching vault filters.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filtered, key = { it.id }) { agreement ->
        AgreementListRow(
          agreement = agreement,
          onClick = { onOpenAgreement(agreement.id) },
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
        )
      }
    }
  }
}
