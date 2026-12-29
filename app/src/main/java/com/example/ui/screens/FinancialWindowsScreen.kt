package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceDocType
import com.example.data.model.InvoiceRecord
import com.example.data.model.formatZar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsEmeraldBg
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import java.util.Locale

@Composable
fun FinancialWindowsScreen(
    windows: List<FinancialWindow>,
    activeWindowIndex: Int,
    invoices: List<InvoiceRecord>,
    monthFilter: String,
    searchQuery: String,
    onPrevWindow: () -> Unit,
    onNextWindow: () -> Unit,
    onCreateWindow: () -> Unit,
    onMonthFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddInvoice: (String, Long) -> Unit,
    onEditInvoice: (InvoiceRecord) -> Unit,
    onUpdatePaid: (InvoiceRecord, Double) -> Unit,
    onToggleDocs: (InvoiceRecord) -> Unit,
    onShareInvoice: (InvoiceRecord, InvoiceDocType) -> Unit
) {
    val activeWindow = windows.getOrNull(activeWindowIndex)
    val windowId = activeWindow?.id.orEmpty()
    val winInvoices = remember(invoices, windowId) {
        invoices.filter { it.windowId == windowId }
    }
    val nextRef = remember(invoices) {
        (invoices.maxOfOrNull { it.ref } ?: 362L) + 1L
    }
    val monthOptions = remember(winInvoices) {
        listOf("ALL") + winInvoices.map { it.monthGroup }.distinct()
    }
    val filtered = remember(winInvoices, monthFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        winInvoices.filter { inv ->
            val mOk = monthFilter == "ALL" || inv.monthGroup == monthFilter
            val sOk = q.isBlank() ||
                inv.company.lowercase(Locale.ROOT).contains(q) ||
                inv.contact.lowercase(Locale.ROOT).contains(q) ||
                "sfs ${inv.ref}".contains(q)
            mOk && sOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onPrevWindow,
                                enabled = activeWindowIndex > 0,
                                modifier = Modifier.testTag("win_prev_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous financial year")
                            }
                            Surface(
                                color = SfsNavy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = activeWindow?.name ?: "No Window",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                            IconButton(
                                onClick = onNextWindow,
                                enabled = activeWindowIndex < windows.size - 1,
                                modifier = Modifier.testTag("win_next_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next financial year")
                            }
                        }

                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onCreateWindow,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_window_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Window", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Search SFS ref or company...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search invoices") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("win_search_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.height(52.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (monthFilter == "ALL") "All Months" else monthFilter.substringBefore(" ("),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                monthOptions.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(if (m == "ALL") "All Months" else m) },
                                        onClick = {
                                            menuOpen = false
                                            onMonthFilterChange(m)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onAddInvoice(windowId.ifBlank { "WIN_2026" }, nextRef) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_invoice_row_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SfsRoyalBlue)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add invoice", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Invoice (SFS $nextRef)")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "No invoices in this window / filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SfsSlate500,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { inv ->
                WindowInvoiceCard(
                    invoice = inv,
                    onUpdatePaid = { newPaid -> onUpdatePaid(inv, newPaid) },
                    onToggleDocs = { onToggleDocs(inv) },
                    onEdit = { onEditInvoice(inv) },
                    onShare = { onShareInvoice(inv, InvoiceDocType.TAX_INVOICE) }
                )
            }
        }
    }
}

