package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChecklistItem
import com.example.data.model.DailyNote
import com.example.data.model.DebtorsFilterMode
import com.example.data.model.InvoiceDocType
import com.example.data.model.InvoiceRecord
import com.example.data.model.PaymentVariance
import com.example.data.model.SA_HOLIDAYS_2026
import com.example.data.model.formatZar
import com.example.ui.components.KpiSummaryCard
import com.example.ui.components.SfsSectionHeader
import com.example.ui.components.VarianceBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsEmeraldBg
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRedBg
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsRoyalBlueLight
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate300
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import com.example.ui.viewmodel.SfsDashboardData
import com.example.ui.viewmodel.SfsUiPreferences
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtorsBookScreen(
    data: SfsDashboardData,
    prefs: SfsUiPreferences,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onToggleChecklist: (ChecklistItem) -> Unit,
    onFilterChange: (String?, DebtorsFilterMode?, String?) -> Unit,
    onToggleDocs: (InvoiceRecord) -> Unit,
    onOpenReminder: (InvoiceRecord, InvoiceDocType) -> Unit
) {
    val activeWin = data.windows.getOrNull(prefs.activeWindowIndex)
    val winInvoices = remember(data.invoices, activeWin) {
        if (activeWin != null) data.invoices.filter { it.windowId == activeWin.id } else data.invoices
    }
    val activeInvs = remember(winInvoices) { winInvoices.filter { it.status != "SUSPENDED" } }
    val totalInvoiced = remember(activeInvs) { activeInvs.sumOf { it.amount } }
    val totalPaid = remember(activeInvs) { activeInvs.sumOf { it.paid } }
    val totalOwing = (totalInvoiced - totalPaid).coerceAtLeast(0.0)
    val overdueCount = remember(activeInvs) { activeInvs.count { it.isOverdue4Months } }
    val missingDocs = remember(activeInvs) { activeInvs.count { !it.docsDone } }
    val owingCount = remember(activeInvs) { activeInvs.count { it.balanceOwing > 0.0 } }

    val monthOptions = remember(winInvoices) {
        listOf("ALL") + winInvoices.map { it.monthGroup }.distinct()
    }

    val filteredRows = remember(
        winInvoices,
        prefs.debtorsMonthFilter,
        prefs.debtorsVarianceFilter,
        prefs.debtorsSearch
    ) {
        val q = prefs.debtorsSearch.trim().lowercase(Locale.ROOT)
        winInvoices.filter { inv ->
            val monthOk = prefs.debtorsMonthFilter == "ALL" || inv.monthGroup == prefs.debtorsMonthFilter
            val varOk = when (prefs.debtorsVarianceFilter) {
                DebtorsFilterMode.OWING -> inv.balanceOwing > 0.0 && inv.status != "SUSPENDED"
                DebtorsFilterMode.ALL -> true
                DebtorsFilterMode.FAILED -> inv.variance == PaymentVariance.FAILED
                DebtorsFilterMode.LESS -> inv.variance == PaymentVariance.LESS
                DebtorsFilterMode.MORE -> inv.variance == PaymentVariance.MORE
                DebtorsFilterMode.OVERDUE4 -> inv.isOverdue4Months
            }
            val searchOk = q.isBlank() ||
                inv.company.lowercase(Locale.ROOT).contains(q) ||
                inv.contact.lowercase(Locale.ROOT).contains(q) ||
                "sfs ${inv.ref}".contains(q)
            monthOk && varOk && searchOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // KPI Grid
        item {
            BoxWithConstraints {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiSummaryCard(
                            label = "Total Outstanding Owing",
                            value = formatZar(totalOwing),
                            subtitle = "$owingCount invoices with balance",
                            accentColor = SfsRed,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            label = "Collected This Window",
                            value = formatZar(totalPaid),
                            subtitle = "of ${formatZar(totalInvoiced)} invoiced",
                            accentColor = SfsEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            label = "4+ Months Overdue",
                            value = overdueCount.toString(),
                            subtitle = "Flagged for follow-up",
                            accentColor = SfsAmber,
                            modifier = Modifier.weight(1f)
                        )
                        KpiSummaryCard(
                            label = "Missing Documents",
                            value = missingDocs.toString(),
                            subtitle = "Pending source docs",
                            accentColor = SfsNavy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiSummaryCard(
                                label = "Outstanding Owing",
                                value = formatZar(totalOwing),
                                subtitle = "$owingCount open invoices",
                                accentColor = SfsRed,
                                modifier = Modifier.weight(1f)
                            )
                            KpiSummaryCard(
                                label = "Collected",
                                value = formatZar(totalPaid),
                                subtitle = "of ${formatZar(totalInvoiced)}",
                                accentColor = SfsEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiSummaryCard(
                                label = "4+ Mo Overdue",
                                value = overdueCount.toString(),
                                subtitle = "Immediate follow-up",
                                accentColor = SfsAmber,
                                modifier = Modifier.weight(1f)
                            )
                            KpiSummaryCard(
                                label = "Missing Docs",
                                value = missingDocs.toString(),
                                subtitle = "Pending source docs",
                                accentColor = SfsNavy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Calendar + Daily Notes + Checklist
        item {
            BoxWithConstraints {
                val twoCol = maxWidth >= 820.dp
                if (twoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CalendarCard(
                            year = prefs.calYear,
                            month = prefs.calMonth,
                            selectedDate = prefs.selectedDate,
                            notes = data.notes,
                            onPrevMonth = onPrevMonth,
                            onNextMonth = onNextMonth,
                            onSelectDate = onSelectDate,
                            modifier = Modifier.weight(1.25f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            DailyNotesCard(
                                selectedDate = prefs.selectedDate,
                                notes = data.notes.filter { it.dateKey == prefs.selectedDate },
                                onAddNote = onAddNote,
                                onDeleteNote = onDeleteNote
                            )
                            ChecklistCard(
                                items = data.checklist,
                                onToggle = onToggleChecklist
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CalendarCard(
                            year = prefs.calYear,
                            month = prefs.calMonth,
                            selectedDate = prefs.selectedDate,
                            notes = data.notes,
                            onPrevMonth = onPrevMonth,
                            onNextMonth = onNextMonth,
                            onSelectDate = onSelectDate
                        )
                        DailyNotesCard(
                            selectedDate = prefs.selectedDate,
                            notes = data.notes.filter { it.dateKey == prefs.selectedDate },
                            onAddNote = onAddNote,
                            onDeleteNote = onDeleteNote
                        )
                        ChecklistCard(
                            items = data.checklist,
                            onToggle = onToggleChecklist
                        )
                    }
                }
            }
        }

        // Debtors Ledger Header & Filters
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SfsSectionHeader(
                        title = "Debtors Owing & Payment Behavior Ledger",
                        subtitle = "Tracks payment variance, document status & one-click statements (${activeWin?.name ?: "All Windows"})"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = prefs.debtorsSearch,
                            onValueChange = { onFilterChange(null, null, it) },
                            placeholder = { Text("Search company / SFS ref...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("debtors_search_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        var monthMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { monthMenuOpen = true },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("debtors_month_filter_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (prefs.debtorsMonthFilter == "ALL") "All Months"
                                    else prefs.debtorsMonthFilter.substringBefore(" ("),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(
                                expanded = monthMenuOpen,
                                onDismissRequest = { monthMenuOpen = false }
                            ) {
                                monthOptions.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(if (m == "ALL") "All Months" else m) },
                                        onClick = {
                                            monthMenuOpen = false
                                            onFilterChange(m, null, null)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DebtorsFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.debtorsVarianceFilter == mode,
                                onClick = { onFilterChange(null, mode, null) },
                                label = { Text(mode.label, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.testTag("filter_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        if (filteredRows.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "No records",
                            tint = SfsSlate500,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No matching debtors records.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SfsSlate500
                        )
                    }
                }
            }
        } else {
            items(filteredRows, key = { it.id }) { inv ->
                DebtorLedgerCard(
                    invoice = inv,
                    onToggleDocs = { onToggleDocs(inv) },
                    onReminderClick = { onOpenReminder(inv, InvoiceDocType.PAYMENT_REMINDER) }
                )
            }
        }
    }
}

@Composable
private fun DebtorLedgerCard(
    invoice: InvoiceRecord,
    onToggleDocs: () -> Unit,
    onReminderClick: () -> Unit
) {
    val overdue = invoice.isOverdue4Months
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (overdue) SfsRedBg.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (overdue) SfsRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = SfsNavy,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "SFS ${invoice.ref}",
                                color = Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (overdue) {
                            Surface(
                                color = SfsRed,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "4+ MO",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        VarianceBadge(variance = invoice.variance)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = invoice.company,
                        style = MaterialTheme.typography.titleMedium,
                        color = SfsNavy
                    )
                    Text(
                        text = "${invoice.contact} • ${invoice.monthGroup}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SfsSlate500
                    )
                }
            }

            HorizontalDivider(color = SfsSlate200)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("INVOICED", style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                    Text(
                        text = formatZar(invoice.amount),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SfsSlate700
                    )
                }
                Column {
                    Text("PAID", style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                    Text(
                        text = formatZar(invoice.paid),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SfsEmerald
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("BALANCE OWING", style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                    Text(
                        text = formatZar(invoice.balanceOwing),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (invoice.balanceOwing > 0.0) SfsRed else SfsSlate700
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleDocs,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_docs_${invoice.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (invoice.docsDone) SfsEmeraldBg else SfsAmberBg,
                        contentColor = if (invoice.docsDone) SfsEmerald else SfsAmber
                    ),
                    border = BorderStroke(1.dp, if (invoice.docsDone) SfsEmerald.copy(alpha = 0.4f) else SfsAmber.copy(alpha = 0.4f))
                ) {
                    Icon(
                        imageVector = if (invoice.docsDone) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = if (invoice.docsDone) "Documents complete" else "Documents pending",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (invoice.docsDone) "Docs OK" else "Docs Pending",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onReminderClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reminder_btn_${invoice.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                ) {
                    Text("Reminder / Stmt", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarCard(
    year: Int,
    month: Int,
    selectedDate: String,
    notes: List<DailyNote>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val cal = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val notedDates = remember(notes) { notes.map { it.dateKey }.toSet() }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Monthly Calendar & SA Batch", style = MaterialTheme.typography.titleMedium, color = SfsNavy)
                    Text("Tap a date for daily notes & reminders", style = MaterialTheme.typography.bodySmall, color = SfsSlate500)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier.testTag("cal_prev_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = "${monthNames[month]} $year",
                        style = MaterialTheme.typography.titleSmall,
                        color = SfsNavy
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("cal_next_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                    Text(
                        text = d.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = SfsSlate500,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            val totalCells = firstDayOfWeek + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - firstDayOfWeek + 1
                            if (dayNum in 1..daysInMonth) {
                                val ds = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                val holiday = SA_HOLIDAYS_2026[ds]
                                val hasNote = notedDates.contains(ds)
                                val isSelected = ds == selectedDate
                                val isDec18 = ds == "2026-12-18"
                                val isBatch25 = dayNum == 25 && month != 11

                                val bgColor = when {
                                    isDec18 -> SfsAmberBg
                                    holiday != null -> SfsRedBg
                                    isBatch25 -> SfsRoyalBlueLight
                                    else -> SfsSlate100.copy(alpha = 0.55f)
                                }
                                val borderColor = when {
                                    isSelected -> SfsNavy
                                    isDec18 -> SfsAmber
                                    holiday != null -> SfsRed.copy(alpha = 0.4f)
                                    isBatch25 -> SfsRoyalBlue
                                    else -> SfsSlate200
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bgColor)
                                        .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
                                        .clickable { onSelectDate(ds) }
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SfsNavy,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                    Row(
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (isDec18) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(SfsAmber))
                                        }
                                        if (holiday != null && !isDec18) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(SfsRed))
                                        }
                                        if (hasNote) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(SfsEmerald))
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.weight(1f).height(48.dp))
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendChip(color = SfsAmber, text = "18 Dec (Sent)")
                LegendChip(color = SfsRoyalBlue, text = "25th Batch")
                LegendChip(color = SfsRed, text = "SA Holiday")
                LegendChip(color = SfsEmerald, text = "Has Note")
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
    }
}

@Composable
private fun DailyNotesCard(
    selectedDate: String,
    notes: List<DailyNote>,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var noteDraft by remember { mutableStateOf("") }
    val holiday = SA_HOLIDAYS_2026[selectedDate]

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daily Notes & Reminders", style = MaterialTheme.typography.titleMedium, color = SfsNavy)
                Surface(color = SfsSlate100, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = selectedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = SfsNavy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("Add reminder or follow-up note...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("daily_note_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        if (noteDraft.isNotBlank()) {
                            onAddNote(selectedDate, noteDraft)
                            noteDraft = ""
                        }
                    },
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("add_note_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add note", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }

            if (holiday != null) {
                Surface(
                    color = SfsAmberBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SfsAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Event, contentDescription = "Holiday", tint = SfsAmber, modifier = Modifier.size(18.dp))
                        Text(holiday, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SfsAmber)
                    }
                }
            }

            if (notes.isEmpty() && holiday == null) {
                Text(
                    text = "No notes or reminders for this date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SfsSlate500
                )
            } else {
                notes.forEach { note ->
                    Surface(
                        color = SfsSlate100,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SfsSlate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = note.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = SfsSlate700,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteNote(note.id) },
                                modifier = Modifier.testTag("delete_note_${note.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete note",
                                    tint = SfsRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistCard(
    items: List<ChecklistItem>,
    onToggle: (ChecklistItem) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SfsSectionHeader(
                title = "Checklist Confirmations",
                subtitle = "Monthly Debtors Book & compliance controls"
            )
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SfsSlate200),
                    color = if (item.done) SfsSlate100.copy(alpha = 0.7f) else Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.done,
                            onCheckedChange = { onToggle(item) },
                            colors = CheckboxDefaults.colors(checkedColor = SfsNavy)
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.done) SfsSlate500 else SfsSlate700,
                            fontWeight = if (item.done) FontWeight.Normal else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
