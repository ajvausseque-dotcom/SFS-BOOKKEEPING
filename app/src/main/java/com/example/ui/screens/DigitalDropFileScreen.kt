package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClientProfile
import com.example.data.model.DROP_SUBFOLDERS
import com.example.data.model.DropFileEntry
import com.example.ui.components.SfsSectionHeader
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsRoyalBlueLight
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DigitalDropFileScreen(
    clients: List<ClientProfile>,
    dropFiles: List<DropFileEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onUploadFile: (clientId: String, subfolder: String, fileName: String, sizeBytes: Long) -> Unit
) {
    val context = LocalContext.current
    var pendingClientId by remember { mutableStateOf<String?>(null) }
    var pendingSubfolder by remember { mutableStateOf("Important docs") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val cid = pendingClientId
        if (uri != null && cid != null) {
            var displayName = "document_${System.currentTimeMillis()}"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            onUploadFile(cid, pendingSubfolder, displayName, sizeBytes)
        }
        pendingClientId = null
    }

    val filteredClients = remember(clients, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        clients.filter { c ->
            q.isBlank() ||
                c.company.lowercase(Locale.ROOT).contains(q) ||
                c.contact.lowercase(Locale.ROOT).contains(q)
        }
    }

    val filesByClient = remember(dropFiles) { dropFiles.groupBy { it.clientId } }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SfsSectionHeader(
                    title = "Digital Drop File Window",
                    subtitle = "Auto-generated folders for every client with all 10 compliance subfolders. Tap a subfolder chip before uploading."
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search company / individual folder...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search folders") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dropfile_search_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 310.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filteredClients, key = { it.id }) { client ->
                val clientFiles = filesByClient[client.id].orEmpty()
                var selectedSubfolder by remember(client.id) { mutableStateOf(DROP_SUBFOLDERS.first()) }

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = "Client folder",
                                    tint = SfsRoyalBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = client.company.ifBlank { client.contact },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SfsNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${client.contact} • ${clientFiles.size} file(s) logged",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SfsSlate500
                                    )
                                }
                            }

                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    pendingClientId = client.id
                                    pendingSubfolder = selectedSubfolder
                                    filePicker.launch(arrayOf("*/*"))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("drop_upload_${client.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SfsRoyalBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = "Upload file", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Upload", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DROP_SUBFOLDERS.forEach { sf ->
                                val isSel = sf == selectedSubfolder
                                val countInFolder = clientFiles.count { it.subfolder == sf }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) SfsRoyalBlueLight else SfsSlate100,
                                    border = BorderStroke(1.dp, if (isSel) SfsRoyalBlue else SfsSlate200),
                                    modifier = Modifier.clickable { selectedSubfolder = sf }
                                ) {
                                    Text(
                                        text = if (countInFolder > 0) "$sf ($countInFolder)" else sf,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) SfsNavy else SfsSlate700,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (clientFiles.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                clientFiles.take(3).forEach { entry ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AttachFile,
                                            contentDescription = "File",
                                            tint = SfsSlate500,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${entry.subfolder}: ${entry.fileName} (${entry.dateStr})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SfsSlate700,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
