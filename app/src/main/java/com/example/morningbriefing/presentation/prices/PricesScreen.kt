package com.example.morningbriefing.presentation.prices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.morningbriefing.domain.model.PriceWatchItem
import com.example.morningbriefing.ui.theme.ColorfulSectionCard
import com.example.morningbriefing.ui.theme.EmeraldAccent
import com.example.morningbriefing.ui.theme.GradientHeroCard
import com.example.morningbriefing.ui.theme.MagentaEnd
import com.example.morningbriefing.ui.theme.MagentaStart
import com.example.morningbriefing.ui.theme.RoseAccent
import com.example.morningbriefing.ui.theme.StatusPill
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PricesContentSection(
    uiState: PricesUiState,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddWatch: (String, String, String) -> Unit,
    onToggleActive: (Long, Boolean) -> Unit,
    onDeleteWatch: (Long) -> Unit,
    onCheckPricesNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        PricesUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RoseAccent)
            }
        }
        is PricesUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.errorType.toCzechMessage(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        is PricesUiState.Success -> {
            val data = uiState.data
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GradientHeroCard(colors = listOf(MagentaStart, MagentaEnd)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                                Text(
                                    text = "Hlídač slev a cen",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "Sledujte produkty z českých e-shopů. Jakmile cena klesne pod váš cíl, ráno vás hlásič upozorní.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenAddDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = RoseAccent
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sledovat", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onCheckPricesNow,
                                    enabled = !data.isCheckingPrices && data.watches.any { it.isActive },
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.5.dp,
                                        SolidColor(Color.White.copy(alpha = 0.85f))
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color.White,
                                        disabledContentColor = Color.White.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (data.isCheckingPrices) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ověřit ceny")
                                }
                            }
                        }
                    }
                }

                if (data.watches.isEmpty()) {
                    item {
                        ColorfulSectionCard(accentColor = RoseAccent) {
                            Text(
                                text = "Zatím nesledujete žádný produkt. Klepněte na tlačítko Sledovat a vložte HTTPS adresu produktu.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(data.watches, key = { it.id }) { watch ->
                        PriceWatchCard(
                            watch = watch,
                            onToggleActive = { active -> onToggleActive(watch.id, active) },
                            onDelete = { onDeleteWatch(watch.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }

            if (data.isAddDialogOpen) {
                AddPriceWatchDialog(
                    onDismiss = onDismissAddDialog,
                    onSave = onAddWatch
                )
            }
        }
    }
}

@Composable
private fun PriceWatchCard(
    watch: PriceWatchItem,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("d. M. HH:mm", Locale.forLanguageTag("cs-CZ"))
    }
    val checkedLabel = remember(watch.lastCheckedAtMillis) {
        watch.lastCheckedAtMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(formatter)
        } ?: "Zatím nekontrolováno"
    }

    val accent = if (watch.isPriceDropped) EmeraldAccent else RoseAccent

    ColorfulSectionCard(accentColor = accent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (watch.isPriceDropped) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        tint = EmeraldAccent
                    )
                }
                Text(
                    text = watch.productName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (watch.isPriceDropped) {
                    StatusPill(
                        text = "CENA KLESLA!",
                        containerColor = EmeraldAccent,
                        contentColor = Color.White
                    )
                }
                Switch(
                    checked = watch.isActive,
                    onCheckedChange = onToggleActive
                )
                IconButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Smazat sledování")
                }
            }
            Text(
                text = watch.productUrl,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val currentLabel = watch.lastPriceCzk?.let { "${it.roundToInt()} ${watch.lastCurrency}" } ?: "—"
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = "Aktuální: $currentLabel",
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
                StatusPill(
                    text = "Cíl: ${watch.targetPriceCzk.roundToInt()} Kč",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Naposledy ověřeno: $checkedLabel",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddPriceWatchDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var targetPrice by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sledovat cenu produktu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Název produktu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("HTTPS adresa produktu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetPrice,
                    onValueChange = { targetPrice = it },
                    label = { Text("Cílová cena (Kč)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, url, targetPrice) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoseAccent,
                    contentColor = Color.White
                )
            ) {
                Text("Uložit")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Zrušit")
            }
        }
    )
}
