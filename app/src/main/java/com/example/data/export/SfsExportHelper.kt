package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceDocType
import com.example.data.model.InvoiceRecord
import com.example.data.model.formatZar
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SfsExportHelper {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateInvoicePdf(
        context: Context,
        invoice: InvoiceRecord,
        docType: InvoiceDocType
    ): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = pdf.startPage(pageInfo)
        drawInvoicePage(page.canvas, invoice, docType)
        pdf.finishPage(page)

        val safeName = "SFS_${invoice.ref}_${docType.name}.pdf"
        val outFile = File(exportsDir(context), safeName)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    private fun drawInvoicePage(canvas: Canvas, invoice: InvoiceRecord, docType: InvoiceDocType) {
        val navy = Color.parseColor("#0A2540")
        val blue = Color.parseColor("#1D6CE0")
        val slate = Color.parseColor("#475569")
        val lightBg = Color.parseColor("#F8FAFC")
        val amberBg = Color.parseColor("#FFFBEB")
        val borderGray = Color.parseColor("#94A3B8")

        // Outer double frame
        val framePaint = Paint().apply {
            color = navy
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(24f, 24f, 571f, 818f, framePaint)
        framePaint.color = borderGray
        framePaint.strokeWidth = 1.5f
        canvas.drawRect(30f, 30f, 565f, 812f, framePaint)

        // Header card
        val fillPaint = Paint().apply { color = lightBg; style = Paint.Style.FILL }
        canvas.drawRect(44f, 44f, 551f, 152f, fillPaint)
        framePaint.color = navy
        framePaint.strokeWidth = 2f
        canvas.drawRect(44f, 44f, 551f, 152f, framePaint)

        // SFS Metallic emblem box
        val logoBg = Paint().apply { color = navy; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(56f, 56f, 114f, 114f), 8f, 8f, logoBg)
        val logoTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SFS", 85f, 92f, logoTxt)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("SFS BOOKKEEPERS", 126f, 76f, titlePaint)

        val docTypePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blue
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(docType.title, 126f, 95f, docTypePaint)

        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 9.5f
        }
        val today = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date())
        canvas.drawText(today, 126f, 112f, smallPaint)

        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("11 DeWaal Street, Brackendowns", 540f, 62f, rightBold)
        canvas.drawText("Johannesburg, 1449", 540f, 74f, rightPaint)
        canvas.drawText("www.sfsbookkeepers.co.za", 540f, 86f, rightPaint)
        canvas.drawText("sajida@sfsbookkeepers.co.za | andre@sfsbookkeepers.co.za", 540f, 98f, rightPaint)
        canvas.drawText("cheydin@sfsbookkeepers.co.za", 540f, 110f, rightPaint)
        canvas.drawText("011-867-3533 RXT 414", 540f, 122f, rightPaint)
        canvas.drawText("CK Reg. No: 2015/250759/07", 540f, 136f, rightBold)

        // Client & Metadata row
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyNormal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
        }
        canvas.drawText("COMPANY: ${invoice.company}", 44f, 180f, bodyBold)
        canvas.drawText("ADDRESS: ${invoice.address.ifBlank { "Johannesburg, South Africa" }}", 44f, 196f, bodyNormal)
        canvas.drawText("ATTENTION: ${invoice.contact}", 44f, 212f, bodyNormal)

        val periodClean = invoice.monthGroup.replace(Regex("\\s*\\(.*\\)"), "")
        val statusLabel = if (invoice.balanceOwing > 0.0) "OUTSTANDING" else "PAID"
        canvas.drawText("DOCUMENT NO.: SFS ${invoice.ref}", 551f, 180f, rightBold)
        canvas.drawText("CAPTURE PERIOD: $periodClean", 551f, 196f, rightPaint)
        canvas.drawText("STATUS: $statusLabel", 551f, 212f, rightBold)

        val dividerPaint = Paint().apply { color = borderGray; strokeWidth = 1.5f }
        canvas.drawLine(44f, 226f, 551f, 226f, dividerPaint)

        // Table Header
        fillPaint.color = navy
        canvas.drawRect(44f, 244f, 551f, 270f, fillPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("DETAIL", 52f, 261f, thPaint)
        canvas.drawText("DOCUMENT NO.", 265f, 261f, thPaint)
        canvas.drawText("CAPTURE PERIOD", 365f, 261f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("AMOUNT:", 543f, 261f, thPaint)

        // Table Row
        val displayAmt = if (docType == InvoiceDocType.PAYMENT_REMINDER) invoice.balanceOwing else invoice.amount
        val detailLine = buildString {
            append(invoice.detail.ifBlank { "Monthly bookkeeping fee" })
            if (docType == InvoiceDocType.PAYMENT_REMINDER) append(" (Balance Due Reminder)")
        }.take(38)

        framePaint.color = borderGray
        framePaint.strokeWidth = 1f
        canvas.drawRect(44f, 270f, 551f, 304f, framePaint)
        canvas.drawText(detailLine, 52f, 291f, bodyNormal)
        canvas.drawText("SFS ${invoice.ref}", 265f, 291f, bodyBold)
        canvas.drawText(periodClean.take(18), 365f, 291f, bodyNormal)
        canvas.drawText(formatZar(displayAmt), 543f, 291f, rightBold)

        var nextY = 304f
        if (docType == InvoiceDocType.PAYMENT_REMINDER && invoice.paid > 0.0) {
            fillPaint.color = lightBg
            canvas.drawRect(44f, nextY, 551f, nextY + 28f, fillPaint)
            canvas.drawRect(44f, nextY, 551f, nextY + 28f, framePaint)
            canvas.drawText(
                "Original Invoiced: ${formatZar(invoice.amount)}  |  Less Paid:",
                430f,
                nextY + 18f,
                rightPaint
            )
            canvas.drawText("- ${formatZar(invoice.paid)}", 543f, nextY + 18f, rightBold)
            nextY += 28f
        }

        // Total & Notice strip
        val totalTop = nextY + 18f
        fillPaint.color = lightBg
        canvas.drawRect(44f, totalTop, 551f, totalTop + 44f, fillPaint)
        val navyLine = Paint().apply { color = navy; strokeWidth = 2f }
        canvas.drawLine(44f, totalTop, 551f, totalTop, navyLine)
        canvas.drawLine(44f, totalTop + 44f, 551f, totalTop + 44f, navyLine)

        canvas.drawText("TOTAL AMOUNT: ${formatZar(displayAmt)}", 54f, totalTop + 26f, titlePaint)

        fillPaint.color = amberBg
        canvas.drawRoundRect(RectF(285f, totalTop + 8f, 543f, totalTop + 36f), 4f, 4f, fillPaint)
        canvas.drawRoundRect(RectF(285f, totalTop + 8f, 543f, totalTop + 36f), 4f, 4f, framePaint)
        val noticePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Please note: Fees are to be paid by the 1st of the coming month.", 414f, totalTop + 25f, noticePaint)

        // Bank Details & Thank You
        val bankTop = totalTop + 68f
        fillPaint.color = lightBg
        canvas.drawRect(44f, bankTop, 290f, bankTop + 92f, fillPaint)
        canvas.drawRect(44f, bankTop, 290f, bankTop + 92f, framePaint)
        canvas.drawText("BANK DETAILS:", 56f, bankTop + 20f, bodyBold)
        canvas.drawText("SFS BOOKKEEPING SERVICES", 56f, bankTop + 36f, bodyBold)
        canvas.drawText("STD. BANK - KILLARNEY", 56f, bankTop + 52f, bodyNormal)
        canvas.drawText("BRANCH NO: 007205", 56f, bankTop + 68f, bodyNormal)
        canvas.drawText("ACC. NO: 061473855", 56f, bankTop + 84f, bodyBold)

        val thankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("THANK YOU!", 551f, bankTop + 54f, thankPaint)
        if (docType == InvoiceDocType.PAYMENT_REMINDER) {
            val remPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B91C1C")
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Short billing statement — kindly settle outstanding balance promptly.", 551f, bankTop + 74f, remPaint)
        }
    }

    fun printInvoicePdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun exportCsvFile(context: Context, mode: String, invoices: List<InvoiceRecord>): File {
        val rows = mutableListOf(
            listOf("Ref", "Month/Group", "Company", "Contact", "Amount", "Paid", "Balance", "Status", "PaymentDate")
        )
        invoices.forEach { i ->
            rows += listOf(
                "SFS ${i.ref}",
                i.monthGroup,
                i.company,
                i.contact,
                i.amount.toString(),
                i.paid.toString(),
                i.balanceOwing.toString(),
                i.status,
                i.paymentDate
            )
        }
        val csv = rows.joinToString("\n") { row ->
            row.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val outFile = File(exportsDir(context), "SFS_${mode}_Report_$dateTag.csv")
        outFile.writeText(csv)
        return outFile
    }

    fun exportJsonBackupFile(context: Context, jsonContent: String, label: String): File {
        val dateTag = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val outFile = File(exportsDir(context), "SFS_Bookkeepers_Backup_${label}_$dateTag.json")
        outFile.writeText(jsonContent)
        return outFile
    }

    fun launchEmailInvoice(
        context: Context,
        invoice: InvoiceRecord,
        docType: InvoiceDocType,
        pdfAttachment: File?
    ) {
        val to = invoice.email.split(";").firstOrNull()?.trim().orEmpty()
        val displayAmt = if (docType == InvoiceDocType.PAYMENT_REMINDER) invoice.balanceOwing else invoice.amount
        val subject = "SFS Bookkeepers - ${docType.title} SFS ${invoice.ref} (${invoice.company})"
        val body = """
            Dear ${invoice.contact},

            Please find attached your ${docType.title} (SFS ${invoice.ref}) for ${invoice.company}.
            Amount Due: ${formatZar(displayAmt)}

            Please note: Fees are to be paid by the 1st of the coming month.

            Bank Details:
            SFS BOOKKEEPING SERVICES
            STD. BANK - KILLARNEY | BRANCH NO: 007205 | ACC. NO: 061473855

            Kind regards,
            SFS Bookkeepers
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (pdfAttachment != null) "application/pdf" else "text/plain"
            if (to.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (pdfAttachment != null) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfAttachment)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Send ${docType.title} via Email"))
    }

    fun launchWhatsAppInvoice(context: Context, invoice: InvoiceRecord, docType: InvoiceDocType) {
        val displayAmt = if (docType == InvoiceDocType.PAYMENT_REMINDER) invoice.balanceOwing else invoice.amount
        val txt = "*SFS BOOKKEEPERS* - ${docType.title}\n" +
            "Ref: SFS ${invoice.ref}\n" +
            "Company: ${invoice.company}\n" +
            "Amount: ${formatZar(displayAmt)}\n\n" +
            "Please note: Fees are to be paid by the 1st of the coming month."
        val encoded = URLEncoder.encode(txt, "UTF-8")
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, txt)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share via WhatsApp / Messaging"))
        }
    }

    fun launchGoogleEmailReport(
        context: Context,
        targetEmail: String,
        activeWindow: FinancialWindow?,
        invoices: List<InvoiceRecord>,
        clientCount: Int,
        actorName: String
    ) {
        val activeInvs = invoices.filter { it.status != "SUSPENDED" }
        val totalInvoiced = activeInvs.sumOf { it.amount }
        val totalPaid = activeInvs.sumOf { it.paid }
        val totalOwing = (totalInvoiced - totalPaid).coerceAtLeast(0.0)
        val overdueCount = activeInvs.count { it.isOverdue4Months }
        val byMonth = invoices.groupBy { it.monthGroup }
        val monthLines = byMonth.entries.joinToString("\n") { (m, list) ->
            val invSum = list.sumOf { it.amount }
            val paidSum = list.sumOf { it.paid }
            val balSum = (invSum - paidSum).coerceAtLeast(0.0)
            "- $m: ${list.size} invoices | Invoiced: ${formatZar(invSum)} | Paid: ${formatZar(paidSum)} | Bal: ${formatZar(balSum)}"
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val windowName = activeWindow?.name ?: "Current Window"
        val subject = "SFS Bookkeepers Report — $windowName ($today)"
        val body = """
            SFS BOOKKEEPERS — FINANCIAL & ADMINISTRATIVE REPORT
            Window: $windowName
            Prepared by: $actorName
            Date: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}

            SUMMARY:
            - Total Clients: $clientCount
            - Total Invoiced (Active): ${formatZar(totalInvoiced)}
            - Total Collected: ${formatZar(totalPaid)}
            - Total Outstanding Owing: ${formatZar(totalOwing)}
            - 4+ Months Overdue Alerts: $overdueCount

            MONTHLY BREAKDOWN:
            $monthLines

            Duplicate backup has been stored in device local memory mirror.
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Send Report to Google Account"))
    }
}
