package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class PracticeProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cloudEmail: String = "",
    val activeWindowName: String = "MARCH 2026 - FEB 2027",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val company: String = "",
    val contact: String = "",
    val email: String = "",
    val fee: Double = 0.0,
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FinancialWindow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InvoiceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val windowId: String = "",
    val ref: Long = 0L,
    val monthGroup: String = "",
    val contact: String = "",
    val email: String = "",
    val address: String = "",
    val company: String = "",
    val detail: String = "Monthly bookkeeping fee",
    val amount: Double = 0.0,
    val paid: Double = 0.0,
    val status: String = "PENDING",
    val docsDone: Boolean = false,
    val comments: String = "",
    val paymentDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val balanceOwing: Double
        get() = (amount - paid).coerceAtLeast(0.0)

    val variance: PaymentVariance
        get() = when {
            status == "SUSPENDED" -> PaymentVariance.SUSPENDED
            paid > amount && amount > 0.0 -> PaymentVariance.MORE
            paid >= amount && amount > 0.0 -> PaymentVariance.PAID
            paid > 0.0 && paid < amount -> PaymentVariance.LESS
            else -> PaymentVariance.FAILED
        }

    val isOverdue4Months: Boolean
        get() {
            if (balanceOwing <= 0.0 || status == "SUSPENDED") return false
            val upper = monthGroup.uppercase(Locale.ROOT)
            return OVERDUE_MONTH_MARKERS.any { upper.contains(it) }
        }
}

@Keep
@IgnoreExtraProperties
data class DailyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChecklistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val text: String = "",
    val done: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DropFileEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val subfolder: String = "",
    val fileName: String = "",
    val dateStr: String = "",
    val sizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PracticeAdmin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val username: String = "",
    val pin: String = "",
    val role: String = "",
    val removable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityFeedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val timestampLabel: String = "",
    val actorName: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class PaymentVariance(val label: String) {
    PAID("Paid in Full"),
    MORE("Paid More"),
    LESS("Paid Less"),
    FAILED("Failed to Pay"),
    SUSPENDED("Suspended / N/A")
}

enum class DebtorsFilterMode(val label: String) {
    OWING("Owing Only (Balance > 0)"),
    ALL("All Invoices"),
    FAILED("Failed to Pay"),
    LESS("Paid Less Than Invoiced"),
    MORE("Paid More Than Invoiced"),
    OVERDUE4("4+ Months Overdue Alert")
}

enum class InvoiceDocType(val title: String) {
    TAX_INVOICE("TAX INVOICE"),
    QUOTATION("QUOTATION"),
    PAYMENT_REMINDER("PAYMENT REMINDER")
}

enum class MainTab(val title: String, val navLabel: String) {
    DEBTORS("Debtors Book Dashboard", "Debtors"),
    CLIENTS("Client Profile Book", "Clients"),
    WINDOWS("Financial Year Windows", "Windows"),
    DROP_FILE("Digital Drop File", "Drop File"),
    BANK("Bank Statement Auto-Matcher", "Bank"),
    REPORTS("Reports & Cloud Backup", "Reports")
}

data class BankMatchResult(
    val fileName: String,
    val matchedEntries: List<String>,
    val unmatchedEntries: List<String>
)

private val OVERDUE_MONTH_MARKERS = listOf("MARCH", "APRIL", "MAY", "JUNE", "JULY", "AUGUST")

val DROP_SUBFOLDERS = listOf(
    "Company registration",
    "SARS",
    "Important docs",
    "ID copies",
    "Asset list",
    "Payroll",
    "Submissions",
    "Bank statements",
    "Invoices",
    "Excel cashbook backup"
)

val SA_HOLIDAYS_2026: Map<String, String> = mapOf(
    "2026-01-01" to "New Year's Day",
    "2026-03-21" to "Human Rights Day",
    "2026-04-03" to "Good Friday",
    "2026-04-06" to "Family Day",
    "2026-04-27" to "Freedom Day",
    "2026-05-01" to "Workers' Day",
    "2026-06-16" to "Youth Day",
    "2026-08-09" to "National Women's Day",
    "2026-08-10" to "Public Holiday (Observed)",
    "2026-09-24" to "Heritage Day",
    "2026-12-16" to "Day of Reconciliation",
    "2026-12-18" to "Dec 2026 Invoices Generated & Sent",
    "2026-12-25" to "Christmas Day",
    "2026-12-26" to "Day of Goodwill"
)

fun formatZar(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("ZA").build())
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    return "R ${nf.format(amount)}"
}