@Composable
private fun WindowInvoiceCard(
    invoice: InvoiceRecord,
    onUpdatePaid: (Double) -> Unit,
    onToggleDocs: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit
) {
    var paidDraft by remember(invoice.id, invoice.paid) {
        mutableStateOf(if (invoice.paid == 0.0) "0" else invoice.paid.toString())
    }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = SfsNavy, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "SFS ${invoice.ref}",
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = invoice.monthGroup,
                        style = MaterialTheme.typography.bodySmall,
                        color = SfsSlate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_invoice_${invoice.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit invoice", tint = SfsNavy)
                }
            }

            Column {
                Text(invoice.company, style = MaterialTheme.typography.titleMedium, color = SfsNavy)
                Text(
                    text = "${invoice.contact}${if (invoice.email.isNotBlank()) " • ${invoice.email}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SfsSlate500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = invoice.detail.ifBlank { "Monthly bookkeeping fee" },
                    style = MaterialTheme.typography.bodySmall,
                    color = SfsSlate700
                )
            }

            HorizontalDivider(color = SfsSlate200)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TOTAL DUE", style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                    Text(
                        text = formatZar(invoice.amount),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SfsNavy
                    )
                }

                OutlinedTextField(
                    value = paidDraft,
                    onValueChange = { paidDraft = it },
                    label = { Text("Paid (ZAR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.width(125.dp),
                    shape = RoundedCornerShape(10.dp)
                )

                IconButton(
                    onClick = { onUpdatePaid(paidDraft.toDoubleOrNull() ?: 0.0) },
                    modifier = Modifier.testTag("save_paid_${invoice.id}")
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save payment amount", tint = SfsEmerald)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("BALANCE", style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                    Text(
                        text = formatZar(invoice.balanceOwing),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (invoice.balanceOwing > 0.0) SfsRed else SfsEmerald
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleDocs,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (invoice.docsDone) SfsEmeraldBg else SfsAmberBg,
                        contentColor = if (invoice.docsDone) SfsEmerald else SfsAmber
                    )
                ) {
                    Text(if (invoice.docsDone) "Docs OK" else "Docs Pending")
                }

                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_invoice_${invoice.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share invoice", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Invoice / Share")
                }
            }
        }
    }
}

@Composable
fun InvoiceEditDialog(
    initialInvoice: InvoiceRecord,
    onDismiss: () -> Unit,
    onSave: (InvoiceRecord) -> Unit
) {
    var refText by remember(initialInvoice) { mutableStateOf(initialInvoice.ref.toString()) }
    var monthGroup by remember(initialInvoice) { mutableStateOf(initialInvoice.monthGroup) }
    var company by remember(initialInvoice) { mutableStateOf(initialInvoice.company) }
    var contact by remember(initialInvoice) { mutableStateOf(initialInvoice.contact) }
    var email by remember(initialInvoice) { mutableStateOf(initialInvoice.email) }
    var detail by remember(initialInvoice) { mutableStateOf(initialInvoice.detail) }
    var amountText by remember(initialInvoice) { mutableStateOf(initialInvoice.amount.toString()) }
    var paidText by remember(initialInvoice) { mutableStateOf(initialInvoice.paid.toString()) }
    var status by remember(initialInvoice) { mutableStateOf(initialInvoice.status) }
    var comments by remember(initialInvoice) { mutableStateOf(initialInvoice.comments) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialInvoice.id.isBlank()) "Create Invoice" else "Edit SFS ${initialInvoice.ref}",
                style = MaterialTheme.typography.titleLarge,
                color = SfsNavy
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it },
                        label = { Text("Ref #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = monthGroup,
                        onValueChange = { monthGroup = it },
                        label = { Text("Month / VAT Group") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f)
                    )
                }
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Entity Legal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Individual / Directors") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Client Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text("Service / Billing Detail") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Total Due (ZAR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it },
                        label = { Text("Paid (ZAR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                var statusMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { statusMenu = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Status: $status")
                    }
                    DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                        listOf("PENDING", "PARTIALLY PAID", "PAID", "SUSPENDED").forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s) },
                                onClick = {
                                    status = s
                                    statusMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comments,
                    onValueChange = { comments = it },
                    label = { Text("Comments / Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val pd = paidText.toDoubleOrNull() ?: 0.0
                    val computedStatus = if (status == "SUSPENDED") "SUSPENDED" else when {
                        pd >= amt && amt > 0.0 -> "PAID"
                        pd > 0.0 -> "PARTIALLY PAID"
                        else -> "PENDING"
                    }
                    onSave(
                        initialInvoice.copy(
                            ref = refText.toLongOrNull() ?: initialInvoice.ref,
                            monthGroup = monthGroup.trim().ifBlank { "JANUARY 2027 (BABY VAT)" },
                            company = company.trim().ifBlank { "CLIENT ENTITY" },
                            contact = contact.trim().ifBlank { "Primary Contact" },
                            email = email.trim(),
                            detail = detail.trim().ifBlank { "Monthly bookkeeping fee" },
                            amount = amt,
                            paid = pd,
                            status = computedStatus,
                            comments = comments.trim()
                        )
                    )
                },
                enabled = company.isNotBlank() && contact.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
            ) {
                Text("Save Invoice")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
