package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.ActivityFeedItem
import com.example.data.model.ChecklistItem
import com.example.data.model.ClientProfile
import com.example.data.model.DailyNote
import com.example.data.model.DropFileEntry
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceRecord
import com.example.data.model.PracticeAdmin
import com.example.data.model.PracticeProfile
import com.example.data.seed.SfsSeedData
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SfsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<PracticeProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PracticeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeClients(userId: String): Flow<List<ClientProfile>> =
        observeCollection(userId, "clients", ClientProfile::class.java)

    fun observeWindows(userId: String): Flow<List<FinancialWindow>> =
        observeCollection(userId, "windows", FinancialWindow::class.java)
            .map { list -> list.sortedBy { it.sortOrder } }

    fun observeInvoices(userId: String): Flow<List<InvoiceRecord>> =
        observeCollection(userId, "invoices", InvoiceRecord::class.java)
            .map { list -> list.sortedBy { it.ref } }

    fun observeNotes(userId: String): Flow<List<DailyNote>> =
        observeCollection(userId, "dailyNotes", DailyNote::class.java)

    fun observeChecklist(userId: String): Flow<List<ChecklistItem>> =
        observeCollection(userId, "checklistItems", ChecklistItem::class.java)
            .map { list -> list.sortedBy { it.sortOrder } }

    fun observeDropFiles(userId: String): Flow<List<DropFileEntry>> =
        observeCollection(userId, "dropFiles", DropFileEntry::class.java)

    fun observeAdmins(userId: String): Flow<List<PracticeAdmin>> =
        observeCollection(userId, "practiceAdmins", PracticeAdmin::class.java)

    fun observeFeed(userId: String): Flow<List<ActivityFeedItem>> =
        observeCollection(userId, "activityFeed", ActivityFeedItem::class.java)
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(30) }

    suspend fun ensureSeeded(userId: String, defaultEmail: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val profileSnap = userDoc(uid).get().await()
            val alreadySeeded = profileSnap.exists() && (profileSnap.getBoolean("seeded") == true)
            if (!alreadySeeded) {
                seedBatchInternal(uid, defaultEmail, clearExisting = false)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetToImportedClients(userId: String, cloudEmail: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            seedBatchInternal(uid, cloudEmail, clearExisting = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedBatchInternal(uid: String, cloudEmail: String, clearExisting: Boolean) {
        if (clearExisting) {
            val collections = listOf("clients", "windows", "invoices", "dailyNotes", "checklistItems")
            for (col in collections) {
                val snaps = userDoc(uid).collection(col).get().await()
                if (!snaps.isEmpty) {
                    snaps.documents.chunked(400).forEach { chunk ->
                        val delBatch = db.batch()
                        chunk.forEach { delBatch.delete(it.reference) }
                        delBatch.commit().await()
                    }
                }
            }
        }

        val batch = db.batch()
        val existingProfile = userDoc(uid).get().await()
        if (existingProfile.exists()) {
            batch.update(
                userDoc(uid),
                mapOf(
                    "cloudEmail" to cloudEmail.take(200),
                    "activeWindowName" to "MARCH 2026 - FEB 2027",
                    "seeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                userDoc(uid),
                mapOf(
                    "userId" to uid,
                    "cloudEmail" to cloudEmail.take(200),
                    "activeWindowName" to "MARCH 2026 - FEB 2027",
                    "seeded" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        SfsSeedData.defaultClients.forEach { client ->
            batch.set(
                userDoc(uid).collection("clients").document(client.id),
                clientCreateMap(uid, client)
            )
        }
        SfsSeedData.defaultWindows.forEach { win ->
            batch.set(
                userDoc(uid).collection("windows").document(win.id),
                mapOf(
                    "userId" to uid,
                    "name" to win.name.take(80),
                    "sortOrder" to win.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        SfsSeedData.defaultInvoices.forEach { inv ->
            batch.set(
                userDoc(uid).collection("invoices").document(inv.id),
                invoiceCreateMap(uid, inv)
            )
        }
        SfsSeedData.defaultNotes.forEach { note ->
            batch.set(
                userDoc(uid).collection("dailyNotes").document(note.id),
                mapOf(
                    "userId" to uid,
                    "dateKey" to note.dateKey,
                    "text" to note.text.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        SfsSeedData.defaultChecklist.forEach { item ->
            batch.set(
                userDoc(uid).collection("checklistItems").document(item.id),
                mapOf(
                    "userId" to uid,
                    "text" to item.text.take(240),
                    "done" to item.done,
                    "sortOrder" to item.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        SfsSeedData.defaultAdmins.forEach { adm ->
            batch.set(
                userDoc(uid).collection("practiceAdmins").document(adm.id),
                mapOf(
                    "userId" to uid,
                    "name" to adm.name.take(120),
                    "username" to adm.username.take(60),
                    "pin" to adm.pin.take(8),
                    "role" to adm.role.take(80),
                    "removable" to adm.removable,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun updateCloudEmail(userId: String, email: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            userDoc(uid).update(
                mapOf(
                    "cloudEmail" to email.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClient(userId: String, client: ClientProfile): Result<Unit> {
        val isNew = client.id.isBlank()
        val docId = if (isNew) "C_${UUID.randomUUID().toString().take(12)}" else client.id
        val path = "users/$userId/clients/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(client.company.isNotBlank() && client.contact.isNotBlank()) {
                "Company and contact name are required."
            }
            val docRef = userDoc(uid).collection("clients").document(docId)
            if (isNew) {
                docRef.set(clientCreateMap(uid, client)).await()
            } else {
                docRef.update(
                    mapOf(
                        "company" to client.company.trim().take(160),
                        "contact" to client.contact.trim().take(160),
                        "email" to client.email.trim().take(240),
                        "fee" to client.fee.coerceIn(0.0, 10000000.0),
                        "address" to client.address.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createWindow(userId: String, name: String, sortOrder: Long): Result<String> {
        val docId = "WIN_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/windows/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(name.isNotBlank()) { "Window name cannot be empty" }
            userDoc(uid).collection("windows").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(80),
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveInvoice(userId: String, invoice: InvoiceRecord): Result<Unit> {
        val isNew = invoice.id.isBlank()
        val docId = if (isNew) "INV_${UUID.randomUUID().toString().take(12)}" else invoice.id
        val path = "users/$userId/invoices/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(invoice.company.isNotBlank() && invoice.contact.isNotBlank()) {
                "Company and contact are required."
            }
            val docRef = userDoc(uid).collection("invoices").document(docId)
            if (isNew) {
                docRef.set(invoiceCreateMap(uid, invoice)).await()
            } else {
                docRef.update(
                    mapOf(
                        "windowId" to invoice.windowId.take(128),
                        "ref" to invoice.ref.coerceIn(1L, 1000000L),
                        "monthGroup" to invoice.monthGroup.trim().take(100),
                        "contact" to invoice.contact.trim().take(160),
                        "email" to invoice.email.trim().take(240),
                        "address" to invoice.address.trim().take(240),
                        "company" to invoice.company.trim().take(160),
                        "detail" to invoice.detail.trim().take(240),
                        "amount" to invoice.amount.coerceIn(0.0, 100000000.0),
                        "paid" to invoice.paid.coerceIn(0.0, 100000000.0),
                        "status" to sanitizeStatus(invoice.status),
                        "docsDone" to invoice.docsDone,
                        "comments" to invoice.comments.trim().take(500),
                        "paymentDate" to invoice.paymentDate.trim().take(32),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvoicePayment(
        userId: String,
        invoiceId: String,
        amountDue: Double,
        newPaid: Double,
        paymentDate: String
    ): Result<Unit> {
        val path = "users/$userId/invoices/$invoiceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(invoiceId.isNotBlank()) { "Invoice ID required" }
            val safePaid = newPaid.coerceIn(0.0, 100000000.0)
            val newStatus = when {
                safePaid >= amountDue && amountDue > 0.0 -> "PAID"
                safePaid > 0.0 -> "PARTIALLY PAID"
                else -> "PENDING"
            }
            userDoc(uid).collection("invoices").document(invoiceId).update(
                mapOf(
                    "paid" to safePaid,
                    "status" to newStatus,
                    "paymentDate" to paymentDate.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleInvoiceDocs(userId: String, invoiceId: String, docsDone: Boolean): Result<Unit> {
        val path = "users/$userId/invoices/$invoiceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            userDoc(uid).collection("invoices").document(invoiceId).update(
                mapOf(
                    "docsDone" to docsDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDailyNote(userId: String, dateKey: String, text: String): Result<Unit> {
        val docId = "NOTE_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/dailyNotes/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date key" }
            require(text.isNotBlank()) { "Note text cannot be blank" }
            userDoc(uid).collection("dailyNotes").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "text" to text.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyNote(userId: String, noteId: String): Result<Unit> {
        val path = "users/$userId/dailyNotes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            userDoc(uid).collection("dailyNotes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChecklistItem(userId: String, itemId: String, done: Boolean): Result<Unit> {
        val path = "users/$userId/checklistItems/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            userDoc(uid).collection("checklistItems").document(itemId).update(
                mapOf(
                    "done" to done,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDropFileEntry(
        userId: String,
        clientId: String,
        subfolder: String,
        fileName: String,
        dateStr: String,
        sizeBytes: Long
    ): Result<Unit> {
        val docId = "DF_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/dropFiles/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(clientId.isNotBlank() && subfolder.isNotBlank() && fileName.isNotBlank()) {
                "Missing drop file details"
            }
            userDoc(uid).collection("dropFiles").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "clientId" to clientId.take(128),
                    "subfolder" to subfolder.take(80),
                    "fileName" to fileName.trim().take(200),
                    "dateStr" to dateStr.take(32),
                    "sizeBytes" to sizeBytes.coerceIn(0L, 1000000000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(userId: String, adminId: String): Result<Unit> {
        val path = "users/$userId/practiceAdmins/$adminId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            userDoc(uid).collection("practiceAdmins").document(adminId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logActivity(userId: String, actorName: String, message: String): Result<Unit> {
        val docId = "FD_${UUID.randomUUID().toString().take(12)}"
        val path = "users/$userId/activityFeed/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val ts = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            userDoc(uid).collection("activityFeed").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "timestampLabel" to ts,
                    "actorName" to actorName.ifBlank { "System" }.take(120),
                    "message" to message.ifBlank { "Activity recorded" }.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupData(
        userId: String,
        cloudEmail: String,
        clients: List<ClientProfile>,
        windows: List<FinancialWindow>,
        invoices: List<InvoiceRecord>,
        notes: List<DailyNote>,
        checklist: List<ChecklistItem>,
        dropFiles: List<DropFileEntry>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }

            val collections = listOf("clients", "windows", "invoices", "dailyNotes", "checklistItems", "dropFiles")
            for (col in collections) {
                val snaps = userDoc(uid).collection(col).get().await()
                if (!snaps.isEmpty) {
                    snaps.documents.chunked(400).forEach { chunk ->
                        val delBatch = db.batch()
                        chunk.forEach { delBatch.delete(it.reference) }
                        delBatch.commit().await()
                    }
                }
            }

            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            clients.forEach { c ->
                val id = sanitizeId(c.id, "C_${UUID.randomUUID().toString().take(8)}")
                writes += userDoc(uid).collection("clients").document(id) to clientCreateMap(uid, c)
            }
            windows.forEachIndexed { idx, w ->
                val id = sanitizeId(w.id, "WIN_$idx")
                writes += userDoc(uid).collection("windows").document(id) to mapOf(
                    "userId" to uid,
                    "name" to w.name.ifBlank { "Window ${idx + 1}" }.take(80),
                    "sortOrder" to w.sortOrder.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            invoices.forEach { inv ->
                val id = sanitizeId(inv.id, "INV_${UUID.randomUUID().toString().take(8)}")
                writes += userDoc(uid).collection("invoices").document(id) to invoiceCreateMap(uid, inv)
            }
            notes.forEach { n ->
                if (n.dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) && n.text.isNotBlank()) {
                    val id = sanitizeId(n.id, "NOTE_${UUID.randomUUID().toString().take(8)}")
                    writes += userDoc(uid).collection("dailyNotes").document(id) to mapOf(
                        "userId" to uid,
                        "dateKey" to n.dateKey,
                        "text" to n.text.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            checklist.forEachIndexed { idx, ck ->
                val id = sanitizeId(ck.id, "CK_$idx")
                writes += userDoc(uid).collection("checklistItems").document(id) to mapOf(
                    "userId" to uid,
                    "text" to ck.text.ifBlank { "Checklist task" }.take(240),
                    "done" to ck.done,
                    "sortOrder" to idx.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            dropFiles.forEach { df ->
                val id = sanitizeId(df.id, "DF_${UUID.randomUUID().toString().take(8)}")
                writes += userDoc(uid).collection("dropFiles").document(id) to mapOf(
                    "userId" to uid,
                    "clientId" to df.clientId.ifBlank { "C1" }.take(128),
                    "subfolder" to df.subfolder.ifBlank { "Important docs" }.take(80),
                    "fileName" to df.fileName.ifBlank { "document.pdf" }.take(200),
                    "dateStr" to df.dateStr.take(32),
                    "sizeBytes" to df.sizeBytes.coerceIn(0L, 1000000000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) -> batch.set(ref, map) }
                batch.commit().await()
            }

            userDoc(uid).set(
                mapOf(
                    "userId" to uid,
                    "cloudEmail" to cloudEmail.take(200),
                    "activeWindowName" to (windows.firstOrNull()?.name ?: "MARCH 2026 - FEB 2027").take(80),
                    "seeded" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun clientCreateMap(uid: String, c: ClientProfile): Map<String, Any> = mapOf(
        "userId" to uid,
        "company" to c.company.ifBlank { "Unnamed Company" }.trim().take(160),
        "contact" to c.contact.ifBlank { "Primary Contact" }.trim().take(160),
        "email" to c.email.trim().take(240),
        "fee" to c.fee.coerceIn(0.0, 10000000.0),
        "address" to c.address.trim().take(240),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun invoiceCreateMap(uid: String, inv: InvoiceRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "windowId" to inv.windowId.ifBlank { "WIN_2026" }.take(128),
        "ref" to inv.ref.coerceIn(1L, 1000000L),
        "monthGroup" to inv.monthGroup.ifBlank { "JANUARY 2027 (BABY VAT)" }.trim().take(100),
        "contact" to inv.contact.ifBlank { "Client" }.trim().take(160),
        "email" to inv.email.trim().take(240),
        "address" to inv.address.trim().take(240),
        "company" to inv.company.ifBlank { "Client Entity" }.trim().take(160),
        "detail" to inv.detail.ifBlank { "Monthly bookkeeping fee" }.trim().take(240),
        "amount" to inv.amount.coerceIn(0.0, 100000000.0),
        "paid" to inv.paid.coerceIn(0.0, 100000000.0),
        "status" to sanitizeStatus(inv.status),
        "docsDone" to inv.docsDone,
        "comments" to inv.comments.trim().take(500),
        "paymentDate" to inv.paymentDate.trim().take(32),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun sanitizeStatus(raw: String): String {
        val up = raw.uppercase(Locale.ROOT).trim()
        return if (up in setOf("PENDING", "PARTIALLY PAID", "PAID", "SUSPENDED")) up else "PENDING"
    }

    private fun sanitizeId(raw: String, fallback: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isNotBlank() && cleaned.length <= 128) cleaned else fallback
    }
}
