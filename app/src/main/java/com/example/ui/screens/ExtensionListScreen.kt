package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CompatibilityStatus
import com.example.model.ProviderManifest
import com.example.model.RepositoryRecord
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

private enum class ExtensionFilter(val label: String) {
  ALL("All"),
  ENABLED("Enabled"),
  COMPATIBLE("Compatible"),
  BLOCKED("Blocked / Incompatible"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionListScreen(
  repository: RepositoryRecord?,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onInstallAndEnable: (String) -> Unit,
  onToggleEnabled: (String, Boolean) -> Unit,
  onUninstall: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(ExtensionFilter.ALL) }
  var inspectingProvider by remember { mutableStateOf<ProviderManifest?>(null) }

  val filteredProviders = remember(repository, searchQuery, selectedFilter) {
    val base = repository?.providers.orEmpty()
    val byFilter = when (selectedFilter) {
      ExtensionFilter.ALL -> base
      ExtensionFilter.ENABLED -> base.filter { it.isEnabled }
      ExtensionFilter.COMPATIBLE -> base.filter { it.isPlayableSupported }
      ExtensionFilter.BLOCKED -> base.filter { !it.isPlayableSupported }
    }
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) byFilter
    else byFilter.filter {
      it.name.lowercase().contains(q) ||
        it.description.lowercase().contains(q) ||
        it.categories.any { cat -> cat.lowercase().contains(q) }
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = repository?.name ?: "Extensions",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (repository != null) {
              Text(
                text = "${repository.enabledCount} enabled of ${repository.providers.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("ext_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onRefresh, modifier = Modifier.testTag("ext_refresh_button")) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh repository")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search extensions...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear")
            }
          }
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs)
          .testTag("ext_search_input"),
      )

      LazyRow(
        contentPadding = PaddingValues(horizontal = AppSpacing.md, vertical = AppSpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
      ) {
        items(ExtensionFilter.entries) { filter ->
          FilterChip(
            selected = selectedFilter == filter,
            onClick = { selectedFilter = filter },
            label = { Text(filter.label) },
          )
        }
      }

      if (filteredProviders.isEmpty()) {
        EmptyStateView(
          icon = Icons.Filled.Extension,
          title = "No Extensions Found",
          message = "Try clearing your search or filter, or refresh the repository.",
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(AppSpacing.md),
          verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
          items(filteredProviders, key = { it.id }) { provider ->
            ExtensionRowCard(
              provider = provider,
              onInspect = { inspectingProvider = provider },
              onInstallAndEnable = { onInstallAndEnable(provider.id) },
              onToggleEnabled = { enabled -> onToggleEnabled(provider.id, enabled) },
            )
          }
        }
      }
    }
  }

  inspectingProvider?.let { selected ->
    // Pull latest state from repository if updated
    val latest = repository?.providers?.firstOrNull { it.id == selected.id } ?: selected
    AlertDialog(
      onDismissRequest = { inspectingProvider = null },
      title = { Text(latest.name) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = latest.description.ifBlank { "No description provided." },
            style = MaterialTheme.typography.bodyMedium,
          )
          Spacer(modifier = Modifier.height(4.dp))
          DetailLine("Version", "v${latest.version}")
          DetailLine("API Version", "v${latest.apiVersion}")
          DetailLine("Language", latest.language.uppercase())
          DetailLine("Author", latest.author)
          DetailLine("Status", compatibilityLabel(latest))
          DetailLine("Trust Model", latest.trustLevel.name.replace('_', ' '))
          if (latest.categories.isNotEmpty()) {
            DetailLine("Categories", latest.categories.joinToString(", "))
          }
          if (latest.compatibilityNote.isNotBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = MaterialTheme.shapes.small,
            ) {
              Text(
                text = latest.compatibilityNote,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(AppSpacing.xs),
              )
            }
          }
        }
      },
      confirmButton = {
        if (latest.isPlayableSupported) {
          Button(
            onClick = {
              if (!latest.isInstalled) onInstallAndEnable(latest.id)
              else onToggleEnabled(latest.id, !latest.isEnabled)
            },
          ) {
            Text(
              when {
                !latest.isInstalled -> "Install & Enable"
                latest.isEnabled -> "Disable"
                else -> "Enable"
              }
            )
          }
        }
      },
      dismissButton = {
        Row {
          if (latest.isInstalled) {
            TextButton(
              onClick = {
                onUninstall(latest.id)
                inspectingProvider = null
              },
            ) {
              Text("Uninstall", color = MaterialTheme.colorScheme.error)
            }
          }
          TextButton(onClick = { inspectingProvider = null }) {
            Text("Close")
          }
        }
      },
    )
  }
}

@Composable
private fun ExtensionRowCard(
  provider: ProviderManifest,
  onInspect: () -> Unit,
  onInstallAndEnable: () -> Unit,
  onToggleEnabled: (Boolean) -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onInspect)
      .testTag("extension_card_${provider.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(AppSpacing.md),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = provider.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Spacer(modifier = Modifier.width(6.dp))
          StatusBadge(provider = provider)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "v${provider.version} • ${provider.formattedFileSize} • ${provider.language.uppercase()} • ${provider.author}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (provider.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = provider.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(AppSpacing.sm))

      when {
        !provider.isPlayableSupported -> {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Blocked by compatibility layer",
            tint = StatusWarning,
            modifier = Modifier.size(24.dp),
          )
        }
        !provider.isInstalled -> {
          OutlinedButton(
            onClick = onInstallAndEnable,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("install_ext_${provider.id}"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Install")
          }
        }
        else -> {
          Switch(
            checked = provider.isEnabled,
            onCheckedChange = onToggleEnabled,
            modifier = Modifier.testTag("toggle_ext_${provider.id}"),
          )
        }
      }
    }
  }
}

@Composable
private fun StatusBadge(provider: ProviderManifest) {
  val (label, color) = when {
    !provider.isPlayableSupported -> "Blocked" to StatusError
    provider.isEnabled -> "Enabled" to StatusSuccess
    provider.isInstalled -> "Disabled" to StatusWarning
    else -> "Ready" to MaterialTheme.colorScheme.primary
  }
  Surface(
    color = color.copy(alpha = 0.16f),
    shape = MaterialTheme.shapes.extraSmall,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun DetailLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
    )
  }
}

private fun compatibilityLabel(provider: ProviderManifest): String = when (provider.compatibilityStatus) {
  CompatibilityStatus.COMPATIBLE ->
    if (provider.isEnabled) "Compatible • Enabled" else if (provider.isInstalled) "Compatible • Disabled" else "Compatible • Not Installed"
  CompatibilityStatus.UNSUPPORTED_BINARY_FORMAT -> "Blocked Binary (.cs3/.dex)"
  CompatibilityStatus.UNSUPPORTED_API_VERSION -> "Unsupported API v${provider.apiVersion}"
  CompatibilityStatus.INVALID_MANIFEST -> "Invalid Manifest"
}
