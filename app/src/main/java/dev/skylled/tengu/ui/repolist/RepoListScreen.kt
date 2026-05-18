package dev.skylled.tengu.ui.repolist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.skylled.tengu.data.local.Repo
import dev.skylled.tengu.git.GitUrl
import dev.skylled.tengu.ui.common.formatLastSync

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoListScreen(
    onAddRepo: () -> Unit,
    onOpenRepo: (repoId: String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: RepoListViewModel = hiltViewModel(),
) {
    val repos by viewModel.repos.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRemoval by remember { mutableStateOf<Repo?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Repositories") },
                actions = {
                    androidx.compose.material3.IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRepo,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add repository") },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (repos.isEmpty()) {
            EmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onAddRepo = onAddRepo,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 88.dp,
                ),
            ) {
                items(repos, key = { it.id }) { repo ->
                    RepoRow(
                        repo = repo,
                        isSyncing = repo.id in syncing,
                        onClick = { onOpenRepo(repo.id) },
                        onSyncNow = { viewModel.syncNow(repo.id) },
                        onRemove = { pendingRemoval = repo },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    pendingRemoval?.let { repo ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove repository") },
            text = {
                Text(
                    "Remove \"${repo.displayName}\"? The local clone and stored " +
                        "token will be deleted. Commits not yet pushed will be lost.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeRepo(repo)
                    pendingRemoval = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RepoRow(
    repo: Repo,
    isSyncing: Boolean,
    onClick: () -> Unit,
    onSyncNow: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        ListItem(
            modifier = Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = { menuOpen = true },
            ),
            headlineContent = { Text(repo.displayName) },
            supportingContent = {
                Text(
                    "${GitUrl.displayHost(repo.remoteUrl)}  ·  " +
                        formatLastSync(repo.lastSyncAt),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = {
                if (isSyncing) {
                    CircularProgressIndicator(Modifier.padding(4.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            },
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Sync now") },
                onClick = {
                    menuOpen = false
                    onSyncNow()
                },
            )
            DropdownMenuItem(
                text = { Text("Remove repository") },
                onClick = {
                    menuOpen = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier,
    onAddRepo: () -> Unit,
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "No repositories yet",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            "Tengu edits markdown notes that live in a git repository. Add a " +
                "repository to clone it into the app and start editing.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        ExtendedFloatingActionButton(
            onClick = onAddRepo,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Add repository") },
        )
    }
}
