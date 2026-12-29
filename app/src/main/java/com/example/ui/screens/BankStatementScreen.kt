package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BankMatchResult
import com.example.data.model.InvoiceRecord
import com.example.ui.components.SfsSectionHeader
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsEmeraldBg
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700

@Composable
fun BankStatementScreen(
    windowInvoices: List<InvoiceRecord>,
    matchResult: BankMatchResult?,
    onProcessStatement: (fileName: String, rawBytes: ByteArray, invoices: List<InvoiceRecord>) -> Unit
) {
    val context = LocalContext.current
    val statementPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "statement.pdf"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = c.getString(idx) ?: fileName
                }
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            onProcessStatement(fileName, bytes, windowInvoices)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SfsSectionHeader(
                        title = "Bank Statement Upload & Auto-Allocator",
                        subtitle = "Upload a bank statement PDF, TXT, or CSV to match payments by SFS reference, company name, or amount. Unmatched entries remain below for manual checkup."
                    )

                    Button(
                        onClick = {
                            statementPicker.launch(
                                arrayOf("application/pdf", "text/plain", "text/csv", "text/comma-separated-values")
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("upload_bank_statement_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = "Upload bank statement", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Upload Bank Statement (PDF / TXT / CSV)")
                    }

                    if (matchResult != null) {
                        Surface(
                            color = SfsSlate100,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SfsSlate200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AccountBalance, contentDescription = "Summary", tint = SfsNavy, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Processed ${matchResult.fileName}: ${matchResult.matchedEntries.size} matched & allocated, ${matchResult.unmatchedEntries.size} left for manual checkup.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SfsNavy
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            BoxWithConstraints {
                val twoCol = maxWidth >= 720.dp
                if (twoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        MatchBucketCard(
                            title = "Matched & Allocated Payments",
                            emptyText = "No bank statement uploaded yet.",
                            entries = matchResult?.matchedEntries.orEmpty(),
                            isMatched = true,
                            modifier = Modifier.weight(1f)
                        )
                        MatchBucketCard(
                            title = "Unmatched Payments (Manual Checkup)",
                            emptyText = "No unmatched entries.",
                            entries = matchResult?.unmatchedEntries.orEmpty(),
                            isMatched = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MatchBucketCard(
                            title = "Matched & Allocated Payments",
                            emptyText = "No bank statement uploaded yet.",
                            entries = matchResult?.matchedEntries.orEmpty(),
                            isMatched = true
                        )
                        MatchBucketCard(
                            title = "Unmatched Payments (Manual Checkup)",
                            emptyText = "No unmatched entries.",
                            entries = matchResult?.unmatchedEntries.orEmpty(),
                            isMatched = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchBucketCard(
    title: String,
    emptyText: String,
    entries: List<String>,
    isMatched: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isMatched) SfsEmerald else SfsAmber
    val bg = if (isMatched) SfsEmeraldBg else SfsAmberBg

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isMatched) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }

            if (entries.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SfsSlate500
                )
            } else {
                entries.forEach { line ->
                    Surface(
                        color = bg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = SfsSlate700,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
