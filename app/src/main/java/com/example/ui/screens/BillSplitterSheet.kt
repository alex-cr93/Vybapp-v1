package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.BitmapMemoryCache
import com.example.core.MediaUtils
import com.example.data.model.ChatMessage
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.formatColones
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class BillSplitItemDraft(
    val id: Long,
    val label: String,
    val amountColones: Long,
    val assignee: String = ""
)

data class BillSplitCalculation(
    val subtotalColones: Long,
    val serviceTenPercentColones: Long,
    val totalColones: Long,
    val splitCount: Int,
    val perPersonColones: Long
)

object BillSplitCalculator {
    fun compute(
        subtotalColones: Long,
        includeServiceTenPercent: Boolean,
        splitCount: Int
    ): BillSplitCalculation {
        val safeSubtotal = subtotalColones.coerceAtLeast(0L)
        val safeSplit = splitCount.coerceIn(1, 20)
        val service = if (includeServiceTenPercent) (safeSubtotal * 0.10).roundToLong() else 0L
        val total = safeSubtotal + service
        val perPerson = if (safeSplit > 0) (total + safeSplit - 1) / safeSplit else total
        return BillSplitCalculation(
            subtotalColones = safeSubtotal,
            serviceTenPercentColones = service,
            totalColones = total,
            splitCount = safeSplit,
            perPersonColones = perPerson
        )
    }

    fun formatItemLine(item: BillSplitItemDraft, includeServiceTenPercent: Boolean): String {
        val adjusted = if (includeServiceTenPercent) {
            item.amountColones + (item.amountColones * 0.10).roundToLong()
        } else {
            item.amountColones
        }
        val cleanName = item.label.trim().ifBlank { "Consumo" }
        val cleanAssignee = item.assignee.trim()
        return if (cleanAssignee.isNotBlank()) {
            "$cleanName ($cleanAssignee) · ${formatColones(adjusted)}"
        } else {
            "$cleanName · ${formatColones(adjusted)}"
        }
    }
}

