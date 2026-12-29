package com.example.data.backup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChecklistItem
import com.example.data.model.ClientProfile
import com.example.data.model.DailyNote
import com.example.data.model.DropFileEntry
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.sfsBackupDataStore: DataStore<Preferences> by preferencesDataStore(name = "sfs_bookkeepers_mirror")

data class DuplicateBackupMeta(
    val savedAtDisplay: String,
    val clientCount: Int,
    val hasBackup: Boolean
)

data class ParsedBackupPayload(
    val cloudEmail: String,
    val clients: List<ClientProfile>,
    val windows: List<FinancialWindow>,
    val invoices: List<InvoiceRecord>,
    val notes: List<DailyNote>,
    val checklist: List<ChecklistItem>,
    val dropFiles: List<DropFileEntry>
)

class LocalBackupManager(private val context: Context) {

    private val KEY_DUPLICATE_JSON = stringPreferencesKey("duplicate_backup_json")
    private val KEY_DUPLICATE_TIME = stringPreferencesKey("duplicate_backup_time")
    private val KEY_DUPLICATE_CLIENTS = stringPreferencesKey("duplicate_backup_client_count")

    val duplicateMetaFlow: Flow<DuplicateBackupMeta> = context.sfsBackupDataStore.data.map { prefs ->
        val json = prefs[KEY_DUPLICATE_JSON]
        val time = prefs[KEY_DUPLICATE_TIME].orEmpty()
        val count = prefs[KEY_DUPLICATE_CLIENTS]?.toIntOrNull() ?: 0
        DuplicateBackupMeta(
            savedAtDisplay = time,
            clientCount = count,
            hasBackup = !json.isNullOrBlank()
        )
    }

    suspend fun saveDuplicateMirror(
        cloudEmail: String,
        clients: List<ClientProfile>,
        windows: List<FinancialWindow>,
        invoices: List<InvoiceRecord>,
        notes: List<DailyNote>,
        checklist: List<ChecklistItem>,
        dropFiles: List<DropFileEntry>
    ): String {
        val json = buildJsonString(cloudEmail, clients, windows, invoices, notes, checklist, dropFiles)
        val displayTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        context.sfsBackupDataStore.edit { prefs ->
            prefs[KEY_DUPLICATE_JSON] = json
            prefs[KEY_DUPLICATE_TIME] = displayTime
            prefs[KEY_DUPLICATE_CLIENTS] = clients.size.toString()
        }
        return json
    }

    suspend fun readDuplicateMirrorJson(): String? {
        return context.sfsBackupDataStore.data.first()[KEY_DUPLICATE_JSON]
    }

