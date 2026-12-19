package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DataFileItem
import com.example.model.FileCategory
import com.example.ui.components.NeonCard
import com.example.ui.components.SearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.XecutionEmptyState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun FilesScreen(
    files: List<DataFileItem>,
    onBack: () -> Unit,
    onImportFile: (name: String, mimeType: String, sizeLabel: String, category: FileCategory, snippet: String) -> Unit,
    onDeleteFile: (DataFileItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<FileCategory?>(null) }
    var previewFile by remember { mutableStateOf<DataFileItem?>(null) }

    // Zero-permission Android Storage Access Framework document picker
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "imported_file"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val sizeLabel = when {
                sizeBytes >= 1_048_576 -> "${sizeBytes / 1_048_576} MB"
                sizeBytes >= 1024 -> "${sizeBytes / 1024} KB"
                else -> "$sizeBytes B"
            }
            val category = when {
                mime.startsWith("image/") || mime.startsWith("video/") -> FileCategory.MEDIA
                name.endsWith(".json") || name.endsWith(".yaml") || name.endsWith(".yml") -> FileCategory.CONFIG
                name.endsWith(".csv") -> FileCategory.DATASET
                name.endsWith(".log") -> FileCategory.LOG
                else -> FileCategory.REPORT
            }
            val snippet = if (mime.startsWith("text/") || mime.contains("json") || mime.contains("xml")) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(600) }
                }.getOrNull().orEmpty().ifBlank { "Text document indexed via Android Document Picker." }
            } else {
                "Binary asset metadata indexed safely without broad storage permissions."
            }
            onImportFile(name, mime, sizeLabel, category, snippet)
        }
    }

    val filtered = remember(files, query, categoryFilter) {
        files.filter { f ->
            val qMatch = query.isBlank() || f.name.contains(query, true) || f.sourceAgent.contains(query, true)
            val cMatch = categoryFilter == null || FileCategory.safeParse(f.category) == categoryFilter
            qMatch && cMatch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search reports, datasets, configs..."
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All (${files.size})") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FileCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                XecutionEmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "No files indexed",
                    subtitle = "Import datasets, configs, or reports using Android's zero-permission picker.",
                    actionLabel = "Import File",
                    onAction = { docPicker.launch(arrayOf("*/*")) }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { file ->
                        val cat = FileCategory.safeParse(file.category)
                        NeonCard(
                            onClick = { previewFile = file },
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NeonViolet.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = file.name, tint = NeonViolet, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${file.sizeLabel} · ${file.sourceAgent} · ${file.mimeType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(label = cat.label, color = NeonEmerald)
                                IconButton(onClick = { onDeleteFile(file) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete file", tint = NeonCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { docPicker.launch(arrayOf("*/*")) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color(0xFF060910),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("import_file_fab")
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = "Import file")
        }
    }

    if (previewFile != null) {
        val f = previewFile!!
        AlertDialog(
            onDismissRequest = { previewFile = null },
            title = { Text(f.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${f.sizeLabel} · ${f.mimeType} · Source: ${f.sourceAgent}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianVoid)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = f.previewSnippet.ifBlank { "No text preview available." },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewFile = null }) { Text("Close") }
            }
        )
    }
}
