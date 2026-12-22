package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorshipTrackerState
import com.example.domain.resolveCityZoneId
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import java.text.NumberFormat
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ZakatCalculatorView(modifier: Modifier = Modifier) {
    val isTr = LocalAppStrings.current.language == AppLanguage.TR
    var cashText by rememberSaveable { mutableStateOf("") }
    var goldGramsText by rememberSaveable { mutableStateOf("") }
    var goldPriceText by rememberSaveable { mutableStateOf("3200") }
    var receivablesText by rememberSaveable { mutableStateOf("") }
    var debtsText by rememberSaveable { mutableStateOf("") }

    fun parseNonNegative(raw: String): Double =
        raw.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0

    val cash = parseNonNegative(cashText)
    val goldGrams = parseNonNegative(goldGramsText)
    val goldPrice = (goldPriceText.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: 3200.0).coerceAtLeast(1.0)
    val receivables = parseNonNegative(receivablesText)
    val debts = parseNonNegative(debtsText)

    val netWealth = (cash + (goldGrams * goldPrice) + receivables - debts).let {
        if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0
    }
    val nisabValue = (80.18 * goldPrice).let { if (it.isFinite()) it else Double.MAX_VALUE }
    val isEligible = netWealth >= nisabValue && netWealth > 0.0
    val zakatDue = if (isEligible) netWealth * 0.025 else 0.0
    val nf = remember(isTr) {
        NumberFormat.getNumberInstance(if (isTr) Locale.forLanguageTag("tr-TR") else Locale.US).apply {
            maximumFractionDigits = 2
        }
    }
    val animatedNisabRatio by animateFloatAsState(
        targetValue = (netWealth / nisabValue).toFloat().coerceIn(0f, 1f),
        label = "zakat_nisab_progress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isEligible) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                width = 1.dp,
                color = if (isEligible) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTr) "Ödenecek Zekât Tutarı (%2,5)" else "Zakat Payable (2.5%)",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    if (netWealth > 0.0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = when {
                                    isEligible && isTr -> "Nisab Üstü"
                                    isEligible -> "Eligible"
                                    isTr -> "Nisab Altı"
                                    else -> "Below Nisab"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isEligible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (isTr) "${nf.format(zakatDue)} TL" else nf.format(zakatDue),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { animatedNisabRatio },
                    color = if (isEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isTr) {
                        "Net Varlık: ${nf.format(netWealth)} TL · Nisab (80,18 gr): ${nf.format(nisabValue)} TL"
                    } else {
                        "Net Wealth: ${nf.format(netWealth)} · Nisab (80.18g): ${nf.format(nisabValue)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                )
                if (!isEligible && netWealth > 0) {
                    Text(
                        text = if (isTr) "Net varlığınız Nisab sınırının altında." else "Net wealth is below the Nisab threshold.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        NumberField(value = cashText, onValueChange = { cashText = it }, label = if (isTr) "Nakit & Banka Birikimi" else "Cash & Bank Savings")
        NumberField(value = goldGramsText, onValueChange = { goldGramsText = it }, label = if (isTr) "Altın Miktarı (Gram)" else "Gold Holdings (Grams)")
        NumberField(value = goldPriceText, onValueChange = { goldPriceText = it }, label = if (isTr) "Güncel Gram Altın Fiyatı (TL)" else "Current Gold Price per Gram")
        NumberField(value = receivablesText, onValueChange = { receivablesText = it }, label = if (isTr) "Ticari Mal & Alacaklar" else "Trade Goods & Receivables")
        NumberField(value = debtsText, onValueChange = { debtsText = it }, label = if (isTr) "Kısa Vadeli Borçlar (-)" else "Short-Term Debts (-)")

        if (cashText.isNotEmpty() || goldGramsText.isNotEmpty() || receivablesText.isNotEmpty() || debtsText.isNotEmpty()) {
            OutlinedButton(
                onClick = {
                    cashText = ""
                    goldGramsText = ""
                    receivablesText = ""
                    debtsText = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(if (isTr) "Alanları Temizle" else "Clear Fields")
            }
        }
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun SadaqahTrackerView(
    tracker: WorshipTrackerState,
    timeZoneId: String? = null,
    onAdd: (String, Double) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val isTr = strings.language == AppLanguage.TR
    var note by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    val total = tracker.sadaqahEntries.sumOf { it.amount }
    val nf = remember(isTr) {
        NumberFormat.getNumberInstance(if (isTr) Locale.forLanguageTag("tr-TR") else Locale.US).apply {
            maximumFractionDigits = 2
        }
    }
    val dateFormatter = remember(isTr) {
        DateTimeFormatter.ofPattern(
            "d MMM · HH:mm",
            if (isTr) Locale.forLanguageTag("tr-TR") else Locale.ENGLISH
        )
    }
    val zoneId = remember(timeZoneId) { resolveCityZoneId(timeZoneId) }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.totalRecordedSadaqahLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isTr) "${nf.format(total)} TL" else nf.format(total),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(strings.noteLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(strings.amountLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        val parsedAmount = amountText.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
        Button(
            enabled = parsedAmount > 0.0,
            onClick = {
                if (parsedAmount > 0.0) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAdd(note.ifBlank { strings.sadaqahDefaultNote }, parsedAmount)
                    note = ""
                    amountText = ""
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.addSadaqahLabel)
        }

        if (tracker.sadaqahEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.emptySadaqahMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tracker.sadaqahEntries, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isTr) "${nf.format(entry.amount)} TL" else nf.format(entry.amount),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "· ${Instant.ofEpochMilli(entry.timestamp).atZone(zoneId).format(dateFormatter)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDelete(entry.id)
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteLabel, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
