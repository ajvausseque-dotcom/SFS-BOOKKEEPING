package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClientProfile
import com.example.data.model.formatZar
import com.example.ui.components.SfsSectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SfsNavy
import com.example.ui.theme.SfsRoyalBlue
import com.example.ui.theme.SfsSlate200
import com.example.ui.theme.SfsSlate500
import com.example.ui.theme.SfsSlate700
import java.util.Locale

@Composable
fun ClientProfileScreen(
    clients: List<ClientProfile>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddClient: () -> Unit,
    onEditClient: (ClientProfile) -> Unit
) {
    val filtered = remember(clients, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        clients.filter { c ->
            q.isBlank() ||
                c.company.lowercase(Locale.ROOT).contains(q) ||
                c.contact.lowercase(Locale.ROOT).contains(q) ||
                c.email.lowercase(Locale.ROOT).contains(q)
        }
    }

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    title = "Client Profile Book (${clients.size})",
                    subtitle = "Active SFS Bookkeepers entities, directors, emails & monthly fees",
                    trailing = {
                        Button(
                            onClick = onAddClient,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_client_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add client", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Client")
                        }
                    }
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search client, company, email...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search clients") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_search_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { client ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = "Company",
                                tint = SfsNavy,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = client.company,
                                style = MaterialTheme.typography.titleMedium,
                                color = SfsNavy,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "Contact", tint = SfsSlate500, modifier = Modifier.size(15.dp))
                            Text(
                                text = client.contact,
                                style = MaterialTheme.typography.bodySmall,
                                color = SfsSlate700,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = "Email", tint = SfsSlate500, modifier = Modifier.size(15.dp))
                            Text(
                                text = client.email.ifBlank { "No email on file" },
                                style = MaterialTheme.typography.bodySmall,
                                color = SfsSlate500,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (client.address.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = "Address", tint = SfsSlate500, modifier = Modifier.size(15.dp))
                                Text(
                                    text = client.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SfsSlate500
                                )
                            }
                        }

                        HorizontalDivider(color = SfsSlate200)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatZar(client.fee)}/mo",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SfsRoyalBlue
                            )
                            OutlinedButton(
                                onClick = { onEditClient(client) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("edit_client_${client.id}"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit client", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClientEditDialog(
    initialClient: ClientProfile?,
    onDismiss: () -> Unit,
    onSave: (ClientProfile) -> Unit
) {
    var company by remember(initialClient) { mutableStateOf(initialClient?.company.orEmpty()) }
    var contact by remember(initialClient) { mutableStateOf(initialClient?.contact.orEmpty()) }
    var email by remember(initialClient) { mutableStateOf(initialClient?.email.orEmpty()) }
    var feeText by remember(initialClient) { mutableStateOf(initialClient?.fee?.let { if (it == 0.0) "" else it.toString() }.orEmpty()) }
    var address by remember(initialClient) { mutableStateOf(initialClient?.address.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialClient == null) "Add Client Profile" else "Edit Client Profile",
                style = MaterialTheme.typography.titleLarge,
                color = SfsNavy
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Company / Legal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("client_company_input")
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Directors / Contacts") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("client_contact_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("client_email_input")
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it },
                    label = { Text("Monthly Fee (ZAR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("client_fee_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Office Address") },
                    modifier = Modifier.fillMaxWidth().testTag("client_address_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (company.isNotBlank() && contact.isNotBlank()) {
                        onSave(
                            ClientProfile(
                                id = initialClient?.id.orEmpty(),
                                userId = initialClient?.userId.orEmpty(),
                                company = company.trim(),
                                contact = contact.trim(),
                                email = email.trim(),
                                fee = feeText.toDoubleOrNull() ?: 0.0,
                                address = address.trim()
                            )
                        )
                    }
                },
                enabled = company.isNotBlank() && contact.isNotBlank(),
                modifier = Modifier.testTag("save_client_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SfsNavy)
            ) {
                Text("Save Client")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
