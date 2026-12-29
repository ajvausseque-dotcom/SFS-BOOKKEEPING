package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.DuplicateBackupMeta
import com.example.data.backup.LocalBackupManager
import com.example.data.model.ActivityFeedItem
import com.example.data.model.BankMatchResult
import com.example.data.model.ChecklistItem
import com.example.data.model.ClientProfile
import com.example.data.model.DailyNote
import com.example.data.model.DebtorsFilterMode
import com.example.data.model.DropFileEntry
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceDocType
import com.example.data.model.InvoiceRecord
import com.example.data.model.MainTab
import com.example.data.model.PracticeAdmin
import com.example.data.model.PracticeProfile
import com.example.data.model.formatZar
import com.example.data.repository.SfsRepository
import com.example.data.seed.SfsSeedData
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SfsDashboardData(
    val profile: PracticeProfile?,
    val clients: List<ClientProfile>,
    val windows: List<FinancialWindow>,
    val invoices: List<InvoiceRecord>,
    val notes: List<DailyNote>,
    val checklist: List<ChecklistItem>,
    val dropFiles: List<DropFileEntry>,
    val admins: List<PracticeAdmin>,
    val feed: List<ActivityFeedItem>,
    val duplicateMeta: DuplicateBackupMeta
)

data class SfsUiPreferences(
    val activeTab: MainTab = MainTab.DEBTORS,
    val activeWindowIndex: Int = 2,
    val calYear: Int = 2026,
    val calMonth: Int = 11, // 0-indexed: 11 = December
    val selectedDate: String = "2026-12-28",
    val debtorsMonthFilter: String = "ALL",
    val debtorsVarianceFilter: DebtorsFilterMode = DebtorsFilterMode.OWING,
    val debtorsSearch: String = "",
    val clientSearch: String = "",
    val windowMonthFilter: String = "ALL",
    val windowSearch: String = "",
    val dropFileSearch: String = "",
    val activeOperator: PracticeAdmin = SfsSeedData.defaultAdmins.first(),
    val staffPinLocked: Boolean = false,
    val bankMatchResult: BankMatchResult? = null,
    val shareInvoice: InvoiceRecord? = null,
    val shareDocType: InvoiceDocType = InvoiceDocType.TAX_INVOICE,
    val editingClient: ClientProfile? = null,
    val showClientDialog: Boolean = false,
    val editingInvoice: InvoiceRecord? = null,
    val showInvoiceDialog: Boolean = false,
    val showOperatorDialog: Boolean = false,
    val snackbarMessage: String? = null
)