/**
 * Standalone matte dark "Dividir cuenta" bottom sheet for chats & groups.
 * Zero banking or SINPE integrations — pure social expense splitter with receipt photo,
 * equal or itemized split, and optional +10% Costa Rican service/tax toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillSplitterSheet(
    defaultSplitCount: Int,
    onDismiss: () -> Unit,
    onSendBillSplit: (
        title: String,
        subtotalColones: Long,
        includeServiceTenPercent: Boolean,
        splitCount: Int,
        itemBreakdown: List<String>,
        receiptPreviewData: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var splitModeItemized by remember { mutableStateOf(false) }
    var manualAmountRaw by remember { mutableStateOf("") }
    var splitCount by remember { mutableIntStateOf(defaultSplitCount.coerceIn(2, 20)) }
    var includeServiceTenPercent by remember { mutableStateOf(true) }

    // Itemized entries
    val items = remember { mutableStateListOf<BillSplitItemDraft>() }
    var newItemName by remember { mutableStateOf("") }
    var newItemPrice by remember { mutableStateOf("") }
    var newItemPerson by remember { mutableStateOf("") }

    // Optional receipt preview (zero-permission Android Photo Picker)
    var receiptPreviewData by remember { mutableStateOf<String?>(null) }
    var isProcessingReceipt by remember { mutableStateOf(false) }
    val receiptPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingReceipt = true
                val prepared = MediaUtils.prepareMediaPayload(context, uri)
                isProcessingReceipt = false
                if (prepared.isSuccess) {
                    receiptPreviewData = prepared.getOrNull()?.previewDataUri
                } else {
                    Toast.makeText(context, "No se pudo adjuntar la foto del recibo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val subtotalColones = if (splitModeItemized) {
        items.sumOf { it.amountColones }
    } else {
        manualAmountRaw.filter { it.isDigit() }.toLongOrNull() ?: 0L
    }
    val effectivePeopleCount = if (splitModeItemized) {
        val named = items.map { it.assignee.trim().lowercase() }.filter { it.isNotBlank() }.distinct().size
        maxOf(splitCount, named, 1).coerceIn(1, 20)
    } else {
        splitCount.coerceIn(1, 20)
    }
    val calc = BillSplitCalculator.compute(
        subtotalColones = subtotalColones,
        includeServiceTenPercent = includeServiceTenPercent,
        splitCount = effectivePeopleCount
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (vybColors.isDark) Color(0xFF141414) else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("bill_splitter_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = vybColors.sageContainer,
                        border = BorderStroke(1.dp, vybColors.sageGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = vybColors.sageGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Dividir cuenta",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Calcula y lleva el control entre compas",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                }
            }

            // Concept input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Concepto") },
                placeholder = { Text("Ej. Almuerzo, pizza o cafecito") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bill_split_title_input")
            )

            // Mode selector: Partes iguales vs Por ítem
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !splitModeItemized,
                    onClick = { splitModeItemized = false },
                    label = { Text("Partes iguales") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bill_split_mode_equal")
                )
                FilterChip(
                    selected = splitModeItemized,
                    onClick = { splitModeItemized = true },
                    label = { Text("Por ítem") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bill_split_mode_itemized")
                )
            }

            if (!splitModeItemized) {
                OutlinedTextField(
                    value = manualAmountRaw,
                    onValueChange = { manualAmountRaw = it.filter { c -> c.isDigit() }.take(9) },
                    label = { Text("Subtotal en colones (₡)") },
                    prefix = { Text("₡ ", style = VybMonoTabularStyle) },
                    placeholder = { Text("24000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = VybMonoTabularStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_split_amount_input")
                )
            } else {
                // Itemized adder
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vybColors.nestedSurface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Agregar consumos",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newItemName,
                                onValueChange = { newItemName = it.take(40) },
                                label = { Text("Ítem") },
                                placeholder = { Text("Casado") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = newItemPrice,
                                onValueChange = { newItemPrice = it.filter { c -> c.isDigit() }.take(8) },
                                label = { Text("₡ Monto") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                textStyle = VybMonoTabularStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newItemPerson,
                                onValueChange = { newItemPerson = it.take(28) },
                                label = { Text("Persona (opcional)") },
                                placeholder = { Text("Ana") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val price = newItemPrice.toLongOrNull() ?: 0L
                                    if (price > 0L) {
                                        items.add(
                                            BillSplitItemDraft(
                                                id = System.nanoTime(),
                                                label = newItemName.trim().ifBlank { "Ítem ${items.size + 1}" },
                                                amountColones = price,
                                                assignee = newItemPerson.trim()
                                            )
                                        )
                                        newItemName = ""
                                        newItemPrice = ""
                                        newItemPerson = ""
                                    }
                                },
                                enabled = (newItemPrice.toLongOrNull() ?: 0L) > 0L,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("bill_split_add_item_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Agregar ítem")
                            }
                        }

                        if (items.isNotEmpty()) {
                            HorizontalDivider(color = vybColors.hairlineBorder)
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.assignee.isNotBlank()) {
                                            Text(
                                                text = item.assignee,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatColones(item.amountColones),
                                        style = MaterialTheme.typography.bodyMedium.merge(VybMonoTabularStyle),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { items.remove(item) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Quitar ítem",
                                            tint = vybColors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // People stepper + 10% service toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personas",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Dividir entre $effectivePeopleCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { if (splitCount > 1) splitCount -= 1 },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .testTag("bill_split_minus_person")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Menos personas", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "$effectivePeopleCount",
                                style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { if (splitCount < 20) splitCount += 1 },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .testTag("bill_split_plus_person")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Más personas", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = vybColors.hairlineBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeServiceTenPercent = !includeServiceTenPercent },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Incluir +10% servicio / impuesto",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (includeServiceTenPercent && calc.serviceTenPercentColones > 0L) {
                                    "+${formatColones(calc.serviceTenPercentColones)} agregados"
                                } else {
                                    "Opcional según factura"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText
                            )
                        }
                        Switch(
                            checked = includeServiceTenPercent,
                            onCheckedChange = { includeServiceTenPercent = it },
                            modifier = Modifier.testTag("bill_split_service_switch")
                        )
                    }
                }
            }

            // Optional receipt photo via zero-permission Android Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        receiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingReceipt,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bill_split_attach_receipt_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isProcessingReceipt -> "Cargando foto..."
                            receiptPreviewData != null -> "Cambiar foto del recibo"
                            else -> "Adjuntar foto del recibo"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (receiptPreviewData != null) {
                    IconButton(
                        onClick = { receiptPreviewData = null },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Quitar recibo")
                    }
                }
            }

            receiptPreviewData?.let { dataUri ->
                val cached = remember(dataUri) { BitmapMemoryCache.getCached(dataUri, maxDim = 640) }
                val decoded by produceState(initialValue = cached, key1 = dataUri) {
                    value = cached ?: BitmapMemoryCache.decodeDataUriCached(dataUri, maxDim = 640)
                }
                val bmp = decoded ?: cached
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Foto de factura adjunta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }

            // Live Matte Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (vybColors.isDark) Color(0xFF181A1F) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                        Text(formatColones(calc.subtotalColones), style = MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle))
                    }
                    if (includeServiceTenPercent) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Servicio / impuesto (+10%)", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                            Text(formatColones(calc.serviceTenPercentColones), style = MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle))
                        }
                    }
                    HorizontalDivider(color = vybColors.hairlineBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("Total general", style = MaterialTheme.typography.labelMedium, color = vybColors.secondaryText)
                            Text(
                                text = formatColones(calc.totalColones),
                                style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Cada persona",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.sageGreen
                            )
                            Text(
                                text = formatColones(calc.perPersonColones),
                                style = MaterialTheme.typography.headlineSmall.merge(VybMonoTabularStyle),
                                fontWeight = FontWeight.ExtraBold,
                                color = vybColors.sageGreen
                            )
                        }
                    }
                }
            }

            VybPrimaryGradientButton(
                text = "Enviar división al chat",
                enabled = calc.subtotalColones > 0L,
                onClick = {
                    val breakdown = if (splitModeItemized) {
                        items.map { BillSplitCalculator.formatItemLine(it, includeServiceTenPercent) }
                    } else {
                        emptyList()
                    }
                    onSendBillSplit(
                        title.trim().ifBlank { "Cuenta compartida" },
                        calc.subtotalColones,
                        includeServiceTenPercent,
                        effectivePeopleCount,
                        breakdown,
                        receiptPreviewData
                    )
                },
                testTag = "bill_split_send_button",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

/**
 * Interactive matte dark chat card for "Dividir cuenta" (`messageType == "bill_split"`)
 * and backwards-compatible legacy `"sinpe"` docs — completely free of banking/SINPE buttons.
 */
