package dev.skylled.tengu.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.skylled.tengu.git.FileChange
import dev.skylled.tengu.git.RepoStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoStatusSheet(
    state: StatusSheetState,
    onDismiss: () -> Unit,
    onPull: () -> Unit,
    onPush: () -> Unit,
    onDiscardAll: () -> Unit,
    onOpenChange: (path: String) -> Unit,
) {
    var confirmDiscard by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Repository status", style = MaterialTheme.typography.titleLarge)

            when {
                state.loading -> Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    Alignment.Center,
                ) { CircularProgressIndicator() }

                state.error != null -> Text(
                    state.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )

                state.status != null -> StatusBody(
                    status = state.status,
                    onOpenChange = onOpenChange,
                )
            }

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPull,
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                ) { Text("Pull") }
                Button(
                    onClick = onPush,
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                ) { Text("Push") }
            }

            OutlinedButton(
                onClick = { confirmDiscard = true },
                enabled = !state.busy && state.status?.isClean == false,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Discard all changes") }

            if (state.busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp).width(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Working…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard all changes") },
            text = {
                Text(
                    "Discard ALL uncommitted changes in this repository? " +
                        "This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onDiscardAll()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatusBody(
    status: RepoStatus,
    onOpenChange: (path: String) -> Unit,
) {
    Text(
        "Branch: ${status.branch}",
        style = MaterialTheme.typography.bodyLarge,
    )
    Text(
        "${status.ahead} ahead · ${status.behind} behind origin/${status.branch}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (status.isClean) {
        Text(
            "Working tree clean — nothing to commit.",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        Text(
            "${status.changes.size} uncommitted change(s)",
            style = MaterialTheme.typography.titleSmall,
        )
        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
            items(status.changes, key = { it.path }) { change ->
                ChangeRow(change = change, onClick = { onOpenChange(change.path) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ChangeRow(
    change: FileChange,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Text(
                change.type.badge,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
        },
        headlineContent = {
            Text(change.path, style = MaterialTheme.typography.bodyMedium)
        },
    )
}