    fun buildJsonString(
        cloudEmail: String,
        clients: List<ClientProfile>,
        windows: List<FinancialWindow>,
        invoices: List<InvoiceRecord>,
        notes: List<DailyNote>,
        checklist: List<ChecklistItem>,
        dropFiles: List<DropFileEntry>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
        root.put("cloudEmail", cloudEmail)

        val clientsArr = JSONArray()
        clients.forEach { c ->
            clientsArr.put(JSONObject().apply {
                put("id", c.id)
                put("company", c.company)
                put("contact", c.contact)
                put("email", c.email)
                put("fee", c.fee)
                put("address", c.address)
            })
        }
        root.put("clients", clientsArr)

        val windowsArr = JSONArray()
        windows.forEach { w ->
            val winInvs = invoices.filter { it.windowId == w.id }
            val invArr = JSONArray()
            winInvs.forEach { inv ->
                invArr.put(JSONObject().apply {
                    put("id", inv.id)
                    put("windowId", inv.windowId)
                    put("ref", inv.ref)
                    put("monthGroup", inv.monthGroup)
                    put("contact", inv.contact)
                    put("email", inv.email)
                    put("address", inv.address)
                    put("company", inv.company)
                    put("detail", inv.detail)
                    put("amount", inv.amount)
                    put("paid", inv.paid)
                    put("status", inv.status)
                    put("docsDone", inv.docsDone)
                    put("comments", inv.comments)
                    put("paymentDate", inv.paymentDate)
                })
            }
            windowsArr.put(JSONObject().apply {
                put("id", w.id)
                put("name", w.name)
                put("sortOrder", w.sortOrder)
                put("invoices", invArr)
            })
        }
        root.put("windows", windowsArr)

        val notesObj = JSONObject()
        notes.groupBy { it.dateKey }.forEach { (dateKey, dayNotes) ->
            val arr = JSONArray()
            dayNotes.forEach { arr.put(it.text) }
            notesObj.put(dateKey, arr)
        }
        root.put("notes", notesObj)

        val ckArr = JSONArray()
        checklist.forEach { ck ->
            ckArr.put(JSONObject().apply {
                put("id", ck.id)
                put("text", ck.text)
                put("done", ck.done)
            })
        }
        root.put("checklist", ckArr)

        val dfArr = JSONArray()
        dropFiles.forEach { df ->
            dfArr.put(JSONObject().apply {
                put("id", df.id)
                put("clientId", df.clientId)
                put("subfolder", df.subfolder)
                put("fileName", df.fileName)
                put("dateStr", df.dateStr)
                put("sizeBytes", df.sizeBytes)
            })
        }
        root.put("dropFiles", dfArr)

        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): ParsedBackupPayload {
        val root = JSONObject(rawJson)
        val cloudEmail = root.optString("cloudEmail", "")

        val clients = mutableListOf<ClientProfile>()
        val clientsArr = root.optJSONArray("clients") ?: JSONArray()
        for (i in 0 until clientsArr.length()) {
            val o = clientsArr.getJSONObject(i)
            clients += ClientProfile(
                id = o.optString("id", "C_${i + 1}"),
                company = o.optString("company", ""),
                contact = o.optString("contact", ""),
                email = o.optString("email", ""),
                fee = o.optDouble("fee", 0.0),
                address = o.optString("address", "")
            )
        }

        val windows = mutableListOf<FinancialWindow>()
        val invoices = mutableListOf<InvoiceRecord>()
        val windowsArr = root.optJSONArray("windows") ?: JSONArray()
        for (i in 0 until windowsArr.length()) {
            val wo = windowsArr.getJSONObject(i)
            val winId = wo.optString("id", "WIN_$i")
            windows += FinancialWindow(
                id = winId,
                name = wo.optString("name", "Window ${i + 1}"),
                sortOrder = wo.optLong("sortOrder", i.toLong())
            )
            val invArr = wo.optJSONArray("invoices") ?: JSONArray()
            for (j in 0 until invArr.length()) {
                val io = invArr.getJSONObject(j)
                invoices += InvoiceRecord(
                    id = io.optString("id", "INV_${io.optLong("ref", (j + 1).toLong())}"),
                    windowId = io.optString("windowId", winId),
                    ref = io.optLong("ref", (j + 1).toLong()),
                    monthGroup = io.optString("monthGroup", "JANUARY 2027 (BABY VAT)"),
                    contact = io.optString("contact", ""),
                    email = io.optString("email", ""),
                    address = io.optString("address", ""),
                    company = io.optString("company", ""),
                    detail = io.optString("detail", "Monthly bookkeeping fee"),
                    amount = io.optDouble("amount", 0.0),
                    paid = io.optDouble("paid", 0.0),
                    status = io.optString("status", "PENDING"),
                    docsDone = io.optBoolean("docsDone", false),
                    comments = io.optString("comments", ""),
                    paymentDate = io.optString("paymentDate", "")
                )
            }
        }

        val notes = mutableListOf<DailyNote>()
        val notesObj = root.optJSONObject("notes")
        if (notesObj != null) {
            val keys = notesObj.keys()
            var nIdx = 0
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val arr = notesObj.optJSONArray(dateKey) ?: continue
                for (i in 0 until arr.length()) {
                    val txt = arr.optString(i, "")
                    if (txt.isNotBlank()) {
                        notes += DailyNote(id = "NOTE_${nIdx++}", dateKey = dateKey, text = txt)
                    }
                }
            }
        }

        val checklist = mutableListOf<ChecklistItem>()
        val ckArr = root.optJSONArray("checklist") ?: JSONArray()
        for (i in 0 until ckArr.length()) {
            val o = ckArr.getJSONObject(i)
            checklist += ChecklistItem(
                id = o.optString("id", "CK_${i + 1}"),
                text = o.optString("text", ""),
                done = o.optBoolean("done", false),
                sortOrder = i.toLong()
            )
        }

        val dropFiles = mutableListOf<DropFileEntry>()
        val dfArr = root.optJSONArray("dropFiles") ?: JSONArray()
        for (i in 0 until dfArr.length()) {
            val o = dfArr.getJSONObject(i)
            dropFiles += DropFileEntry(
                id = o.optString("id", "DF_${i + 1}"),
                clientId = o.optString("clientId", ""),
                subfolder = o.optString("subfolder", "Important docs"),
                fileName = o.optString("fileName", ""),
                dateStr = o.optString("dateStr", ""),
                sizeBytes = o.optLong("sizeBytes", 0L)
            )
        }

        return ParsedBackupPayload(
            cloudEmail = cloudEmail,
            clients = clients,
            windows = windows,
            invoices = invoices,
            notes = notes,
            checklist = checklist,
            dropFiles = dropFiles
        )
    }
}
