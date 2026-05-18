package dev.skylled.tengu.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.skylled.tengu.data.files.FileType
import dev.skylled.tengu.data.files.RepoFileNode
import dev.skylled.tengu.ui.common.Paths
import kotlinx.coroutines.launch

private enum class NameDialog { FILE, FOLDER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    onBack: () -> Unit,
    onOpenFolder: (path: String) -> Unit,
    onOpenEditor: (path: String, isNew: Boolean) -> Unit,
    onOpenViewer: (path: String) -> Unit,
    viewModel: BrowserViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val statusSheet by viewModel.statusSheet.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var overflowOpen by remember { mutableStateOf(false) }
    var createSheetOpen by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf<NameDialog?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }
    // Re-list when returning to this screen (e.g. after a save committed a file).
    LaunchedEffect(Unit) { viewModel.loadEntries() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.path.ifEmpty { state.repoName.ifEmpty { "Repo root" } },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { overflowOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(
                            expanded = overflowOpen,
                            onDismissRequest = { overflowOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Sync") },
                                onClick = {
                                    overflowOpen = false
                                    viewModel.sync()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Push") },
                                onClick = {
                                    overflowOpen = false
                                    viewModel.push()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Repository status") },
                                onClick = {
                                    overflowOpen = false
                                    viewModel.openStatusSheet()
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { createSheetOpen = true }) {
                Icon(Icons.Default.Add, contentDescription = "Create")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Breadcrumbs(
                repoName = state.repoName,
                path = state.path,
                onNavigate = onOpenFolder,
            )
            HorizontalDivider()

            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = viewModel::sync,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        CircularProgressIndicator()
                    }

                    state.entries.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text(
                            "This folder is empty.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(state.entries, key = { it.relativePath }) { node ->
                            FileRow(
                                node = node,
                                onClick = {
                                    when {
                                        node.isDirectory -> onOpenFolder(node.relativePath)
                                        node.type == FileType.MARKDOWN ->
                                            onOpenEditor(node.relativePath, false)
                                        else -> onOpenViewer(node.relativePath)
                                    }
                                },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    if (createSheetOpen) {
        ModalBottomSheet(onDismissRequest = { createSheetOpen = false }) {
            ListItem(
                modifier = Modifier.clickable {
                    createSheetOpen = false
                    nameDialog = NameDialog.FILE
                },
                leadingContent = { Icon(Icons.Default.Description, contentDescription = null) },
                headlineContent = { Text("New file") },
            )
            ListItem(
                modifier = Modifier.clickable {
                    createSheetOpen = false
                    nameDialog = NameDialog.FOLDER
                },
                leadingContent = {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                },
                headlineContent = { Text("New folder") },
            )
        }
    }

    nameDialog?.let { dialog ->
        NamePromptDialog(
            title = if (dialog == NameDialog.FILE) "New file" else "New folder",
            label = if (dialog == NameDialog.FILE) "File name" else "Folder name",
            onDismiss = { nameDialog = null },
            onConfirm = { name ->
                nameDialog = null
                when (dialog) {
                    NameDialog.FOLDER -> viewModel.createFolder(name)
                    NameDialog.FILE -> scope.launch {
                        viewModel.newFilePath(name)?.let { onOpenEditor(it, true) }
                    }
                }
            },
        )
    }

    statusSheet?.let { sheet ->
        RepoStatusSheet(
            state = sheet,
            onDismiss = viewModel::closeStatusSheet,
            onPull = viewModel::statusPull,
            onPush = viewModel::statusPush,
            onDiscardAll = viewModel::statusDiscardAll,
            onOpenChange = { path ->
                viewModel.closeStatusSheet()
                onOpenEditor(path, false)
            },
        )
    }
}

@Composable
private fun Breadcrumbs(
    repoName: String,
    path: String,
    onNavigate: (path: String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AssistChip(
            onClick = { onNavigate("") },
            label = { Text(repoName.ifEmpty { "root" }) },
        )
        for ((label, segmentPath) in Paths.breadcrumbs(path)) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            AssistChip(
                onClick = { onNavigate(segmentPath) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun FileRow(
    node: RepoFileNode,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                imageVector = if (node.isDirectory) {
                    Icons.Default.Folder
                } else {
                    Icons.Default.Description
                },
                contentDescription = null,
            )
        },
        headlineContent = { Text(node.name) },
        trailingContent = {
            if (!node.isDirectory) {
                Text(
                    node.type.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

@Composable
private fun NamePromptDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
