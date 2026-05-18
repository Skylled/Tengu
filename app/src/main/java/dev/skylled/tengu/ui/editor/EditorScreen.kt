package dev.skylled.tengu.ui.editor

import android.widget.EditText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    onBack: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val text by viewModel.text.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Tablets (smallest width >= 600dp) show edit + preview side-by-side; phones
    // toggle between the two.
    val sideBySide = LocalConfiguration.current.screenWidthDp >= 600

    var editText by remember { mutableStateOf<EditText?>(null) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showCommitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    // Auto-commit on pause when the buffer is dirty (save() no-ops otherwise).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.save()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun attemptBack() {
        if (state.dirty) showUnsavedDialog = true else onBack()
    }

    BackHandler(enabled = state.dirty) { showUnsavedDialog = true }

    val showEditPane = sideBySide || state.mode == EditorMode.EDIT

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.fileName + if (state.dirty) " •" else "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = ::attemptBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!sideBySide) {
                        IconButton(onClick = viewModel::toggleMode) {
                            if (state.mode == EditorMode.EDIT) {
                                Icon(Icons.Default.Visibility, contentDescription = "Preview")
                            } else {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                        }
                    }
                    IconButton(
                        onClick = { showCommitDialog = true },
                        enabled = state.dirty && !state.saving,
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (sideBySide) {
                    Row(Modifier.fillMaxSize()) {
                        MarkdownEditText(
                            initialText = remember { viewModel.text.value },
                            onTextChanged = viewModel::onTextChanged,
                            onEditTextCreated = { editText = it },
                            modifier = Modifier.weight(1f),
                        )
                        VerticalDivider()
                        MarkdownPreview(
                            markdown = text,
                            imageBaseDir = viewModel.imageBaseDir,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    when (state.mode) {
                        EditorMode.EDIT -> MarkdownEditText(
                            initialText = remember { viewModel.text.value },
                            onTextChanged = viewModel::onTextChanged,
                            onEditTextCreated = { editText = it },
                            modifier = Modifier.fillMaxSize(),
                        )

                        EditorMode.PREVIEW -> MarkdownPreview(
                            markdown = text,
                            imageBaseDir = viewModel.imageBaseDir,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (showEditPane) {
                EditorToolbar(
                    editText = editText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding(),
                )
            }
        }
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Unsaved changes") },
            text = { Text("You have unsaved changes. Save before leaving?") },
            confirmButton = {
                TextButton(onClick = {
                    showUnsavedDialog = false
                    viewModel.save(onSaved = onBack)
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showUnsavedDialog = false
                        onBack()
                    }) { Text("Discard") }
                    TextButton(onClick = { showUnsavedDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showCommitDialog) {
        CommitDialog(
            message = state.commitMessage,
            onMessageChange = viewModel::onCommitMessageChange,
            onConfirm = {
                showCommitDialog = false
                viewModel.save()
            },
            onDismiss = { showCommitDialog = false },
        )
    }
}

@Composable
private fun CommitDialog(
    message: String,
    onMessageChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save & commit") },
        text = {
            OutlinedTextField(
                value = message,
                onValueChange = onMessageChange,
                label = { Text("Commit message") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = message.isNotBlank()) {
                Text("Commit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
