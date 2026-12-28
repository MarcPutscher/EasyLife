package com.example.easylife.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.easylife.data.util.StylingColorToken
import com.example.easylife.data.util.StylingPreset
import com.example.easylife.data.util.StylingProfileConverter
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.viewmodel.StylingColorViewModel

private val QUICK_SWATCHES = listOf(
    "#1D5CC4", "#64A8FF", "#0D1526", "#0E7C74", "#00796B", "#1B6E3A",
    "#E5B84B", "#C2410C", "#C62828", "#673AB7", "#16161A", "#000000",
    "#F4F7FB", "#EEF7F4", "#F6F2FA", "#FFFFFF"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StylingColorScreen(
    onNavigateBack: () -> Unit,
    viewModel: StylingColorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingToken by remember { mutableStateOf<StylingColorToken?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Stylingprofile & Farben",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = { showResetConfirm = true }) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Standard wiederherstellen")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.activeProfileId > 0) {
                                    "Aktiv: Stylingprofil #${state.activeProfileId}"
                                } else if (state.isUsingCustomColors) {
                                    "Aktiv: Ungespeicherte Vorschau"
                                } else {
                                    "Aktiv: Material 3 Standard"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Änderungen wirken sich sofort live auf das App-Design aus und werden 1:1 im EasyLife-Stylingprofilformat gespeichert.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.saveIntoCurrentProfile() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.activeProfileId > 0) "Speichern" else "Profil anlegen")
                            }
                            if (state.activeProfileId > 0) {
                                OutlinedButton(
                                    onClick = { viewModel.saveAsNewProfile() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Als neu")
                                }
                            }
                        }
                    }
                }
            }

            // Gespeicherte Stylingprofile aus der Datenbank
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Gespeicherte Stylingprofile (${state.profiles.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.profiles.isEmpty()) {
                            Text(
                                text = "Noch keine eigenen Stylingprofile gespeichert. Wähle eine Vorlage oder passe Farben an und tippe auf 'Profil anlegen'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.profiles.forEach { profile ->
                                val parsed = remember(profile.colors) {
                                    StylingProfileConverter.deserialize(profile.colors)
                                }
                                val previewPrimary = StylingProfileConverter.parseHexToArgb(
                                    parsed[StylingProfileConverter.KEY_PRIMARY_ACCENT]
                                )?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                                val previewSecondary = StylingProfileConverter.parseHexToArgb(
                                    parsed[StylingProfileConverter.KEY_SECONDARY_ACCENT]
                                )?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary
                                val previewBg = StylingProfileConverter.parseHexToArgb(
                                    parsed[StylingProfileConverter.KEY_HOME_BACKGROUND]
                                )?.let { Color(it) } ?: MaterialTheme.colorScheme.background

                                val isActive = profile.id == state.activeProfileId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectProfile(profile.id) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(previewBg)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(previewPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(previewSecondary)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Stylingprofil #${profile.id}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = "${parsed.size} Farbwerte gespeichert",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActive) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Aktiv",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteProfile(profile.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Löschen",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // Kuratierte Schnell-Vorlagen mit Farbvorschau & Kontrast-Optimierung
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Schnell-Vorlagen (Themes)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { viewModel.resetToMaterialDefault() }) {
                                Text("Material 3 Standard")
                            }
                        }

                        StylingProfileConverter.presets.forEach { preset ->
                            PresetPreviewCard(
                                preset = preset,
                                onClick = { viewModel.applyPreset(preset) }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Farbwerte einzeln anpassen (Farbpicker & Hex)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(StylingProfileConverter.editableTokens, key = { it.key }) { token ->
                val hex = state.draftColors[token.key] ?: token.defaultHex
                val color = StylingProfileConverter.parseHexToArgb(hex)?.let { Color(it) }
                    ?: MaterialTheme.colorScheme.primary
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingToken = token }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = token.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${token.group} · $hex",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val tokenToEdit = editingToken
    if (tokenToEdit != null) {
        ColorPickerDialog(
            token = tokenToEdit,
            currentHex = state.draftColors[tokenToEdit.key] ?: tokenToEdit.defaultHex,
            onDismiss = { editingToken = null },
            onSelectHex = { hex ->
                viewModel.updateDraftColor(tokenToEdit.key, hex)
                editingToken = null
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Zurücksetzen") },
            text = { Text("Möchtest du wirklich auf das Standard Material-3-Farbschema zurücksetzen?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        viewModel.resetToMaterialDefault()
                    }
                ) {
                    Text("Zurücksetzen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
private fun PresetPreviewCard(
    preset: StylingPreset,
    onClick: () -> Unit
) {
    val bgColor = StylingProfileConverter.parseHexToArgb(
        preset.colors[StylingProfileConverter.KEY_HOME_BACKGROUND]
    )?.let { Color(it) } ?: MaterialTheme.colorScheme.background
    val cardColor = StylingProfileConverter.parseHexToArgb(
        preset.colors[StylingProfileConverter.KEY_HOME_CARD_BACKGROUND]
    )?.let { Color(it) } ?: MaterialTheme.colorScheme.surface
    val primaryColor = StylingProfileConverter.parseHexToArgb(
        preset.colors[StylingProfileConverter.KEY_PRIMARY_ACCENT]
    )?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val secondaryColor = StylingProfileConverter.parseHexToArgb(
        preset.colors[StylingProfileConverter.KEY_SECONDARY_ACCENT]
    )?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary
    val onCardText = Color(
        StylingProfileConverter.contrastingOnColorArgb(
            StylingProfileConverter.parseHexToArgb(preset.colors[StylingProfileConverter.KEY_HOME_CARD_BACKGROUND])
                ?: 0xFFFFFFFF.toInt()
        )
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini-Vorschau-Kachel (Hintergrund + Primär + Sekundär)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(secondaryColor)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = onCardText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = primaryColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (preset.isDark) "Dunkel" else "Hell",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = onCardText.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    token: StylingColorToken,
    currentHex: String,
    onDismiss: () -> Unit,
    onSelectHex: (String) -> Unit
) {
    val initialArgb = remember(currentHex) {
        StylingProfileConverter.parseHexToArgb(currentHex) ?: 0xFF1D5CC4.toInt()
    }
    val initialHsv = remember(initialArgb) { StylingProfileConverter.argbToHsv(initialArgb) }

    var hue by remember(currentHex) { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember(currentHex) { mutableFloatStateOf(initialHsv.second) }
    var value by remember(currentHex) { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember(currentHex) {
        mutableStateOf(StylingProfileConverter.argbToHex(initialArgb))
    }

    fun syncHexFromHsv(h: Float, s: Float, v: Float) {
        val argb = StylingProfileConverter.hsvToArgb(h, s, v)
        hexInput = StylingProfileConverter.argbToHex(argb)
    }

    val parsedColor = StylingProfileConverter.parseHexToArgb(hexInput)?.let { Color(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(token.label) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Visuelle 2D-Sättigungs-/Helligkeits-Farbfläche (HSV-Panel)
                val pureHueColor = Color(StylingProfileConverter.hsvToArgb(hue, 1f, 1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .pointerInput(hue) {
                            detectTapGestures { offset ->
                                val newS = (offset.x / size.width).coerceIn(0f, 1f)
                                val newV = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                                saturation = newS
                                value = newV
                                syncHexFromHsv(hue, newS, newV)
                            }
                        }
                        .pointerInput(hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val newS = (change.position.x / size.width).coerceIn(0f, 1f)
                                val newV = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                                saturation = newS
                                value = newV
                                syncHexFromHsv(hue, newS, newV)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.White, pureHueColor)
                            )
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black)
                            )
                        )
                        val cx = saturation.coerceIn(0f, 1f) * size.width
                        val cy = (1f - value.coerceIn(0f, 1f)) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 11.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // 2. Visueller Farbton-Regler (Hue 0°..360°)
                val hueGradientColors = remember {
                    listOf(
                        Color(0xFFFF0000),
                        Color(0xFFFFFF00),
                        Color(0xFF00FF00),
                        Color(0xFF00FFFF),
                        Color(0xFF0000FF),
                        Color(0xFFFF00FF),
                        Color(0xFFFF0000)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .pointerInput(saturation, value) {
                            detectTapGestures { offset ->
                                val newH = ((offset.x / size.width).coerceIn(0f, 1f)) * 359.9f
                                hue = newH
                                syncHexFromHsv(newH, saturation, value)
                            }
                        }
                        .pointerInput(saturation, value) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val newH = ((change.position.x / size.width).coerceIn(0f, 1f)) * 359.9f
                                hue = newH
                                syncHexFromHsv(newH, saturation, value)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.horizontalGradient(colors = hueGradientColors))
                        val hx = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 11.dp.toPx(),
                            center = Offset(hx, size.height / 2f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(hx, size.height / 2f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // 3. Synchronisierte Hex-Eingabe + Live-Farbvorschau
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(parsedColor ?: Color.Transparent)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { typed ->
                            hexInput = typed
                            val validArgb = StylingProfileConverter.parseHexToArgb(typed)
                            if (validArgb != null) {
                                val (h, s, v) = StylingProfileConverter.argbToHsv(validArgb)
                                hue = h
                                saturation = s
                                value = v
                            }
                        },
                        label = { Text("Hex-Farbe (z. B. #1D5CC4)") },
                        singleLine = true,
                        isError = parsedColor == null,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4. Schnell-Farbfelder (1-Tipp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_SWATCHES.forEach { swatchHex ->
                        val swatchArgb = StylingProfileConverter.parseHexToArgb(swatchHex)
                        val swatchColor = swatchArgb?.let { Color(it) } ?: Color.Gray
                        val isSelected = swatchHex.equals(hexInput.trim(), ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    BorderStroke(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                    ),
                                    CircleShape
                                )
                                .clickable {
                                    hexInput = swatchHex
                                    if (swatchArgb != null) {
                                        val (h, s, v) = StylingProfileConverter.argbToHsv(swatchArgb)
                                        hue = h
                                        saturation = s
                                        value = v
                                    }
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = StylingProfileConverter.normalizeHex(hexInput)
                    if (normalized != null) {
                        onSelectHex(normalized)
                    }
                },
                enabled = parsedColor != null
            ) {
                Text("Übernehmen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
