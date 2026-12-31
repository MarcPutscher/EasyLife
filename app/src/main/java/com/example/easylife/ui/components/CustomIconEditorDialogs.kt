package com.example.easylife.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.easylife.data.util.CustomIconStorage
import com.example.easylife.data.util.CustomIconWebSearch
import com.example.easylife.data.util.CustomSavedIcon
import com.example.easylife.data.util.WebIconCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * In-App-Web-Logo-Suche: sucht direkt nach Firmenlogos, App-Icons und Website-Icons
 * (Wikipedia, App Store DE & Website-Favicon). Nach dem Antippen öffnet sich direkt der
 * Format- & Zuschnitt-Editor zum dauerhaften Offline-Speichern.
 */
@Composable
fun WebIconSearchDialog(
    initialQuery: String = "",
    onDismiss: () -> Unit,
    onBitmapPicked: (bitmap: Bitmap, suggestedLabel: String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var queryText by remember { mutableStateOf(initialQuery.trim()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var candidates by remember { mutableStateOf<List<WebIconCandidate>>(emptyList()) }
    val loadedBitmaps = remember { mutableStateMapOf<String, Bitmap>() }
    var downloadingUrl by remember { mutableStateOf<String?>(null) }

    fun triggerSearch(q: String) {
        val clean = q.trim()
        if (clean.length < 2) {
            errorMessage = "Bitte mindestens 2 Zeichen eingeben (z. B. DVB, Kamps, Zoom oder dvb.de)."
            return
        }
        isSearching = true
        hasSearched = true
        errorMessage = null
        coroutineScope.launch {
            val res = CustomIconWebSearch.searchWebIcons(clean)
            isSearching = false
            res.onSuccess { list ->
                candidates = list
                if (list.isEmpty()) {
                    errorMessage = "Keine passenden Logos gefunden. Tipp: Firmenname oder Website (z. B. firma.de) probieren."
                }
            }.onFailure {
                candidates = emptyList()
                errorMessage = "Web-Suche fehlgeschlagen. Bitte Internetverbindung prüfen."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialQuery.trim().length >= 2) {
            triggerSearch(initialQuery)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text("Icon im Web suchen", fontWeight = FontWeight.Bold)
                    Text(
                        text = "Logo wählen & im nächsten Schritt zuschneiden",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = queryText,
                        onValueChange = {
                            queryText = it
                            errorMessage = null
                        },
                        placeholder = { Text("z. B. DVB, Kamps, Zoom, dvb.de") },
                        singleLine = true,
                        trailingIcon = if (queryText.isNotBlank()) {
                            {
                                IconButton(onClick = { queryText = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Leeren")
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch(queryText) }),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = !isSearching && queryText.trim().length >= 2,
                        onClick = { triggerSearch(queryText) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Suchen", modifier = Modifier.size(18.dp))
                    }
                }

                when {
                    isSearching -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Suche nach Logos & App-Icons...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    errorMessage != null -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    !hasSearched -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Gib einen Firmennamen, Laden oder eine Website (z. B. dvb.de) ein und tippe auf die Lupe. Nach der Auswahl wird das Bild dauerhaft offline gespeichert.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    candidates.isNotEmpty() -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(candidates, key = { it.imageUrl }) { candidate ->
                                val thumbState by produceState<Bitmap?>(
                                    initialValue = loadedBitmaps[candidate.imageUrl],
                                    key1 = candidate.imageUrl
                                ) {
                                    val cached = loadedBitmaps[candidate.imageUrl]
                                    if (cached != null) {
                                        value = cached
                                    } else {
                                        val fetched = CustomIconWebSearch.downloadBitmap(candidate.imageUrl)
                                        if (fetched != null) {
                                            loadedBitmaps[candidate.imageUrl] = fetched
                                        }
                                        value = fetched
                                    }
                                }
                                val isLoadingThis = downloadingUrl == candidate.imageUrl
                                val tileShape = RoundedCornerShape(10.dp)

                                Surface(
                                    shape = tileShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.clickable(enabled = !isLoadingThis) {
                                        val ready = thumbState ?: loadedBitmaps[candidate.imageUrl]
                                        if (ready != null) {
                                            onBitmapPicked(ready, candidate.title)
                                        } else {
                                            downloadingUrl = candidate.imageUrl
                                            coroutineScope.launch {
                                                val bmp = CustomIconWebSearch.downloadBitmap(candidate.imageUrl)
                                                downloadingUrl = null
                                                if (bmp != null) {
                                                    loadedBitmaps[candidate.imageUrl] = bmp
                                                    onBitmapPicked(bmp, candidate.title)
                                                } else {
                                                    errorMessage = "Dieses Bild konnte nicht geladen werden – bitte ein anderes wählen."
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.White,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                when {
                                                    isLoadingThis -> CircularProgressIndicator(
                                                        modifier = Modifier.size(20.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                    thumbState != null -> {
                                                        val imgBmp = remember(thumbState) { thumbState!!.asImageBitmap() }
                                                        Image(
                                                            bitmap = imgBmp,
                                                            contentDescription = candidate.title,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(3.dp)
                                                        )
                                                    }
                                                    else -> Icon(
                                                        imageVector = Icons.Default.BrokenImage,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = candidate.title,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = candidate.sourceLabel,
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

/**
 * Interaktiver Format- & Zuschnitt-Editor für eigene Icon-Bilder:
 * - Quadrat-Kachel-Vorschau (exaktes 128×128-App-Format) + 40dp-Echtgrößen-Vorschau
 * - Direkt mit Finger verschieben & zoomen + Zoom- & Innenrand-Regler + 90°-Drehen
 * - Hintergrundwahl (Weiß / Transparent) & freie Bezeichnung
 * - Speichert dauerhaft als kompaktes 128×128-WebP im internen App-Speicher (100 % offline)
 */
@Composable
fun CustomIconCropEditorDialog(
    sourceBitmap: Bitmap,
    initialLabel: String,
    existingKey: String? = null,
    onDismiss: () -> Unit,
    onSaved: (CustomSavedIcon) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val previewSizeDp = 172.dp
    val previewSizePx = with(LocalDensity.current) { previewSizeDp.toPx() }

    var labelText by remember(initialLabel) { mutableStateOf(initialLabel.take(32)) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetXFraction by remember { mutableFloatStateOf(0f) }
    var offsetYFraction by remember { mutableFloatStateOf(0f) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var paddingFraction by remember { mutableFloatStateOf(0.08f) }
    var whiteBackground by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    // Live-Vorschau exakt aus derselben Render-Funktion wie beim Speichern (100 % WYSIWYG!)
    val livePreviewBitmap: ImageBitmap = remember(
        sourceBitmap,
        zoom,
        offsetXFraction,
        offsetYFraction,
        rotationDegrees,
        paddingFraction,
        whiteBackground
    ) {
        CustomIconStorage.renderFormattedIconBitmap(
            source = sourceBitmap,
            zoom = zoom,
            offsetXFraction = offsetXFraction,
            offsetYFraction = offsetYFraction,
            rotationDegrees = rotationDegrees,
            paddingFraction = paddingFraction,
            whiteBackground = whiteBackground,
            outputSize = 192
        ).asImageBitmap()
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = if (existingKey != null) "Eigenes Icon bearbeiten" else "Icon-Format anpassen",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ziehe oder zoome das Bild direkt im Quadrat, bis es perfekt ins Icon-Format passt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )

                // Große interaktive Quadrat-Vorschau + 40dp-Listen-Vorschau daneben
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bigShape = RoundedCornerShape((previewSizeDp.value * 0.27f).dp)
                    Box(
                        modifier = Modifier
                            .size(previewSizeDp)
                            .clip(bigShape)
                            .background(Color.White)
                            .border(2.dp, MaterialTheme.colorScheme.primary, bigShape)
                            .pointerInput(previewSizePx) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(0.5f, 3.5f)
                                    offsetXFraction = (offsetXFraction + pan.x / previewSizePx).coerceIn(-0.6f, 0.6f)
                                    offsetYFraction = (offsetYFraction + pan.y / previewSizePx).coerceIn(-0.6f, 0.6f)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = livePreviewBitmap,
                            contentDescription = "Icon-Vorschau",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "In Liste",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val miniShape = RoundedCornerShape((40f * 0.27f).dp)
                        Surface(
                            shape = miniShape,
                            color = Color.White,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Image(
                                bitmap = livePreviewBitmap,
                                contentDescription = "Listen-Vorschau",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Aktionsleiste: 90° drehen, Hintergrund, Zurücksetzen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("90°", style = MaterialTheme.typography.labelSmall)
                    }
                    FilterChip(
                        selected = whiteBackground,
                        onClick = { whiteBackground = !whiteBackground },
                        label = {
                            Text(
                                text = if (whiteBackground) "Weißer HG" else "Transparent",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    IconButton(
                        onClick = {
                            zoom = 1f
                            offsetXFraction = 0f
                            offsetYFraction = 0f
                            rotationDegrees = 0
                            paddingFraction = 0.08f
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Zurücksetzen")
                    }
                }

                // Zoom-Regler
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Zoom", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${(zoom * 100).roundToInt()} %",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 0.5f..3.0f
                    )
                }

                // Innenrand-Regler (damit breite Logos sauber Luft haben oder quadratische voll ausfüllen)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Innenabstand (Rand)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${(paddingFraction * 100).roundToInt()} %",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = paddingFraction,
                        onValueChange = { paddingFraction = it },
                        valueRange = 0f..0.24f
                    )
                }

                // Bezeichnung für den Icon-Katalog
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it.take(32) },
                    label = { Text("Icon-Name") },
                    placeholder = { Text("z. B. DVB Dresden, Mein Bäcker") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    isSaving = true
                    coroutineScope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            val formatted = CustomIconStorage.renderFormattedIconBitmap(
                                source = sourceBitmap,
                                zoom = zoom,
                                offsetXFraction = offsetXFraction,
                                offsetYFraction = offsetYFraction,
                                rotationDegrees = rotationDegrees,
                                paddingFraction = paddingFraction,
                                whiteBackground = whiteBackground,
                                outputSize = 128
                            )
                            CustomIconStorage.saveCustomIcon(
                                context = context,
                                label = labelText,
                                formattedBitmap = formatted,
                                originalBitmap = sourceBitmap,
                                existingKey = existingKey
                            )
                        }
                        isSaving = false
                        onSaved(saved)
                    }
                }
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Als Icon speichern")
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
