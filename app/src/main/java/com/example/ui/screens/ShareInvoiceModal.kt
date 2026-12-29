package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.export.SfsExportHelper
import com.example.data.model.InvoiceDocType
import com.example.data.model.InvoiceRecord
import com.example.data.model.formatZar
import com.example.ui.components.MetallicSfsBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsAmberBg
import com.example.ui.theme.SfsEmerald
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRed
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSky
import com.example.ui.theme.SfsSlate100
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate300
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareInvoiceModal(
    invoice: InvoiceRecord,
    docType: InvoiceDocType,
    onDocTypeChange: (InvoiceDocType) -> Unit,
    onDismiss: () -> Unit,
    onActionFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val today = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date())
    val periodClean = invoice.monthGroup.replace(Regex("\\s*\\(.*\\)"), "")
    val displayAmt = if (docType == InvoiceDocType.PAYMENT_REMINDER) invoice.balanceOwing else invoice.amount
    val statusText = if (invoice.balanceOwing > 0.0) "OUTSTANDING" else "PAID"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = SfsSlate200
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Navy Action Toolbar
                Surface(color = SfsNavy) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                InvoiceDocType.entries.forEach { t ->
                                    val selected = t == docType
                                    Button(
                                        onClick = { onDocTypeChange(t) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) SfsRoyalBlue else Color.White.copy(alpha = 0.14f),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(
                                            text = when (t) {
                                                InvoiceDocType.TAX_INVOICE -> "INVOICE"
                                                InvoiceDocType.QUOTATION -> "QUOTATION"
                                                InvoiceDocType.PAYMENT_REMINDER -> "REMINDER"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_share_modal")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val pdf = SfsExportHelper.generateInvoicePdf(context, invoice, docType)
                                    SfsExportHelper.printInvoicePdf(context, pdf, "SFS_${invoice.ref}_${docType.name}")
                                    onActionFeedback("Prepared PDF for printing SFS ${invoice.ref}")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SfsEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("print_pdf_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF / Print", style = MaterialTheme.typography.labelSmall)
                            }

                            Button(
                                onClick = {
                                    val pdf = SfsExportHelper.generateInvoicePdf(context, invoice, docType)
                                    SfsExportHelper.launchEmailInvoice(context, invoice, docType, pdf)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SfsSky),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("share_email_btn")
                            ) {
                                Icon(Icons.Default.Email, contentDescription = "Email invoice", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Email", style = MaterialTheme.typography.labelSmall)
                            }

                            Button(
                                onClick = { SfsExportHelper.launchWhatsAppInvoice(context, invoice, docType) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("share_whatsapp_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Double-Framed Document Preview
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .border(4.dp, SfsNavy)
                            .padding(5.dp)
                            .border(1.5.dp, SfsSlate300)
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Header Card
                            Surface(
                                color = SfsSlate100,
                                border = BorderStroke(1.5.dp, SfsNavy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        MetallicSfsBadge(size = 52.dp)
                                        Column {
                                            Text(
                                                text = "SFS BOOKKEEPERS",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 17.sp,
                                                color = SfsNavy
                                            )
                                            Text(
                                                text = docType.title,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                color = SfsRoyalBlue,
                                                letterSpacing = 1.sp
                                            )
                                            Text(
                                                text = today,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SfsSlate500
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text("11 DeWaal Street, Brackendowns", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SfsNavy)
                                        Text("Johannesburg, 1449 • www.sfsbookkeepers.co.za", style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
                                        Text("sajida@sfsbookkeepers.co.za | andre@sfsbookkeepers.co.za", style = MaterialTheme.typography.labelSmall, color = SfsSlate700)
                                        Text("cheydin@sfsbookkeepers.co.za • 011-867-3533 RXT 414", style = MaterialTheme.typography.labelSmall, color = SfsSlate700)
                                        Text("CK Reg. No: 2015/250759/07", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SfsNavy)
                                    }
                                }
                            }

                            // Client Details
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("COMPANY: ${invoice.company}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SfsNavy)
                                Text("ADDRESS: ${invoice.address.ifBlank { "Johannesburg, South Africa" }}", style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
                                Text("ATTENTION: ${invoice.contact}", style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
                                Spacer(Modifier.height(4.dp))
                                Text("DOCUMENT NO.: SFS ${invoice.ref}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Black, color = SfsNavy)
                                Text("CAPTURE PERIOD: $periodClean", style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
                                Text("STATUS: $statusText", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (invoice.balanceOwing > 0) SfsRed else SfsEmerald)
                            }

                            HorizontalDivider(thickness = 1.5.dp, color = SfsSlate300)

                            // Line Item Table
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, SfsNavy)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SfsNavy)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("DETAIL", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.4f))
                                    Text("DOC NO.", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.7f))
                                    Text("AMOUNT", color = Color.White, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.4f)) {
                                        Text(
                                            text = "${invoice.detail.ifBlank { "Monthly bookkeeping fee" }}${if (docType == InvoiceDocType.PAYMENT_REMINDER) " (Balance Due Reminder)" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(periodClean, style = MaterialTheme.typography.labelSmall, color = SfsSlate500)
                                    }
                                    Text("SFS ${invoice.ref}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                                    Text(
                                        text = formatZar(displayAmt),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                                if (docType == InvoiceDocType.PAYMENT_REMINDER && invoice.paid > 0.0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SfsSlate100)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Original: ${formatZar(invoice.amount)} • Less Paid:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SfsSlate500
                                        )
                                        Text(
                                            text = "- ${formatZar(invoice.paid)}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            color = SfsEmerald
                                        )
                                    }
                                }
                            }

                            // Total & Payment Notice
                            Surface(
                                color = SfsSlate100,
                                border = BorderStroke(1.5.dp, SfsNavy),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("TOTAL AMOUNT:", style = MaterialTheme.typography.titleSmall, color = SfsNavy)
                                        Text(
                                            text = formatZar(displayAmt),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 18.sp,
                                            color = SfsNavy
                                        )
                                    }
                                    Surface(
                                        color = SfsAmberBg,
                                        border = BorderStroke(1.dp, SfsSlate300),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Please note: Fees are to be paid by the 1st of the coming month.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SfsNavy,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }

                            // Bank Details & Thank You
                            Surface(
                                color = SfsSlate100,
                                border = BorderStroke(1.5.dp, SfsSlate300),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("BANK DETAILS:", style = MaterialTheme.typography.labelSmall, color = SfsNavy)
                                    Text("SFS BOOKKEEPING SERVICES", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("STD. BANK - KILLARNEY | BRANCH NO: 007205", style = MaterialTheme.typography.bodySmall, color = SfsSlate700)
                                    Text("ACC. NO: 061473855", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SfsNavy)
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "THANK YOU!",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                    letterSpacing = 1.5.sp,
                                    color = SfsNavy
                                )
                                if (docType == InvoiceDocType.PAYMENT_REMINDER) {
                                    Text(
                                        text = "Short billing statement — kindly settle outstanding balance promptly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SfsRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
