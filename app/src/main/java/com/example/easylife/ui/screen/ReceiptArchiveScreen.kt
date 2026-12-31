package com.example.easylife.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.util.ArchivedReceipt
import com.example.easylife.data.util.ReceiptArchiveFilter
import com.example.easylife.data.util.ReceiptArchiveStorage
import com.example.easylife.data.util.WarrantyStatus
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptArchiveScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        ReceiptArchiveStorage.ensureInitialized(context)
    }

    val allReceipts by ReceiptArchiveStorage.receipts.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ReceiptArchiveFilter.ALL) }
    var storageBytes by remember { mutableLongStateOf(0L) }
    var viewerReceipt by remember { mutableStateOf<ArchivedReceipt?>(null) }
    var editingReceipt by remember { mutableStateOf<ArchivedReceipt?>(null) }
    var showAddReceiptDialog by remember { mutableStateOf(false) }

    val nowMillis = remember(allReceipts.size) { System.currentTimeMillis() }

    LaunchedEffect(allReceipts) {
        storageBytes = withContext(Dispatchers.IO) {
            ReceiptArchiveStorage.totalStorageSizeBytes(context)
        }
    }

    val filteredReceipts = remember(allReceipts, searchQuery, activeFilter, nowMillis) {
        ReceiptArchiveStorage.filterAndSortReceipts(
            items = allReceipts,
            query = searchQuery,
            filter = activeFilter,
            nowMillis = nowMillis
        )
    }

    val activeWarrantyCount = remember(allReceipts, nowMillis) {
        allReceipts.count {
            val s = ReceiptArchiveStorage.evaluateWarrantyStatus(it, nowMillis)
            s == WarrantyStatus.ACTIVE || s == WarrantyStatus.EXPIRING_SOON
        }
    }
    val expiringSoonCount = remember(allReceipts, nowMillis) {
        allReceipts.count {
            ReceiptArchiveStorage.evaluateWarrantyStatus(it, nowMillis) == WarrantyStatus.EXPIRING_SOON
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Beleg- & Garantie-Archiv",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val removed = withContext(Dispatchers.IO) {
                                    val txIds = try {
                                        EasyLifeDatabase.getDatabase(context)
                                            .transaktionDao()
                                            .getAllTransaktionen()
                                            .map { it.id }
                                            .toSet()
                                    } catch (_: Exception) {
                                        null
                                    }
                                    ReceiptArchiveStorage.cleanupOrphanedFiles(context, txIds)
                                }
                                storageBytes = withContext(Dispatchers.IO) {
                                    ReceiptArchiveStorage.totalStorageSizeBytes(context)
                                }
                                snackbarHostState.showSnackbar(
                                    if (removed > 0) "$removed verwaiste Datei(en) bereinigt."
                                    else "Archiv ist bereits sauber."
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = "Archiv aufräumen")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddReceiptDialog = true }) {
                Icon(Icons.Default.AddAPhoto, contentDescription = "Beleg hinzufügen")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary", contentType = "summary") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${allReceipts.size} gespeicherte Belege",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "100 % offline als WebP • ${ReceiptArchiveStorage.formatStorageSize(storageBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArchiveMetricPill(
                                label = "Aktive Garantien",
                                value = activeWarrantyCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            ArchiveMetricPill(
                                label = "Bald ablaufend",
                                value = expiringSoonCount.toString(),
                                highlightWarning = expiringSoonCount > 0,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "search_filter", contentType = "controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Händler, Zweck, Betrag oder Notiz suchen...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReceiptArchiveFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }
            }

            if (filteredReceipts.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (allReceipts.isEmpty()) "Noch keine Belege archiviert"
                                else "Keine Belege für diesen Filter gefunden",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tippe unten auf das Kamera-Symbol oder aktiviere beim Kassenbon-Scannen „Foto im Beleg-Archiv speichern“.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredReceipts,
                    key = { it.id },
                    contentType = { "receipt_card" }
                ) { receipt ->
                    ArchivedReceiptCard(
                        receipt = receipt,
                        nowMillis = nowMillis,
                        onClick = { viewerReceipt = receipt }
                    )
                }
            }
        }
    }

    viewerReceipt?.let { current ->
        ReceiptFullscreenViewerDialog(
            receipt = current,
            nowMillis = nowMillis,
            onDismiss = { viewerReceipt = null },
            onShare = {
                val ok = ReceiptArchiveStorage.shareReceipt(context, current)
                if (!ok) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Beleg-Datei konnte nicht geteilt werden.")
                    }
                }
            },
            onEdit = {
                viewerReceipt = null
                editingReceipt = current
            },
            onDelete = {
                viewerReceipt = null
                ReceiptArchiveStorage.deleteReceipt(context, current.id)
                scope.launch {
                    snackbarHostState.showSnackbar("Beleg „${current.title}“ gelöscht.")
                }
            }
        )
    }

    editingReceipt?.let { toEdit ->
        ReceiptMetaEditDialog(
            receipt = toEdit,
            onDismiss = { editingReceipt = null },
            onSave = { updated ->
                ReceiptArchiveStorage.updateReceiptMeta(context, updated)
                editingReceipt = null
                scope.launch {
                    snackbarHostState.showSnackbar("Belegdaten aktualisiert.")
                }
            }
        )
    }

    if (showAddReceiptDialog) {
        AddReceiptToArchiveDialog(
            initialTitle = "",
            initialZweck = "",
            initialAmount = "",
            initialDateMillis = System.currentTimeMillis(),
            transaktionId = null,
            onDismiss = { showAddReceiptDialog = false },
            onSaved = { saved ->
                showAddReceiptDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Beleg „${saved.title}“ im Archiv gespeichert.")
                }
            }
        )
    }
}