@Composable
fun BillSplitChatCard(
    message: ChatMessage,
    currentUserId: String,
    onToggleSettled: () -> Unit,
    onOpenReceiptPreview: ((String) -> Unit)? = null
) {
    val vybColors = LocalVybColors.current
    val isLegacy = message.messageType == "sinpe"

    val title = (message.billSplitTitle ?: message.sinpeReason)?.takeIf { it.isNotBlank() }
        ?: "Cuenta compartida"
    val total = message.billSplitTotal ?: message.sinpeAmount ?: 0L
    val splitCount = (message.billSplitCount ?: message.sinpeSplitCount ?: 1L).toInt().coerceAtLeast(1)
    val perPerson = message.billSplitPerPerson ?: message.sinpePerPerson ?: total
    val includeService = message.billSplitIncludeService == true
    val settledUids = (message.billSplitSettledUids ?: message.sinpePaidByUids).orEmpty()
    val settledByMe = currentUserId in settledUids
    val isCompleted = (message.billSplitStatus == "completed") ||
        (isLegacy && message.sinpeStatus == "completed") ||
        settledUids.size >= splitCount
    val items = message.billSplitItems.orEmpty()
    val receiptPreview = message.billSplitReceiptPreview

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (vybColors.isDark) Color(0xFF141414) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (vybColors.isDark) 0.dp else 2.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) vybColors.sageGreen.copy(alpha = 0.6f) else vybColors.hairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .testTag("bill_split_card_${message.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = vybColors.sageContainer,
                        border = BorderStroke(1.dp, vybColors.sageGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = "Dividir cuenta",
                                tint = vybColors.sageGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "DIVIDIR CUENTA",
                            style = MaterialTheme.typography.labelMedium,
                            color = vybColors.sageGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Por ${message.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isCompleted) vybColors.sageContainer else vybColors.nestedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isCompleted) vybColors.sageGreen.copy(alpha = 0.55f) else vybColors.hairlineBorder
                    ),
                    modifier = Modifier.testTag("bill_split_status_${message.id}")
                ) {
                    Text(
                        text = if (isCompleted) "Saldada ✓" else "${settledUids.size}/$splitCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCompleted) vybColors.sageGreen else vybColors.secondaryText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            // Amount block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = formatColones(perPerson),
                        style = MaterialTheme.typography.headlineMedium.merge(VybMonoTabularStyle),
                        color = vybColors.sageGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = buildString {
                            append("c/u ($splitCount pers.) · Total ${formatColones(total)}")
                            if (includeService) append(" · +10% serv.")
                        },
                        style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                        color = vybColors.secondaryText
                    )
                }
            }

            // Optional receipt thumbnail (decoded off main thread via BitmapMemoryCache)
            if (!receiptPreview.isNullOrBlank()) {
                val cached = remember(receiptPreview) { BitmapMemoryCache.getCached(receiptPreview, maxDim = 640) }
                val decoded by produceState(initialValue = cached, key1 = receiptPreview) {
                    value = cached ?: BitmapMemoryCache.decodeDataUriCached(receiptPreview, maxDim = 640)
                }
                val bmp = decoded ?: cached
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Foto del recibo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = onOpenReceiptPreview != null) {
                                onOpenReceiptPreview?.invoke(receiptPreview)
                            }
                    )
                }
            }

            // Itemized breakdown if present
            if (items.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = vybColors.nestedSurface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items.take(8).forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Interactive checklist button
            Button(
                onClick = onToggleSettled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (settledByMe) vybColors.sageContainer else vybColors.sageGreen,
                    contentColor = if (settledByMe) vybColors.sageGreen else Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("bill_split_toggle_settled_${message.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (settledByMe) "Tu parte saldada ✓" else "Marcar mi parte saldada",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = formatMessageTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                    color = vybColors.secondaryText
                )
            }
        }
    }
}