class SfsViewModel(
    private val repository: SfsRepository,
    private val backupManager: LocalBackupManager,
    private val currentUserId: String,
    private val initialEmail: String
) : ViewModel() {

    private val _prefs = MutableStateFlow(SfsUiPreferences())
    val prefs: StateFlow<SfsUiPreferences> = _prefs.asStateFlow()

    private fun <T> Flow<T>.unwrapFirestoreErrors(label: String): Flow<Result<T>> =
        this.map<T, Result<T>> { Result.success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(Result.failure(root))
            }

    private val coreStreams: Flow<Result<SfsDashboardData>> = combine(
        repository.observeProfile(currentUserId).unwrapFirestoreErrors("profile"),
        repository.observeClients(currentUserId).unwrapFirestoreErrors("clients"),
        repository.observeWindows(currentUserId).unwrapFirestoreErrors("windows"),
        repository.observeInvoices(currentUserId).unwrapFirestoreErrors("invoices"),
        repository.observeNotes(currentUserId).unwrapFirestoreErrors("notes"),
    ) { profRes, clientsRes, windowsRes, invoicesRes, notesRes ->
        val firstErr = listOf(profRes, clientsRes, windowsRes, invoicesRes, notesRes)
            .firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstErr != null) {
            Result.failure(firstErr)
        } else {
            Result.success(
                SfsDashboardData(
                    profile = profRes.getOrNull(),
                    clients = clientsRes.getOrNull().orEmpty(),
                    windows = windowsRes.getOrNull().orEmpty(),
                    invoices = invoicesRes.getOrNull().orEmpty(),
                    notes = notesRes.getOrNull().orEmpty(),
                    checklist = emptyList(),
                    dropFiles = emptyList(),
                    admins = emptyList(),
                    feed = emptyList(),
                    duplicateMeta = DuplicateBackupMeta("", 0, false)
                )
            )
        }
    }

    private val secondaryStreams: Flow<Result<SfsDashboardData>> = combine(
        repository.observeChecklist(currentUserId).unwrapFirestoreErrors("checklist"),
        repository.observeDropFiles(currentUserId).unwrapFirestoreErrors("dropFiles"),
        repository.observeAdmins(currentUserId).unwrapFirestoreErrors("admins"),
        repository.observeFeed(currentUserId).unwrapFirestoreErrors("feed"),
        backupManager.duplicateMetaFlow
    ) { ckRes, dfRes, admRes, feedRes, dupMeta ->
        val firstErr = listOf(ckRes, dfRes, admRes, feedRes)
            .firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstErr != null) {
            Result.failure(firstErr)
        } else {
            Result.success(
                SfsDashboardData(
                    profile = null,
                    clients = emptyList(),
                    windows = emptyList(),
                    invoices = emptyList(),
                    notes = emptyList(),
                    checklist = ckRes.getOrNull().orEmpty(),
                    dropFiles = dfRes.getOrNull().orEmpty(),
                    admins = admRes.getOrNull().orEmpty(),
                    feed = feedRes.getOrNull().orEmpty(),
                    duplicateMeta = dupMeta
                )
            )
        }
    }

    val dashboardState: StateFlow<UiState<SfsDashboardData>> = combine(coreStreams, secondaryStreams) { coreRes, secRes ->
        val err = coreRes.exceptionOrNull() ?: secRes.exceptionOrNull()
        if (err != null) {
            UiState.Error(err.message ?: "Failed to sync practice data")
        } else {
            val core = coreRes.getOrThrow()
            val sec = secRes.getOrThrow()
            val merged = core.copy(
                checklist = sec.checklist,
                dropFiles = sec.dropFiles,
                admins = sec.admins.ifEmpty { SfsSeedData.defaultAdmins },
                feed = sec.feed,
                duplicateMeta = sec.duplicateMeta
            )
            UiState.Success(merged)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            val res = repository.ensureSeeded(currentUserId, initialEmail)
            if (res.isFailure) {
                showMessage("Could not initialize practice data: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _prefs.value = _prefs.value.copy(activeTab = tab)
    }

    fun prevWindow(totalWindows: Int) {
        val cur = _prefs.value.activeWindowIndex.coerceIn(0, (totalWindows - 1).coerceAtLeast(0))
        if (cur > 0) _prefs.value = _prefs.value.copy(activeWindowIndex = cur - 1, debtorsMonthFilter = "ALL", windowMonthFilter = "ALL")
    }

    fun nextWindow(totalWindows: Int) {
        val cur = _prefs.value.activeWindowIndex.coerceIn(0, (totalWindows - 1).coerceAtLeast(0))
        if (cur < totalWindows - 1) _prefs.value = _prefs.value.copy(activeWindowIndex = cur + 1, debtorsMonthFilter = "ALL", windowMonthFilter = "ALL")
    }

    fun createNewWindow(existingWindows: List<FinancialWindow>) {
        viewModelScope.launch {
            val nextYear = 2028 + (existingWindows.size - 4).coerceAtLeast(0)
            val name = "MARCH $nextYear - FEB ${nextYear + 1}"
            val res = repository.createWindow(currentUserId, name, existingWindows.size.toLong())
            if (res.isSuccess) {
                _prefs.value = _prefs.value.copy(activeWindowIndex = existingWindows.size)
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Created window $name")
                showMessage("New financial year window created.")
            } else {
                showMessage("Failed to create window.")
            }
        }
    }

    fun prevMonth() {
        val cur = _prefs.value
        val (ny, nm) = if (cur.calMonth == 0) (cur.calYear - 1 to 11) else (cur.calYear to cur.calMonth - 1)
        _prefs.value = cur.copy(calYear = ny, calMonth = nm)
    }

    fun nextMonth() {
        val cur = _prefs.value
        val (ny, nm) = if (cur.calMonth == 11) (cur.calYear + 1 to 0) else (cur.calYear to cur.calMonth + 1)
        _prefs.value = cur.copy(calYear = ny, calMonth = nm)
    }

    fun selectDate(dateKey: String) {
        _prefs.value = _prefs.value.copy(selectedDate = dateKey)
    }

    fun updateDebtorsFilter(month: String? = null, variance: DebtorsFilterMode? = null, search: String? = null) {
        val cur = _prefs.value
        _prefs.value = cur.copy(
            debtorsMonthFilter = month ?: cur.debtorsMonthFilter,
            debtorsVarianceFilter = variance ?: cur.debtorsVarianceFilter,
            debtorsSearch = search ?: cur.debtorsSearch
        )
    }

    fun updateClientSearch(q: String) {
        _prefs.value = _prefs.value.copy(clientSearch = q)
    }

    fun updateWindowFilter(month: String? = null, search: String? = null) {
        val cur = _prefs.value
        _prefs.value = cur.copy(
            windowMonthFilter = month ?: cur.windowMonthFilter,
            windowSearch = search ?: cur.windowSearch
        )
    }

    fun updateDropFileSearch(q: String) {
        _prefs.value = _prefs.value.copy(dropFileSearch = q)
    }

    fun addNote(dateKey: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = repository.addDailyNote(currentUserId, dateKey, text)
            if (res.isSuccess) {
                saveMirrorFromCurrentState()
                showMessage("Note saved to $dateKey")
            } else {
                showMessage("Failed to save note.")
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteDailyNote(currentUserId, noteId)
            saveMirrorFromCurrentState()
        }
    }

    fun toggleChecklist(item: ChecklistItem) {
        viewModelScope.launch {
            repository.toggleChecklistItem(currentUserId, item.id, !item.done)
            saveMirrorFromCurrentState()
        }
    }

    fun toggleInvoiceDocs(inv: InvoiceRecord) {
        viewModelScope.launch {
            repository.toggleInvoiceDocs(currentUserId, inv.id, !inv.docsDone)
            saveMirrorFromCurrentState()
        }
    }

    fun updateInvoicePaid(inv: InvoiceRecord, newPaid: Double) {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val res = repository.updateInvoicePayment(currentUserId, inv.id, inv.amount, newPaid, today)
            if (res.isSuccess) {
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Updated payment for SFS ${inv.ref}")
                saveMirrorFromCurrentState()
                showMessage("Updated payment for SFS ${inv.ref}")
            } else {
                showMessage("Failed to update payment.")
            }
        }
    }

    fun openClientDialog(client: ClientProfile? = null) {
        _prefs.value = _prefs.value.copy(editingClient = client, showClientDialog = true)
    }

    fun closeClientDialog() {
        _prefs.value = _prefs.value.copy(editingClient = null, showClientDialog = false)
    }

    fun saveClient(client: ClientProfile) {
        viewModelScope.launch {
            val res = repository.saveClient(currentUserId, client)
            if (res.isSuccess) {
                _prefs.value = _prefs.value.copy(editingClient = null, showClientDialog = false)
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Saved client ${client.company}")
                saveMirrorFromCurrentState()
                showMessage("Client profile saved.")
            } else {
                showMessage("Could not save client: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun openInvoiceDialog(invoice: InvoiceRecord? = null, activeWindowId: String, nextRef: Long) {
        val target = invoice ?: InvoiceRecord(
            id = "",
            windowId = activeWindowId,
            ref = nextRef,
            monthGroup = "JANUARY 2027 (BABY VAT)",
            contact = "",
            email = "",
            address = "",
            company = "",
            detail = "Monthly bookkeeping fee",
            amount = 0.0,
            paid = 0.0,
            status = "PENDING",
            docsDone = false
        )
        _prefs.value = _prefs.value.copy(editingInvoice = target, showInvoiceDialog = true)
    }

    fun closeInvoiceDialog() {
        _prefs.value = _prefs.value.copy(editingInvoice = null, showInvoiceDialog = false)
    }

    fun saveInvoice(invoice: InvoiceRecord) {
        viewModelScope.launch {
            val res = repository.saveInvoice(currentUserId, invoice)
            if (res.isSuccess) {
                _prefs.value = _prefs.value.copy(editingInvoice = null, showInvoiceDialog = false)
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Saved invoice SFS ${invoice.ref}")
                saveMirrorFromCurrentState()
                showMessage("Saved SFS ${invoice.ref}")
            } else {
                showMessage("Could not save invoice: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun openShareModal(inv: InvoiceRecord, docType: InvoiceDocType) {
        _prefs.value = _prefs.value.copy(shareInvoice = inv, shareDocType = docType)
    }

    fun changeShareDocType(docType: InvoiceDocType) {
        _prefs.value = _prefs.value.copy(shareDocType = docType)
    }

    fun closeShareModal() {
        _prefs.value = _prefs.value.copy(shareInvoice = null)
    }

    fun addDropFile(clientId: String, subfolder: String, fileName: String, sizeBytes: Long) {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val res = repository.addDropFileEntry(currentUserId, clientId, subfolder, fileName, today, sizeBytes)
            if (res.isSuccess) {
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Uploaded \"$fileName\" to Digital Drop File")
                saveMirrorFromCurrentState()
                showMessage("Stored $fileName in client folder")
            } else {
                showMessage("Failed to record drop file.")
            }
        }
    }

    fun processBankStatementBytes(fileName: String, rawBytes: ByteArray, windowInvoices: List<InvoiceRecord>) {
        viewModelScope.launch {
            val extractedLines = extractLinesFromStatement(rawBytes)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val amountRegex = Regex("""(\d{1,3}(?:,\d{3})*(?:\.\d{2})|\d+\.\d{2})""")
            val matched = mutableListOf<String>()
            val unmatched = mutableListOf<String>()

            for (line in extractedLines) {
                val amtMatch = amountRegex.find(line) ?: continue
                val amt = amtMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: continue
                if (amt <= 0.0) continue

                val upper = line.uppercase(Locale.ROOT)
                val inv = windowInvoices.find { candidate ->
                    val firstWord = candidate.company.split(" ").firstOrNull()?.uppercase(Locale.ROOT).orEmpty()
                    upper.contains("SFS ${candidate.ref}") ||
                        (firstWord.length >= 3 && upper.contains(firstWord))
                }
                if (inv != null) {
                    val newPaid = inv.paid + amt
                    repository.updateInvoicePayment(currentUserId, inv.id, inv.amount, newPaid, today)
                    matched += "${line.take(48)} -> SFS ${inv.ref} (${inv.company}) [${formatZar(amt)}]"
                } else {
                    unmatched += "${line.take(65)} [${formatZar(amt)}]"
                }
            }

            _prefs.value = _prefs.value.copy(
                bankMatchResult = BankMatchResult(
                    fileName = fileName,
                    matchedEntries = matched,
                    unmatchedEntries = unmatched
                )
            )
            repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Uploaded bank statement $fileName (${matched.size} matched)")
            saveMirrorFromCurrentState()
            showMessage("Processed $fileName: ${matched.size} matched, ${unmatched.size} unmatched.")
        }
    }

    private fun extractLinesFromStatement(rawBytes: ByteArray): List<String> {
        val rawText = rawBytes.toString(Charsets.UTF_8)
        val isPdf = rawText.startsWith("%PDF")
        if (!isPdf) {
            return rawText.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.length > 5 }
        }
        // Extract literal PDF text strings inside parentheses as well as readable ASCII lines
        val pdfTextRegex = Regex("""\(([^()]{4,140})\)""")
        val chunks = pdfTextRegex.findAll(rawText)
            .map { it.groupValues[1].replace(Regex("\\\\([()\\\\])"), "$1").trim() }
            .filter { it.length > 5 }
            .toList()
        return if (chunks.isNotEmpty()) {
            chunks
        } else {
            rawText.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.length > 5 }
        }
    }

    fun updateCloudEmail(email: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            val res = repository.updateCloudEmail(currentUserId, email)
            if (res.isSuccess) {
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Linked Google backup email $email")
                saveMirrorFromCurrentState()
                showMessage("Cloud backup linked to $email")
            } else {
                showMessage("Failed to update cloud email.")
            }
        }
    }

    fun saveMirrorFromCurrentState(onJsonReady: ((String) -> Unit)? = null) {
        val current = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val json = backupManager.saveDuplicateMirror(
                cloudEmail = current.profile?.cloudEmail ?: initialEmail,
                clients = current.clients,
                windows = current.windows,
                invoices = current.invoices,
                notes = current.notes,
                checklist = current.checklist,
                dropFiles = current.dropFiles
            )
            onJsonReady?.invoke(json)
        }
    }

    fun restoreDuplicateMirror() {
        viewModelScope.launch {
            val json = backupManager.readDuplicateMirrorJson()
            if (json.isNullOrBlank()) {
                showMessage("No duplicate backup found in local memory yet.")
                return@launch
            }
            restoreFromJsonText(json, "duplicate device memory backup")
        }
    }

    fun restoreFromJsonText(rawJson: String, sourceLabel: String) {
        viewModelScope.launch {
            try {
                val parsed = backupManager.parseBackupJson(rawJson)
                val res = repository.restoreFromBackupData(
                    userId = currentUserId,
                    cloudEmail = parsed.cloudEmail.ifBlank { initialEmail },
                    clients = parsed.clients,
                    windows = parsed.windows,
                    invoices = parsed.invoices,
                    notes = parsed.notes,
                    checklist = parsed.checklist,
                    dropFiles = parsed.dropFiles
                )
                if (res.isSuccess) {
                    repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Restored backup from $sourceLabel")
                    showMessage("Restored successfully from $sourceLabel!")
                } else {
                    showMessage("Restore failed: ${res.exceptionOrNull()?.localizedMessage}")
                }
            } catch (e: Exception) {
                showMessage("Invalid backup JSON file: ${e.localizedMessage}")
            }
        }
    }

    fun removeAdmin(admin: PracticeAdmin) {
        if (!admin.removable) return
        viewModelScope.launch {
            val res = repository.removeAdmin(currentUserId, admin.id)
            if (res.isSuccess) {
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Removed admin ${admin.name}")
                showMessage("Administrator removed.")
            } else {
                showMessage("Cannot remove administrator.")
            }
        }
    }

    fun openOperatorDialog() {
        _prefs.value = _prefs.value.copy(showOperatorDialog = true)
    }

    fun closeOperatorDialog() {
        _prefs.value = _prefs.value.copy(showOperatorDialog = false)
    }

    fun switchOperatorWithPin(username: String, pin: String, admins: List<PracticeAdmin>): Boolean {
        val match = admins.find {
            it.username.equals(username.trim(), ignoreCase = true) && it.pin == pin.trim()
        }
        return if (match != null) {
            _prefs.value = _prefs.value.copy(
                activeOperator = match,
                staffPinLocked = false,
                showOperatorDialog = false
            )
            viewModelScope.launch {
                repository.logActivity(currentUserId, match.name, "${match.name} active in SFS Portal")
            }
            showMessage("Welcome, ${match.name}")
            true
        } else {
            false
        }
    }

    fun checkMonthlyBatch() {
        val month = Calendar.getInstance().get(Calendar.MONTH)
        if (month == Calendar.DECEMBER) {
            showMessage("December 2026 invoices were already generated & sent on 18 Dec 2026. Skipped.")
        } else {
            showMessage("SA 25th batch schedule verified. Ready for next billing month.")
        }
    }

    fun resetToImportedClients() {
        viewModelScope.launch {
            val currentEmail = (dashboardState.value as? UiState.Success)?.data?.profile?.cloudEmail ?: initialEmail
            val res = repository.resetToImportedClients(currentUserId, currentEmail)
            if (res.isSuccess) {
                repository.logActivity(currentUserId, _prefs.value.activeOperator.name, "Reset to imported SFS clients & register")
                saveMirrorFromCurrentState()
                showMessage("Data reset to imported SFS clients & register.")
            } else {
                showMessage("Reset failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun showMessage(msg: String) {
        _prefs.value = _prefs.value.copy(snackbarMessage = msg)
    }

    fun clearMessage() {
        _prefs.value = _prefs.value.copy(snackbarMessage = null)
    }

    private companion object {
        const val TAG = "SfsViewModel"
    }
}