@Composable
private fun ArchiveMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightWarning: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlightWarning) Color(0xFFFFF3E0)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightWarning) Color(0xFFE65100)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlightWarning) Color(0xFFE65100)
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ArchivedReceiptCard(
    receipt: ArchivedReceipt,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(receipt.fileName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(receipt.fileName) {
        thumb = withContext(Dispatchers.IO) {
            ReceiptArchiveStorage.loadThumbnail(context, receipt.fileName)
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }
    val status = remember(receipt, nowMillis) {
        ReceiptArchiveStorage.evaluateWarrantyStatus(receipt, nowMillis)
    }
    val expiryMillis = remember(receipt) {
        ReceiptArchiveStorage.calculateWarrantyExpiryMillis(
            receipt.purchaseDateMillis,
            receipt.warrantyMonths
        )
    }
    val daysLeft = remember(receipt, nowMillis) {
        ReceiptArchiveStorage.daysUntilWarrantyExpiry(receipt, nowMillis)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val img = thumb
                if (img != null) {
                    Image(
                        bitmap = img,
                        contentDescription = receipt.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    TransactionIconBadge(
                        zweck = receipt.zweckName.ifBlank { receipt.title },
                        notiz = receipt.title,
                        isExpense = true,
                        size = 42.dp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = receipt.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (receipt.amountText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = discreteEuroText(receipt.amountText),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val subLine = buildString {
                    append(dateFormatter.format(Date(receipt.purchaseDateMillis)))
                    if (receipt.zweckName.isNotBlank()) {
                        append(" • ")
                        append(receipt.zweckName)
                    }
                }
                Text(
                    text = subLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (status != WarrantyStatus.NONE && expiryMillis != null) {
                    val (bg, fg, badgeText) = when (status) {
                        WarrantyStatus.ACTIVE -> Triple(
                            Color(0xFFE8F5E9),
                            Color(0xFF1B5E20),
                            "Garantie bis ${dateFormatter.format(Date(expiryMillis))}"
                        )
                        WarrantyStatus.EXPIRING_SOON -> Triple(
                            Color(0xFFFFF3E0),
                            Color(0xFFE65100),
                            "Läuft bald ab (${daysLeft ?: 0} Tage)"
                        )
                        WarrantyStatus.EXPIRED -> Triple(
                            Color(0xFFFFEBEE),
                            Color(0xFFC62828),
                            "Garantie abgelaufen (${dateFormatter.format(Date(expiryMillis))})"
                        )
                        WarrantyStatus.NONE -> Triple(Color.Transparent, Color.Unspecified, "")
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = fg,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptFullscreenViewerDialog(
    receipt: ArchivedReceipt,
    nowMillis: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var fullImage by remember(receipt.fileName) { mutableStateOf<ImageBitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(receipt.fileName) {
        fullImage = withContext(Dispatchers.IO) {
            ReceiptArchiveStorage.loadFullImage(context, receipt.fileName)
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }
    val expiryMillis = remember(receipt) {
        ReceiptArchiveStorage.calculateWarrantyExpiryMillis(
            receipt.purchaseDateMillis,
            receipt.warrantyMonths
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF101318)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            text = receipt.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val maskedAmount = discreteEuroText(receipt.amountText)
                        val info = buildString {
                            append(dateFormatter.format(Date(receipt.purchaseDateMillis)))
                            if (receipt.amountText.isNotBlank()) append(" • $maskedAmount")
                            if (expiryMillis != null) {
                                append(" • Garantie bis ${dateFormatter.format(Date(expiryMillis))}")
                            }
                        }
                        Text(
                            text = info,
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        }) {
                            Icon(Icons.Default.ZoomOutMap, contentDescription = "Zoom zurücksetzen", tint = Color.White)
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Default.Share, contentDescription = "Teilen", tint = Color.White)
                        }
                        if (onEdit != null) {
                            IconButton(onClick = onEdit) {
                                Icon(Icons.Default.Edit, contentDescription = "Bearbeiten", tint = Color.White)
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = Color(0xFFFF8A80))
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = if (nextScale > 1f) {
                                    offset + pan
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = fullImage
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = receipt.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    } else {
                        Text(
                            text = "Belegbild wird geladen oder fehlt...",
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                if (receipt.note.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Notiz: ${receipt.note}",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Beleg löschen?") },
            text = { Text("Der archivierte Beleg „${receipt.title}“ wird dauerhaft vom Gerät entfernt.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Löschen")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
fun AddReceiptToArchiveDialog(
    initialTitle: String,
    initialZweck: String,
    initialAmount: String,
    initialDateMillis: Long,
    transaktionId: Int?,
    onDismiss: () -> Unit,
    onSaved: (ArchivedReceipt) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(initialTitle) }
    var zweck by remember { mutableStateOf(initialZweck) }
    var amount by remember { mutableStateOf(initialAmount) }
    var warrantyMonths by remember { mutableIntStateOf(24) }
    var note by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            errorText = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            selectedUri = pendingCameraUri
            errorText = null
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Beleg archivieren", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val camUri = ReceiptArchiveStorage.createTempCameraUri(context)
                            pendingCameraUri = camUri
                            cameraLauncher.launch(camUri)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kamera")
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(arrayOf("image/*", "application/pdf"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galerie / PDF")
                    }
                }

                if (selectedUri != null) {
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Beleg-Datei ausgewählt (wird platzsparend als WebP gespeichert)",
                            color = Color(0xFF1B5E20),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titel / Händler / Gerät") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = zweck,
                    onValueChange = { zweck = it },
                    label = { Text("Zweck / Kategorie (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Betrag (z. B. 129,99 €)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Garantie-Laufzeit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Keine", 12 to "12 Mon.", 24 to "24 Mon.", 36 to "36 Mon.", 60 to "60 Mon.").forEach { (months, label) ->
                        FilterChip(
                            selected = warrantyMonths == months,
                            onClick = { warrantyMonths = months },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz / Seriennummer (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving && selectedUri != null,
                onClick = {
                    val uri = selectedUri ?: return@Button
                    isSaving = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            ReceiptArchiveStorage.saveReceiptFromUri(
                                context = context,
                                uri = uri,
                                title = title,
                                zweckName = zweck,
                                amountText = amount,
                                purchaseDateMillis = initialDateMillis,
                                warrantyMonths = warrantyMonths,
                                transaktionId = transaktionId,
                                note = note
                            )
                        }
                        isSaving = false
                        if (saved != null) {
                            onSaved(saved)
                        } else {
                            errorText = "Die ausgewählte Datei konnte nicht als Beleg gespeichert werden."
                        }
                    }
                }
            ) {
                Text(if (isSaving) "Speichere..." else "Speichern")
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
private fun ReceiptMetaEditDialog(
    receipt: ArchivedReceipt,
    onDismiss: () -> Unit,
    onSave: (ArchivedReceipt) -> Unit
) {
    var title by remember { mutableStateOf(receipt.title) }
    var zweck by remember { mutableStateOf(receipt.zweckName) }
    var amount by remember { mutableStateOf(receipt.amountText) }
    var warrantyMonths by remember { mutableIntStateOf(receipt.warrantyMonths) }
    var note by remember { mutableStateOf(receipt.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Belegdaten bearbeiten", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titel / Händler") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = zweck,
                    onValueChange = { zweck = it },
                    label = { Text("Zweck / Kategorie") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Betrag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Garantie-Laufzeit",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Keine", 12 to "12 Mon.", 24 to "24 Mon.", 36 to "36 Mon.", 60 to "60 Mon.").forEach { (months, label) ->
                        FilterChip(
                            selected = warrantyMonths == months,
                            onClick = { warrantyMonths = months },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz / Seriennummer") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        receipt.copy(
                            title = title,
                            zweckName = zweck,
                            amountText = amount,
                            warrantyMonths = warrantyMonths,
                            note = note
                        )
                    )
                }
            ) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

/**
 * Kompakte Beleg- & Garantie-Sektion für die Einbindung direkt in den Buchungsdetails
 * (`EditTransactionBottomSheet`).
 */
@Composable
fun TransactionReceiptAttachmentSection(
    transaktionId: Int,
    defaultTitle: String,
    defaultZweck: String,
    defaultAmountText: String,
    purchaseDateMillis: Long
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        ReceiptArchiveStorage.ensureInitialized(context)
    }
    val allReceipts by ReceiptArchiveStorage.receipts.collectAsState()
    val linked = remember(allReceipts, transaktionId) {
        allReceipts.filter { it.transaktionId == transaktionId }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var viewingReceipt by remember { mutableStateOf<ArchivedReceipt?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (linked.isEmpty()) "Beleg & Garantie"
                        else "Angehängte Belege (${linked.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = { showAddDialog = true }) {
                    Text("+ Beleg anhängen")
                }
            }

            linked.forEach { receipt ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewingReceipt = receipt }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = receipt.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val warrantyInfo = if (receipt.warrantyMonths > 0) {
                                "${receipt.warrantyMonths} Monate Garantie"
                            } else {
                                "Tippen für Vollbild & Teilen"
                            }
                            Text(
                                text = warrantyInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReceiptToArchiveDialog(
            initialTitle = defaultTitle,
            initialZweck = defaultZweck,
            initialAmount = defaultAmountText,
            initialDateMillis = purchaseDateMillis,
            transaktionId = transaktionId,
            onDismiss = { showAddDialog = false },
            onSaved = { showAddDialog = false }
        )
    }

    viewingReceipt?.let { current ->
        ReceiptFullscreenViewerDialog(
            receipt = current,
            onDismiss = { viewingReceipt = null },
            onShare = { ReceiptArchiveStorage.shareReceipt(context, current) },
            onDelete = {
                viewingReceipt = null
                ReceiptArchiveStorage.deleteReceipt(context, current.id)
            }
        )
    }
}
