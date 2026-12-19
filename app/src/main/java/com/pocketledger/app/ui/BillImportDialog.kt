package com.pocketledger.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ocr.BillFilterConfig
import com.pocketledger.app.ocr.BillRecognitionUiState
import com.pocketledger.app.ocr.CategoryAssignMode
import com.pocketledger.app.ocr.RecognizedBillItem
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillImportDialog(
    uiState: BillRecognitionUiState,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    onPickImages: () -> Unit,
    onOpenFilterSettings: () -> Unit,
    onConfirmImport: (items: List<RecognizedBillItem>, mode: CategoryAssignMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current

    var assignMode by remember { mutableStateOf(CategoryAssignMode.MANUAL) }
    var editableItems by remember(uiState.result) {
        mutableStateOf(uiState.result?.activeItems.orEmpty())
    }
    var skippedItems by remember(uiState.result) {
        mutableStateOf(uiState.result?.filteredItems.orEmpty())
    }
    var showSkippedPanel by remember(uiState.result) { mutableStateOf(false) }

    var editingAmountItem by remember { mutableStateOf<RecognizedBillItem?>(null) }
    var pickingCategoryItem by remember { mutableStateOf<RecognizedBillItem?>(null) }

    val selectedCount = remember(editableItems) {
        editableItems.count { it.selected && it.amountInCents > 0L }
    }

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = s.close)
                        }
                    },
                    title = {
                        Text(
                            text = s.billScanTitle,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        if (!uiState.isProcessing) {
                            IconButton(onClick = onOpenFilterSettings) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = s.billFilterSettingsBtn,
                                    tint = colors.brandAccent
                                )
                            }
                            if (uiState.result != null) {
                                TextButton(onClick = onPickImages) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(s.billScanReselect, maxLines = 1)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!uiState.isProcessing && uiState.result != null && editableItems.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val anySelected = editableItems.any { it.selected }
                                    editableItems = if (anySelected) {
                                        editableItems.map { it.copy(selected = false) }
                                    } else {
                                        editableItems.map { it.copy(selected = !it.isDuplicate) }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.heightIn(min = 46.dp)
                            ) {
                                val anySelected = editableItems.any { it.selected }
                                Text(
                                    text = if (anySelected) s.billScanDeselectAll else s.billScanSelectNonDup,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onConfirmImport(editableItems, assignMode) },
                                enabled = selectedCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                            ) {
                                Text(
                                    text = s.billScanImportBtn(selectedCount),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                    val currentResult = uiState.result
                    when {
                        uiState.isProcessing -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = colors.brandAccent,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = s.billScanProgress(
                                    uiState.progressCurrent.coerceAtLeast(1),
                                    uiState.progressTotal.coerceAtLeast(1)
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            val fraction = if (uiState.progressTotal > 0) {
                                (uiState.progressCurrent.toFloat() / uiState.progressTotal.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    currentResult == null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.DocumentScanner,
                                            contentDescription = null,
                                            tint = colors.brandAccent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = s.billScanIntroTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    if (!uiState.errorMessage.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.expense.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = uiState.errorMessage,
                                                color = colors.expense,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp)
                                            )
                                        }
                                    }

                                    IntroBulletRow(s.billScanIntroBullet1)
                                    IntroBulletRow(s.billScanIntroBullet2)
                                    IntroBulletRow(s.billScanIntroBullet3)

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Button(
                                        onClick = onPickImages,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = s.billScanPickImagesBtn,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onOpenFilterSettings,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = s.billFilterDialogTitle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    editableItems.isEmpty() && skippedItems.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = s.billScanEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.billScanEmptyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (currentResult.failedImageCount > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = s.billScanFailedImagesNotice(currentResult.failedImageCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.expense
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = onPickImages,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(s.billScanReselect)
                            }
                        }
                    }

                    else -> {
                        val batch = currentResult
                        val dupCount = editableItems.count { it.isDuplicate }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary strip
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.brandAccent.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = s.billScanSummaryLine(
                                                active = editableItems.size,
                                                dupCount = dupCount,
                                                filteredCount = skippedItems.size,
                                                overlapCount = batch.mergedOverlapCount
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.brandAccent
                                        )
                                        if (batch.failedImageCount > 0) {
                                            Text(
                                                text = s.billScanFailedImagesNotice(batch.failedImageCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.expense
                                            )
                                        }
                                    }
                                }
                            }

                            // Category assignment mode card (Mode 1 vs Mode 2)
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = s.billScanModeTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ModeOptionCard(
                                                selected = assignMode == CategoryAssignMode.MANUAL,
                                                title = s.billScanModeManualTitle,
                                                subtitle = s.billScanModeManualDesc,
                                                onClick = { assignMode = CategoryAssignMode.MANUAL },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ModeOptionCard(
                                                selected = assignMode == CategoryAssignMode.UNIFIED_BILL_SCAN,
                                                title = s.billScanModeUnifiedTitle,
                                                subtitle = s.billScanModeUnifiedDesc,
                                                onClick = { assignMode = CategoryAssignMode.UNIFIED_BILL_SCAN },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Collapsible skipped bank-card transfer / closed / full-refund panel
                            if (skippedItems.isNotEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showSkippedPanel = !showSkippedPanel }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.FilterAlt,
                                                        contentDescription = null,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = s.billScanSkippedBanner(skippedItems.size),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.textSecondary
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (showSkippedPanel) {
                                                        Icons.Filled.ExpandLess
                                                    } else {
                                                        Icons.Filled.ExpandMore
                                                    },
                                                    contentDescription = null,
                                                    tint = colors.textSecondary
                                                )
                                            }

                                            if (showSkippedPanel) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.End
                                                    ) {
                                                        TextButton(onClick = onOpenFilterSettings) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Tune,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(s.billFilterSettingsBtn)
                                                        }
                                                    }
                                                    skippedItems.forEach { skipped ->
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = colors.metricTileBg,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = skipped.rawDescription,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    val reasonText = skipped.filterReason?.let {
                                                                        s.billScanFilterReasonLabel(it)
                                                                    }.orEmpty()
                                                                    Text(
                                                                        text = "${Formatters.formatCents(skipped.amountInCents, currency = currency)} · ${Formatters.formatDateTime(skipped.timestamp)} · $reasonText",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = colors.textSecondary
                                                                    )
                                                                }
                                                                TextButton(
                                                                    onClick = {
                                                                        skippedItems = skippedItems.filterNot { it.id == skipped.id }
                                                                        editableItems = (listOf(
                                                                            skipped.copy(
                                                                                filterReason = null,
                                                                                selected = true
                                                                            )
                                                                        ) + editableItems).sortedByDescending { it.timestamp }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Filled.Restore,
                                                                        contentDescription = null,
                                                                        modifier = Modifier.size(15.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(3.dp))
                                                                    Text(s.billScanRestoreBtn)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Active items
                            items(editableItems, key = { it.id }) { item ->
                                RecognizedBillCard(
                                    item = item,
                                    assignMode = assignMode,
                                    onToggleSelect = { checked ->
                                        editableItems = editableItems.map {
                                            if (it.id == item.id) it.copy(selected = checked) else it
                                        }
                                    },
                                    onToggleType = {
                                        val nextType = if (item.type == TransactionEntity.TYPE_EXPENSE) {
                                            TransactionEntity.TYPE_INCOME
                                        } else {
                                            TransactionEntity.TYPE_EXPENSE
                                        }
                                        val nextCat = if (nextType == TransactionEntity.TYPE_EXPENSE) {
                                            expenseCategories.firstOrNull().orEmpty().ifBlank { "其他" }
                                        } else {
                                            incomeCategories.firstOrNull().orEmpty().ifBlank { "其他" }
                                        }
                                        editableItems = editableItems.map {
                                            if (it.id == item.id) {
                                                it.copy(type = nextType, manualCategory = nextCat)
                                            } else {
                                                it
                                            }
                                        }
                                    },
                                    onEditAmountClick = { editingAmountItem = item },
                                    onNoteChange = { newNote ->
                                        editableItems = editableItems.map {
                                            if (it.id == item.id) it.copy(note = newNote) else it
                                        }
                                    },
                                    onPickCategoryClick = { pickingCategoryItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Inline amount editor dialog supporting + - × ÷ = arithmetic
    editingAmountItem?.let { target ->
        AmountCalculatorEditDialog(
            item = target,
            onDismiss = { editingAmountItem = null },
            onSave = { newCents ->
                editableItems = editableItems.map {
                    if (it.id == target.id) it.copy(amountInCents = newCents) else it
                }
                editingAmountItem = null
            }
        )
    }

    // Quick category picker dialog for Mode 1
    pickingCategoryItem?.let { target ->
        val cats = if (target.type == TransactionEntity.TYPE_EXPENSE) {
            expenseCategories
        } else {
            incomeCategories
        }
        AlertDialog(
            onDismissRequest = { pickingCategoryItem = null },
            title = { Text(s.billScanPickCategoryTitle, fontWeight = FontWeight.Bold) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cats.forEach { cat ->
                        val selected = target.manualCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = {
                                editableItems = editableItems.map {
                                    if (it.id == target.id) it.copy(manualCategory = cat) else it
                                }
                                pickingCategoryItem = null
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Categories.iconFor(cat, target.type),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(s.categoryDisplayName(cat)) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingCategoryItem = null }) {
                    Text(s.close)
                }
            }
        )
    }
}

@Composable
private fun IntroBulletRow(text: String) {
    val colors = LocalLedgerColors.current
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = colors.brandAccent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLedgerColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.brandAccent.copy(alpha = 0.14f) else colors.metricTileBg,
        border = if (selected) BorderStroke(1.5.dp, colors.brandAccent) else null,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) colors.brandAccent else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun RecognizedBillCard(
    item: RecognizedBillItem,
    assignMode: CategoryAssignMode,
    onToggleSelect: (Boolean) -> Unit,
    onToggleType: () -> Unit,
    onEditAmountClick: () -> Unit,
    onNoteChange: (String) -> Unit,
    onPickCategoryClick: () -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    val isExpense = item.type == TransactionEntity.TYPE_EXPENSE
    val accentColor = if (isExpense) colors.expense else colors.income

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (item.isDuplicate) {
            BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.55f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row 1: checkbox + source badge + timestamp (no crowding on narrow phones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.selected,
                    onCheckedChange = onToggleSelect,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.metricTileBg
                ) {
                    Text(
                        text = s.billSourceLabel(item.source),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Formatters.formatDateTime(item.timestamp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Header Row 2: expense/income toggle + editable amount + edit hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleType)
                ) {
                    Text(
                        text = if (isExpense) s.expense else s.income,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.metricTileBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditAmountClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val signPrefix = if (isExpense) "-" else "+"
                        Text(
                            text = "$signPrefix${Formatters.formatCents(item.amountInCents, currency = currency)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = s.billScanTapAmountEdit,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Duplicate warning badge
            item.duplicateMatch?.let { dup ->
                val warnAmber = Color(0xFFD97706)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = warnAmber.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = warnAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = s.billScanDuplicateBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = warnAmber
                            )
                            Text(
                                text = s.billScanDuplicateDetail(
                                    Formatters.formatDateTime(dup.existingTimestamp),
                                    s.categoryDisplayName(dup.existingCategory),
                                    dup.existingNote
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Description / Note field
            OutlinedTextField(
                value = item.note,
                onValueChange = { if (it.length <= 120) onNoteChange(it) },
                label = { Text(s.billScanNoteLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Bottom category row (Mode 1 vs Mode 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (assignMode == CategoryAssignMode.MANUAL) {
                    FilterChip(
                        selected = true,
                        onClick = onPickCategoryClick,
                        leadingIcon = {
                            Icon(
                                imageVector = Categories.iconFor(item.manualCategory, item.type),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text("${s.categoryDisplayName(item.manualCategory)} · ${s.billScanTapToChangeCat}")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.16f),
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor
                        )
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.brandAccent.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Categories.iconFor(Categories.CATEGORY_BILL_RECOGNITION, item.type),
                                contentDescription = null,
                                tint = colors.brandAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = s.billScanUnifiedCategoryHint,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.brandAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountCalculatorEditDialog(
    item: RecognizedBillItem,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current

    var exprText by remember(item.id) {
        mutableStateOf(formatRawAmount(item.amountInCents))
    }

    val evaluated = remember(exprText) {
        AmountExpressionEvaluator.evaluateToCents(exprText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = s.billScanEditAmountTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = exprText,
                    onValueChange = { exprText = AmountExpressionEvaluator.sanitizeInput(it) },
                    prefix = { Text("${currency.symbol} ", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf('+' to "+", '-' to "-", '×' to "×", '÷' to "÷").forEach { (op, label) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.metricTileBg,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    exprText = AmountExpressionEvaluator.appendOperator(exprText, op)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.brandAccent.copy(alpha = 0.16f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val res = AmountExpressionEvaluator.evaluateToCents(exprText)
                                if (res != null) {
                                    exprText = formatRawAmount(res)
                                }
                            }
                    ) {
                        Text(
                            text = "=",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.brandAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }
                }

                Text(
                    text = if (evaluated != null) {
                        s.exprPreviewResult(Formatters.formatCents(evaluated, currency = currency))
                    } else {
                        s.exprIncomplete
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (evaluated != null) colors.brandAccent else colors.expense,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { evaluated?.let(onSave) },
                enabled = evaluated != null
            ) {
                Text(s.ok, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

private fun formatRawAmount(cents: Long): String {
    return if (cents % 100L == 0L) {
        (cents / 100L).toString()
    } else {
        String.format(Locale.US, "%.2f", cents / 100.0)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillFilterSettingsDialog(
    config: BillFilterConfig,
    onUpdateConfig: (BillFilterConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    var newKeyword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = s.billFilterDialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.billFilterDialogSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                FilterRuleToggleRow(
                    title = s.billFilterBankCardTitle,
                    description = s.billFilterBankCardDesc,
                    checked = config.filterBankCardTransfer,
                    onCheckedChange = { onUpdateConfig(config.copy(filterBankCardTransfer = it)) }
                )

                FilterRuleToggleRow(
                    title = s.billFilterWalletTitle,
                    description = s.billFilterWalletDesc,
                    checked = config.filterWalletMutualTransfer,
                    onCheckedChange = { onUpdateConfig(config.copy(filterWalletMutualTransfer = it)) }
                )

                FilterRuleToggleRow(
                    title = s.billFilterHuabeiTitle,
                    description = s.billFilterHuabeiDesc,
                    checked = config.filterHuabeiAndCreditRepay,
                    onCheckedChange = { onUpdateConfig(config.copy(filterHuabeiAndCreditRepay = it)) }
                )

                FilterRuleToggleRow(
                    title = s.billFilterClosedTitle,
                    description = s.billFilterClosedDesc,
                    checked = config.filterClosedOrFailed,
                    onCheckedChange = { onUpdateConfig(config.copy(filterClosedOrFailed = it)) }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                Text(
                    text = s.billFilterCustomKeywordsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newKeyword,
                        onValueChange = { if (it.length <= 24) newKeyword = it },
                        placeholder = { Text(s.billFilterCustomKeywordsPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val kw = newKeyword.trim()
                            if (kw.isNotEmpty() && config.customKeywords.none { it.equals(kw, ignoreCase = true) }) {
                                onUpdateConfig(config.copy(customKeywords = config.customKeywords + kw))
                                newKeyword = ""
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = s.add,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (config.customKeywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        config.customKeywords.forEach { kw ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = { Text(kw) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = s.delete,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                onUpdateConfig(
                                                    config.copy(customKeywords = config.customKeywords.filterNot { it == kw })
                                                )
                                            }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.done, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onResetDefaults) {
                Text(s.billFilterResetBtn)
            }
        }
    )
}

@Composable
private fun FilterRuleToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalLedgerColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.metricTileBg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
