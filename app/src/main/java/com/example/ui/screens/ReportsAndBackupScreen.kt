package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.export.SfsExportHelper
import com.example.data.model.PracticeAdmin
import com.example.data.model.formatZar
import com.example.ui.components.SfsSectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRedBg
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSky
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import com.example.ui.viewmodel.SfsDashboardData
import com.example.ui.viewmodel.SfsUiPreferences

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsAndBackupScreen(
    data: SfsDashboardData,
    prefs: SfsUiPreferences,
    userEmail: String,
    onUpdateCloudEmail: (String) -> Unit,
    onBackupNow: ((String) -> Unit) -> Unit,
    onRestoreDuplicate: () -> Unit,
    onRestoreJson: (String, String) -> Unit,
    onRemoveAdmin: (PracticeAdmin) -> Unit,
    onOpenOperatorSwitch: () -> Unit,
    onCheckBatch: () -> Unit,
    onResetData: () -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val activeWin = data.windows.getOrNull(prefs.activeWindowIndex)
    val winInvoices = remember(data.invoices, activeWin) {
        if (activeWin != null) data.invoices.filter { it.windowId == activeWin.id } else data.invoices
    }
    val byMonth = remember(winInvoices) { winInvoices.groupBy { it.monthGroup } }
    var emailDraft by remember(data.profile?.cloudEmail, userEmail) {
        mutableStateOf(data.profile?.cloudEmail?.ifBlank { userEmail } ?: userEmail)
    }

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader().readText()
            }.orEmpty()
            if (content.isNotBlank()) {
                onRestoreJson(content, "selected JSON file")
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly & Yearly Reports
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SfsSectionHeader(
                        title = "Monthly & Yearly Reports",
                        subtitle = "Official financial & administrative reports are released on the 5th of every month, sectioned by month."
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val file = SfsExportHelper.exportCsvFile(context, "Monthly", winInvoices)
                                SfsExportHelper.shareFile(context, file, "text/csv", "Export Monthly Report CSV")
                                onNotify("Monthly CSV report ready to share/save.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SfsNavy),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("export_monthly_csv_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Monthly CSV", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Monthly Report (CSV)")
                        }

                        Button(
                            onClick = {
                                val file = SfsExportHelper.exportCsvFile(context, "Yearly", data.invoices)
                                SfsExportHelper.shareFile(context, file, "text/csv", "Export Yearly Report CSV")
                                onNotify("Yearly CSV report ready to share/save.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SfsRoyalBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("export_yearly_csv_btn")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Yearly CSV", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Yearly Report (CSV)")
                        }

                        Button(
                            onClick = {
                                val target = emailDraft.trim().ifBlank { userEmail }
                                if (target.isBlank()) {
                                    onNotify("Enter a Google account email first.")
                                } else {
                                    onUpdateCloudEmail(target)
                                    SfsExportHelper.launchGoogleEmailReport(
                                        context = context,
                                        targetEmail = target,
                                        activeWindow = activeWin,
                                        invoices = winInvoices,
                                        clientCount = data.clients.size,
                                        actorName = prefs.activeOperator.name
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SfsSky),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("email_google_report_btn")
                        ) {
                            Icon(Icons.Default.Email, contentDescription = "Email report", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Email Google Report")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        byMonth.forEach { (month, list) ->
                            val invSum = list.sumOf { it.amount }
                            val paidSum = list.sumOf { it.paid }
                            Surface(
                                color = SfsSlate100,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SfsSlate200),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$month (${list.size})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SfsNavy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Inv: ${formatZar(invSum)} • Paid: ${formatZar(paidSum)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SfsEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cloud Backup & Local Memory Mirror
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SfsSectionHeader(
                        title = "Google Cloud Sync & Local Memory Mirror",
                        subtitle = "Live-synced to Firestore for your Google account plus an on-device DataStore duplicate backup."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = emailDraft,
                            onValueChange = { emailDraft = it },
                            label = { Text("Backup / Report Email") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = { onUpdateCloudEmail(emailDraft) },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                        ) {
                            Text("Link")
                        }
                    }

                    Text(
                        text = if (data.profile?.cloudEmail.isNullOrBlank()) "Cloud email: $userEmail"
                        else "Linked to Google Account: ${data.profile?.cloudEmail}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SfsEmerald
                    )

                    Surface(
                        color = SfsSlate100,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SfsSlate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (data.duplicateMeta.hasBackup) {
                                "Duplicate device backup stored (${data.duplicateMeta.savedAtDisplay}) — ${data.duplicateMeta.clientCount} clients."
                            } else {
                                "Duplicate device backup: tap Backup Now to snapshot locally & export JSON."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SfsSlate700,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onBackupNow { json ->
                                    val file = SfsExportHelper.exportJsonBackupFile(context, json, "cloud")
                                    SfsExportHelper.shareFile(context, file, "application/json", "Save SFS Backup JSON")
                                    onNotify("Backup saved locally & ready to export (.json).")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SfsRoyalBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("backup_now_btn")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = "Backup now", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup Now")
                        }

                        OutlinedButton(
                            onClick = onRestoreDuplicate,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SfsAmberBg,
                                contentColor = SfsAmber
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("restore_dup_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = "Restore mirror", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore Mirror")
                        }

                        OutlinedButton(
                            onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("restore_json_btn")
                        ) {
                            Text("Restore (.json)")
                        }
                    }
                }
            }
        }

        // Administrators & Active Operator
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SfsSectionHeader(
                        title = "Administrators & Active Sessions",
                        subtitle = "Active Staff Operator: ${prefs.activeOperator.name}",
                        trailing = {
                            OutlinedButton(
                                onClick = onOpenOperatorSwitch,
                                modifier = Modifier.height(48.dp).testTag("switch_operator_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = "Switch operator", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Switch PIN")
                            }
                        }
                    )

                    data.admins.forEach { admin ->
                        Surface(
                            color = SfsSlate100,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SfsSlate200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(admin.name, style = MaterialTheme.typography.titleSmall, color = SfsNavy)
                                    Text(
                                        text = "User: ${admin.username} • ${admin.role}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SfsSlate500
                                    )
                                }
                                if (admin.removable) {
                                    OutlinedButton(
                                        onClick = { onRemoveAdmin(admin) },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = SfsRedBg,
                                            contentColor = SfsRed
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.PersonRemove, contentDescription = "Remove admin", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remove", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Text(
                                        text = "Main Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SfsEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Feed & Practice Actions
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.History, contentDescription = "Live feed", tint = SfsNavy, modifier = Modifier.size(18.dp))
                        Text("Live Feed Updates & Controls", style = MaterialTheme.typography.titleMedium, color = SfsNavy)
                    }

                    if (data.feed.isEmpty()) {
                        Text("Waiting for live updates...", style = MaterialTheme.typography.bodySmall, color = SfsSlate500)
                    } else {
                        data.feed.take(8).forEach { f ->
                            Text(
                                text = "${f.timestampLabel} • ${f.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SfsSlate700
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckBatch,
                            modifier = Modifier.height(48.dp).testTag("check_batch_btn")
                        ) {
                            Text("Check Monthly Batch (25th)")
                        }
                        OutlinedButton(
                            onClick = onResetData,
                            modifier = Modifier.height(48.dp).testTag("reset_data_btn")
                        ) {
                            Text("Reset to Imported Clients")
                        }
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = SfsRed, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("sign_out_btn")
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }
}
