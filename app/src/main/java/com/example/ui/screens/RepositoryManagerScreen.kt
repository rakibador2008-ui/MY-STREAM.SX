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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.BuiltInRepoPreset
import com.example.model.ProviderManifest
import com.example.model.RepositoryRecord
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.RepoOperationState
import com.example.viewmodel.RepositoryManagerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoryManagerScreen(
  uiState: RepositoryManagerUiState,
  onBack: (() -> Unit)? = null,
  onSearchQueryChange: (String) -> Unit,
  onAddRepository: (String) -> Unit,
  onRefreshRepository: (String) -> Unit,
  onRefreshAll: () -> Unit,
  onRemoveRepository: (String) -> Unit,
  onOpenRepositoryExtensions: (String) -> Unit,
  onToggleProviderEnabled: (String, Boolean) -> Unit,
  onUninstallProvider: (String) -> Unit,
  onClearOperationState: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var repoUrlInput by remember { mutableStateOf("") }
  var inlineUrlError by remember { mutableStateOf<String?>(null) }
  var pendingDeleteRepo by remember { mutableStateOf<RepositoryRecord?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.operationState) {
    when (val op = uiState.operationState) {
      is RepoOperationState.Success -> {
        snackbarHostState.showSnackbar(op.message)
        onClearOperationState()
      }
      is RepoOperationState.Error -> {
        snackbarHostState.showSnackbar(op.message)
        onClearOperationState()
      }
      else -> Unit
    }
  }

  val knownShortcodes = remember(uiState.builtInPresets) {
    uiState.builtInPresets.map { it.shortcode.lowercase() }.toSet()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "এক্সটেনশনসমূহ • Repos",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("repo_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        actions = {
          if (uiState.repositories.isNotEmpty()) {
            IconButton(
              onClick = onRefreshAll,
              modifier = Modifier.testTag("repo_refresh_all_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "Refresh all repositories")
            }
          }
          IconButton(
            onClick = {
              inlineUrlError = null
              showAddDialog = true
            },
            modifier = Modifier.testTag("repo_add_top_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = "Add repository")
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          inlineUrlError = null
          showAddDialog = true
        },
        modifier = Modifier.testTag("repo_add_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add Repository")
      }
    },
    bottomBar = {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Repos: ${uiState.repositories.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "সক্রিয়: ${uiState.totalEnabledCount} • নিষ্ক্রিয়: ${uiState.totalDisabledCount} • মোট: ${uiState.totalDownloadedCount}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (uiState.operationState is RepoOperationState.Loading) {
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("খুঁজুন... Search repositories or extensions") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs)
          .testTag("repo_search_input"),
      )

      val unaddedPresets = remember(uiState.repositories, uiState.builtInPresets) {
        val addedUrls = uiState.repositories.map { it.url }.toSet()
        uiState.builtInPresets.filter { it.url !in addedUrls }
      }

      val filteredExtensions = remember(uiState.allProviders, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase()
        val list = uiState.allProviders
        if (q.isEmpty()) list
        else list.filter {
          it.name.lowercase().contains(q) ||
            it.description.lowercase().contains(q) ||
            it.categories.any { c -> c.lowercase().contains(q) }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          start = AppSpacing.md,
          end = AppSpacing.md,
          top = AppSpacing.xs,
          bottom = 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
      ) {
        if (uiState.filteredRepositories.isEmpty() && uiState.searchQuery.isBlank()) {
          item {
            EmptyStateView(
              icon = Icons.Filled.Extension,
              title = "No Repositories Added",
              message = "Add a repository by HTTPS URL or short code, or add one of the built-in starter repositories below.",
              primaryActionLabel = "রিপোজিটরি যোগ করুন",
              onPrimaryAction = {
                inlineUrlError = null
                showAddDialog = true
              },
            )
          }
        } else {
          items(uiState.filteredRepositories, key = { it.url }) { repo ->
            RepositoryCard(
              repo = repo,
              onClick = { onOpenRepositoryExtensions(repo.url) },
              onRefresh = { onRefreshRepository(repo.url) },
              onRemove = { pendingDeleteRepo = repo },
            )
          }
        }

        if (unaddedPresets.isNotEmpty()) {
          item {
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
              text = "Available Starter Repositories",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          items(unaddedPresets, key = { it.url }) { preset ->
            PresetRepositoryCard(
              preset = preset,
              onAdd = { onAddRepository(preset.url) },
            )
          }
        }

        if (filteredExtensions.isNotEmpty()) {
          item {
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            Text(
              text = "এক্সটেনশনসমূহ • Extensions (${filteredExtensions.size})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          items(filteredExtensions, key = { "inline_${it.id}" }) { provider ->
            QuickExtensionCard(
              provider = provider,
              onToggleEnabled = { enabled -> onToggleProviderEnabled(provider.id, enabled) },
              onDelete = { onUninstallProvider(provider.id) },
            )
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text("রিপোজিটরি যোগ করুন • Add Repository") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
          Text(
            text = "Enter an HTTPS repository JSON URL or a short code (mystream-demo, 3737, drama-demo).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = repoUrlInput,
            onValueChange = {
              repoUrlInput = it
              inlineUrlError = null
            },
            label = { Text("রিপোজিটরির URL বা শর্টকোড") },
            placeholder = { Text("https://example.com/repo.json or 3737") },
            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
            isError = inlineUrlError != null,
            supportingText = inlineUrlError?.let { err ->
              { Text(text = err, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("add_repo_url_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val trimmed = repoUrlInput.trim()
            val isShortcode = trimmed.lowercase() in knownShortcodes
            val isValidHttps = trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 10 && trimmed.contains(".")
            if (trimmed.isEmpty()) {
              inlineUrlError = "Please enter an HTTPS URL or short code."
            } else if (!isShortcode && !isValidHttps) {
              inlineUrlError = "Enter a valid https:// URL (e.g. https://site.com/repo.json) or short code: mystream-demo, 3737, drama-demo."
            } else {
              onAddRepository(trimmed)
              repoUrlInput = ""
              inlineUrlError = null
              showAddDialog = false
            }
          },
          modifier = Modifier.testTag("confirm_add_repo_button"),
        ) {
          Text("রিপোজিটরি যোগ করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) {
          Text("বাতিল করুন")
        }
      },
    )
  }

  pendingDeleteRepo?.let { repo ->
    AlertDialog(
      onDismissRequest = { pendingDeleteRepo = null },
      title = { Text("Remove Repository?") },
      text = {
        Text("Remove '${repo.name}' and all ${repo.providers.size} extension(s) from this repository?")
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveRepository(repo.url)
            pendingDeleteRepo = null
          },
          modifier = Modifier.testTag("confirm_delete_repo_button"),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteRepo = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun RepositoryCard(
  repo: RepositoryRecord,
  onClick: () -> Unit,
  onRefresh: () -> Unit,
  onRemove: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("repo_card_${repo.name}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
  ) {
    Column(modifier = Modifier.padding(AppSpacing.md)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = repo.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "ডাউনলোড করা হয়েছে: ${repo.installedCount}/${repo.providers.size} • সক্রিয়: ${repo.enabledCount} • v${repo.version}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = "Refresh repository")
        }
        IconButton(
          onClick = onRemove,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Delete, contentDescription = "Remove repository")
        }
        Icon(
          imageVector = Icons.Filled.ChevronRight,
          contentDescription = "Open extensions",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (repo.description.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = repo.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (!repo.lastError.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = repo.lastError,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun QuickExtensionCard(
  provider: ProviderManifest,
  onToggleEnabled: (Boolean) -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("quick_ext_${provider.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(AppSpacing.sm),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = provider.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.extraSmall,
          ) {
            Text(
              text = "v${provider.version} • ${provider.formattedFileSize}",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        if (provider.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = provider.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        val statusText = when {
          !provider.isPlayableSupported -> "Blocked (Binary Safety)" to StatusError
          provider.isEnabled -> "Enabled" to StatusSuccess
          provider.isInstalled -> "Disabled" to StatusWarning
          else -> "Available" to MaterialTheme.colorScheme.primary
        }
        Text(
          text = statusText.first,
          style = MaterialTheme.typography.labelSmall,
          color = statusText.second,
        )
      }

      if (!provider.isPlayableSupported) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Blocked",
          tint = StatusWarning,
          modifier = Modifier.padding(end = 8.dp),
        )
      } else {
        Switch(
          checked = provider.isEnabled,
          onCheckedChange = onToggleEnabled,
        )
        if (provider.isInstalled) {
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = "Remove extension",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PresetRepositoryCard(
  preset: BuiltInRepoPreset,
  onAdd: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(AppSpacing.md),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = preset.title,
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = preset.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Shortcode: ${preset.shortcode}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.width(AppSpacing.sm))
      OutlinedButton(
        onClick = onAdd,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("add_preset_${preset.shortcode}"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Add")
      }
    }
  }
}
