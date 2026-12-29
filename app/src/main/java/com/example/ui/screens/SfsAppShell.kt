package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOutGoogle
import com.example.data.model.MainTab
import com.example.data.model.PracticeAdmin
import com.example.ui.components.MetallicSfsBadge
import com.example.ui.theme.SfsAmber
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRedBg
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate300
import com.example.ui.theme.SfsSlate500
import com.example.ui.viewmodel.SfsDashboardData
import com.example.ui.viewmodel.SfsViewModel
import com.example.ui.viewmodel.UiState

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.DEBTORS -> Icons.Default.Payments
    MainTab.CLIENTS -> Icons.Default.Group
    MainTab.WINDOWS -> Icons.Default.CalendarMonth
    MainTab.DROP_FILE -> Icons.Default.FolderOpen
    MainTab.BANK -> Icons.Default.AccountBalance
    MainTab.REPORTS -> Icons.Default.Assessment
}

@Composable
fun SfsAppShell(
    viewModel: SfsViewModel,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val state by viewModel.dashboardState.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(prefs.snackbarMessage) {
        val msg = prefs.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = SfsNavy,
                        contentColor = Color.White
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = prefs.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.navLabel,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.navLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = SfsRoyalBlue,
                                    unselectedIconColor = SfsSlate300,
                                    unselectedTextColor = SfsSlate300
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    PracticeTopHeader(
                        activeTab = prefs.activeTab,
                        activeOperatorName = prefs.activeOperator.name,
                        overdueCount = (state as? UiState.Success)?.data?.invoices?.count {
                            it.isOverdue4Months
                        } ?: 0,
                        onOperatorClick = { viewModel.openOperatorDialog() }
                    )

                    when (val uiState = state) {
                        UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = SfsNavy)
                                    Spacer(Modifier.height(12.dp))
                                    Text("Syncing SFS Bookkeepers ledger...", style = MaterialTheme.typography.bodyMedium, color = SfsSlate500)
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = SfsRedBg,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, SfsRed.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Sync Error", style = MaterialTheme.typography.titleMedium, color = SfsRed)
                                        Text(uiState.message, style = MaterialTheme.typography.bodySmall, color = SfsNavy)
                                        Button(
                                            onClick = { viewModel.resetToImportedClients() },
                                            colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                                        ) {
                                            Text("Re-sync Practice Data")
                                        }
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data: SfsDashboardData = uiState.data
                            val activeWin = data.windows.getOrNull(prefs.activeWindowIndex)
                            val winInvoices = if (activeWin != null) {
                                data.invoices.filter { it.windowId == activeWin.id }
                            } else data.invoices

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (prefs.activeTab) {
                                    MainTab.DEBTORS -> DebtorsBookScreen(
                                        data = data,
                                        prefs = prefs,
                                        onPrevMonth = { viewModel.prevMonth() },
                                        onNextMonth = { viewModel.nextMonth() },
                                        onSelectDate = { viewModel.selectDate(it) },
                                        onAddNote = { d, txt -> viewModel.addNote(d, txt) },
                                        onDeleteNote = { viewModel.deleteNote(it) },
                                        onToggleChecklist = { viewModel.toggleChecklist(it) },
                                        onFilterChange = { m, v, s -> viewModel.updateDebtorsFilter(m, v, s) },
                                        onToggleDocs = { viewModel.toggleInvoiceDocs(it) },
                                        onOpenReminder = { inv, type -> viewModel.openShareModal(inv, type) }
                                    )

                                    MainTab.CLIENTS -> ClientProfileScreen(
                                        clients = data.clients,
                                        searchQuery = prefs.clientSearch,
                                        onSearchChange = { viewModel.updateClientSearch(it) },
                                        onAddClient = { viewModel.openClientDialog(null) },
                                        onEditClient = { viewModel.openClientDialog(it) }
                                    )

                                    MainTab.WINDOWS -> FinancialWindowsScreen(
                                        windows = data.windows,
                                        activeWindowIndex = prefs.activeWindowIndex.coerceIn(0, (data.windows.size - 1).coerceAtLeast(0)),
                                        invoices = data.invoices,
                                        monthFilter = prefs.windowMonthFilter,
                                        searchQuery = prefs.windowSearch,
                                        onPrevWindow = { viewModel.prevWindow(data.windows.size) },
                                        onNextWindow = { viewModel.nextWindow(data.windows.size) },
                                        onCreateWindow = { viewModel.createNewWindow(data.windows) },
                                        onMonthFilterChange = { viewModel.updateWindowFilter(month = it) },
                                        onSearchChange = { viewModel.updateWindowFilter(search = it) },
                                        onAddInvoice = { wId, ref -> viewModel.openInvoiceDialog(null, wId, ref) },
                                        onEditInvoice = { viewModel.openInvoiceDialog(it, it.windowId, it.ref) },
                                        onUpdatePaid = { inv, paid -> viewModel.updateInvoicePaid(inv, paid) },
                                        onToggleDocs = { viewModel.toggleInvoiceDocs(it) },
                                        onShareInvoice = { inv, type -> viewModel.openShareModal(inv, type) }
                                    )

                                    MainTab.DROP_FILE -> DigitalDropFileScreen(
                                        clients = data.clients,
                                        dropFiles = data.dropFiles,
                                        searchQuery = prefs.dropFileSearch,
                                        onSearchChange = { viewModel.updateDropFileSearch(it) },
                                        onUploadFile = { cid, sub, name, size -> viewModel.addDropFile(cid, sub, name, size) }
                                    )

                                    MainTab.BANK -> BankStatementScreen(
                                        windowInvoices = winInvoices,
                                        matchResult = prefs.bankMatchResult,
                                        onProcessStatement = { fn, bytes, invs -> viewModel.processBankStatementBytes(fn, bytes, invs) }
                                    )

                                    MainTab.REPORTS -> ReportsAndBackupScreen(
                                        data = data,
                                        prefs = prefs,
                                        userEmail = userEmail,
                                        onUpdateCloudEmail = { viewModel.updateCloudEmail(it) },
                                        onBackupNow = { cb -> viewModel.saveMirrorFromCurrentState(cb) },
                                        onRestoreDuplicate = { viewModel.restoreDuplicateMirror() },
                                        onRestoreJson = { json, src -> viewModel.restoreFromJsonText(json, src) },
                                        onRemoveAdmin = { viewModel.removeAdmin(it) },
                                        onOpenOperatorSwitch = { viewModel.openOperatorDialog() },
                                        onCheckBatch = { viewModel.checkMonthlyBatch() },
                                        onResetData = { viewModel.resetToImportedClients() },
                                        onSignOut = {
                                            signOutGoogle(credentialManager, scope)
                                        },
                                        onNotify = { viewModel.showMessage(it) }
                                    )
                                }
                            }

                            if (prefs.showClientDialog) {
                                ClientEditDialog(
                                    initialClient = prefs.editingClient,
                                    onDismiss = { viewModel.closeClientDialog() },
                                    onSave = { viewModel.saveClient(it) }
                                )
                            }

                            if (prefs.showInvoiceDialog && prefs.editingInvoice != null) {
                                InvoiceEditDialog(
                                    initialInvoice = prefs.editingInvoice!!,
                                    onDismiss = { viewModel.closeInvoiceDialog() },
                                    onSave = { viewModel.saveInvoice(it) }
                                )
                            }

                            if (prefs.shareInvoice != null) {
                                ShareInvoiceModal(
                                    invoice = prefs.shareInvoice!!,
                                    docType = prefs.shareDocType,
                                    onDocTypeChange = { viewModel.changeShareDocType(it) },
                                    onDismiss = { viewModel.closeShareModal() },
                                    onActionFeedback = { viewModel.showMessage(it) }
                                )
                            }

                            if (prefs.showOperatorDialog) {
                                OperatorPinDialog(
                                    admins = data.admins,
                                    onDismiss = { viewModel.closeOperatorDialog() },
                                    onVerify = { u, p -> viewModel.switchOperatorWithPin(u, p, data.admins) }
                                )
                            }
                        }
                    }
                }

                if (useRail) {
                    NavigationRail(
                        containerColor = SfsNavy,
                        contentColor = Color.White,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                MetallicSfsBadge(size = 44.dp)
                                Spacer(Modifier.height(4.dp))
                                Text("MENU", style = MaterialTheme.typography.labelSmall, color = SfsSlate300)
                            }
                        }
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = prefs.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.navLabel,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = { Text(tab.navLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = SfsRoyalBlue,
                                    unselectedIconColor = SfsSlate300,
                                    unselectedTextColor = SfsSlate300
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeTopHeader(
    activeTab: MainTab,
    activeOperatorName: String,
    overdueCount: Int,
    onOperatorClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 36.dp, start = 16.dp, end = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MetallicSfsBadge(size = 40.dp)
                    Column {
                        Text(
                            text = activeTab.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = SfsNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "11 DeWaal St, Brackendowns • CK 2015/250759/07",
                            style = MaterialTheme.typography.labelSmall,
                            color = SfsSlate500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SfsSlate100,
                    border = BorderStroke(1.dp, SfsSlate300),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOperatorClick() }
                        .testTag("operator_chip_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Switch operator", tint = SfsNavy, modifier = Modifier.size(14.dp))
                        Text(
                            text = activeOperatorName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = SfsNavy
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SfsAmberBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SfsAmber.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(SfsAmber))
                        Text(
                            text = "Dec 2026 Batch Sent: 18 Dec 2026 (Locked)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SfsAmber
                        )
                    }
                }

                if (overdueCount > 0) {
                    Surface(
                        color = SfsRedBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SfsRed.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "$overdueCount Overdue 4+ Mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = SfsRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OperatorPinDialog(
    admins: List<PracticeAdmin>,
    onDismiss: () -> Unit,
    onVerify: (username: String, pin: String) -> Boolean
) {
    var username by remember { mutableStateOf("Sajida1") }
    var pin by remember { mutableStateOf("1003") }
    var showPin by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Switch Practice Operator", style = MaterialTheme.typography.titleLarge, color = SfsNavy)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter staff username & 4-digit PIN (Sajida1/1003, Andre/3016, Cheydin/2010):",
                    style = MaterialTheme.typography.bodySmall,
                    color = SfsSlate500
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; error = null },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("operator_username_input")
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) { pin = it; error = null } },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("operator_pin_input")
                )
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SfsRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onVerify(username, pin)
                    if (!ok) {
                        error = "Invalid credentials. Try Sajida1/1003, Andre/3016, or Cheydin/2010."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SfsNavy),
                modifier = Modifier.testTag("verify_operator_btn")
            ) {
                Text("Switch Operator")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
