package com.example.easylife.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.util.HelpArticle
import com.example.easylife.data.util.HelpCategory
import com.example.easylife.data.util.HelpDemoType
import com.example.easylife.data.util.HelpGuideRepository
import com.example.easylife.ui.components.EasyLifeTopBar
import java.util.Locale

@Composable
fun HelpGuideScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<HelpCategory?>(null) }
    var expandedArticleId by remember { mutableStateOf<String?>(null) }

    val filteredArticles = remember(searchQuery, selectedCategory) {
        HelpGuideRepository.searchArticles(
            query = searchQuery,
            category = selectedCategory
        )
    }

    val groupedArticles = remember(filteredArticles, searchQuery) {
        if (searchQuery.isNotBlank()) {
            // Bei aktiver Suche nach Relevanz-Score sortiert anzeigen
            listOf(null to filteredArticles)
        } else {
            HelpCategory.entries.mapNotNull { category ->
                val list = filteredArticles.filter { it.category == category }
                if (list.isNotEmpty()) category to list else null
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Anleitung & Hilfe",
                subtitle = "· ${filteredArticles.size} Themen",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Echtzeit-Suchleiste
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) {
                            val top = HelpGuideRepository.searchArticles(it, selectedCategory).firstOrNull()
                            expandedArticleId = top?.id
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Suche z. B. Quersuche, Dauerauftrag, Backup...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Suchen") },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // 2. Schnell-Chips für häufige Themen & Synonyme
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Häufig gesucht",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(HelpGuideRepository.quickChips) { chip ->
                            val isSelected = searchQuery.equals(chip, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) {
                                        searchQuery = ""
                                    } else {
                                        searchQuery = chip
                                        selectedCategory = null
                                        val top = HelpGuideRepository.searchArticles(chip).firstOrNull()
                                        expandedArticleId = top?.id
                                    }
                                },
                                label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // 3. Themen-Kategorie-Filter
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Alle Bereiche") }
                        )
                    }
                    items(HelpCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            label = { Text(category.title) }
                        )
                    }
                }
            }

            // 4. Suchergebnisse / Gruppierte Hilfe-Karten
            if (filteredArticles.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Kein passender Hilfe-Artikel gefunden",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Probiere ein anderes Stichwort wie 'Quersuche', 'Budget', 'Umbuchung' oder 'Backup'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = {
                                searchQuery = ""
                                selectedCategory = null
                            }) {
                                Text("Alle Themen anzeigen")
                            }
                        }
                    }
                }
            } else {
                groupedArticles.forEach { (category, articles) ->
                    if (category != null) {
                        item(key = "header_${category.name}") {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                            )
                        }
                    } else if (searchQuery.isNotBlank()) {
                        item(key = "search_results_header") {
                            Text(
                                text = "${articles.size} Treffer für „$searchQuery“",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )
                        }
                    }

                    items(articles, key = { it.id }) { article ->
                        val isExpanded = expandedArticleId == article.id
                        HelpArticleCard(
                            article = article,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedArticleId = if (isExpanded) null else article.id
                            },
                            onJumpToFeature = { route -> onNavigateToRoute(route) }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun HelpArticleCard(
    article: HelpArticle,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onJumpToFeature: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 3.dp else 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Kopfzeile der Karte
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = article.category.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isExpanded) {
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Einklappen" else "Ausklappen",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Ausgeklappter Detailbereich: Erklärung, Beispiel, Pfad, Interaktive Live-Demo, Direkt-Sprung
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()

                    // 1. Kurze Erklärung
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 2. Konkretes Alltags-Beispiel
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Alltags-Beispiel",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = article.example,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // 3. Wo finde ich das? (Navigations-Pfad Badge)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = "Wo finde ich das?",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = article.navigationPath,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 4. Interaktive Compose-Vorschau / Live-Mini-Demo
                    InteractiveDemoContainer(demoType = article.demoType)

                    // 5. Direkt dorthin springen
                    val route = article.targetRoute
                    if (route != null) {
                        Button(
                            onClick = { onJumpToFeature(route) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(article.targetButtonLabel ?: "Direkt dorthin springen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveDemoContainer(demoType: HelpDemoType) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Interaktive Vorschau (antippen zum Ausprobieren)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when (demoType) {
                HelpDemoType.HOME_SALDO_PERIOD -> DemoHomeSaldoAndPeriod()
                HelpDemoType.BUDGET_SWIPE_MINI -> DemoBudgetSwipePager()
                HelpDemoType.SINGLE_BOOKING_ZWECK -> DemoSingleBookingZweck()
                HelpDemoType.COMPLEMENTARY_BOOKING -> DemoComplementaryBooking()
                HelpDemoType.RECURRING_CREATE -> DemoRecurringCreate()
                HelpDemoType.RECURRING_MODES_DIRTY -> DemoRecurringModesDirty()
                HelpDemoType.TIMESPANE_SHIFT -> DemoTimespaneShift()
                HelpDemoType.SEARCH_QUERSUCHE -> DemoSearchQuersuche()
                HelpDemoType.CALCULATOR_DEMO -> DemoCalculator()
                HelpDemoType.BALANCE_PROFILE_BUCKETS -> DemoBalanceBuckets()
                HelpDemoType.BALANCE_CHARTS_PDF -> DemoBalanceBuckets()
                HelpDemoType.COMPARE_DRILLDOWN -> DemoCompareDrilldown()
                HelpDemoType.TRASH_AND_NOTIFICATIONS -> DemoTrashRecovery()
                HelpDemoType.BACKUP_PREVIEW_SHARE -> DemoBackupPreviewShare()
                HelpDemoType.STYLING_PICKER -> DemoStylingThemeSwitch()
            }
        }
    }
}

@Composable
private fun DemoHomeSaldoAndPeriod() {
    var showEnvelope by remember { mutableStateOf(false) }
    val months = listOf("Nov 2026", "Dez 2026", "Jan 2027")
    var monthIdx by remember { mutableIntStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showEnvelope = !showEnvelope }
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Stand", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (showEnvelope) "Tippen zum Einklappen" else "Antippen für Briefumschlag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("1.420,50 €", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }
                AnimatedVisibility(visible = showEnvelope) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Mail, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Briefumschlag", style = MaterialTheme.typography.labelSmall)
                        }
                        Text("350,00 €", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                onClick = { if (monthIdx > 0) monthIdx-- },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
            }
            Text(
                text = months[monthIdx],
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            IconButton(
                onClick = { if (monthIdx < months.lastIndex) monthIdx++ },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DemoBudgetSwipePager() {
    val demoBudgets = listOf(
        Triple("Monat (ohne Miete)", 0.64f, "Rest: 216,00 €"),
        Triple("Einkaufen", 0.92f, "Rest: 28,00 €"),
        Triple("Freizeit", 1.0f, "Über: 15,00 €")
    )
    val pagerState = rememberPagerState(pageCount = { demoBudgets.size })

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val (name, frac, restText) = demoBudgets[page]
            val color = when {
                frac >= 1f -> Color(0xFFC62828)
                frac >= 0.85f -> Color(0xFFEF6C00)
                else -> Color(0xFF2E7D32)
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${(frac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        color = color,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Text(restText, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Wischen → ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            repeat(demoBudgets.size) { idx ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(if (pagerState.currentPage == idx) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (pagerState.currentPage == idx) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                )
            }
        }
    }
}

@Composable
private fun DemoSingleBookingZweck() {
    var isIncome by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Neuer Zweck", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            FilterChip(
                selected = isIncome,
                onClick = { isIncome = !isIncome },
                label = {
                    Text(
                        if (isIncome) "Einnahme (+)" else "Ausgabe (−)",
                        color = if (isIncome) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            )
        }
    }
}

@Composable
private fun DemoComplementaryBooking() {
    var enabled by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gegenbuchung (Umbuchung)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1. Bargeldabhebung (Konto)", style = MaterialTheme.typography.labelSmall)
                    Text("-100,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                }
                AnimatedVisibility(visible = enabled) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("2. Bareinzahlung (Gegenseite)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text("+100,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoRecurringCreate() {
    var useEndDate by remember { mutableStateOf(true) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = !useEndDate,
            onClick = { useEndDate = false },
            label = { Text("12x Monatlich") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = useEndDate,
            onClick = { useEndDate = true },
            label = { Text("Bis Enddatum") },
            modifier = Modifier.weight(1f)
        )
    }
    Text(
        text = if (useEndDate) {
            "Erzeugt automatisch alle Termine bis zum gewählten Enddatum (Option 3)."
        } else {
            "Erzeugt genau 12 monatliche Termine ab Startdatum."
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun DemoRecurringModesDirty() {
    val modes = listOf("Nur diesen", "Ganze Serie", "Ab Datum")
    var selected by remember { mutableIntStateOf(1) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            modes.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val info = when (selected) {
            0 -> "Ändert nur diese einzelne Buchung; übrige Termine bleiben unberührt."
            1 -> "Dirty-Field-Tracking: Nur deine geänderten Felder werden für alle Termine übernommen – alte Beträge bleiben geschützt!"
            else -> "Übernimmt geänderte Felder ab dem gewählten Termin für alle zukünftigen Buchungen."
        }
        Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoTimespaneShift() {
    var shiftDays by remember { mutableIntStateOf(0) }
    val baseDay = 10
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SuggestionChip(onClick = { shiftDays -= 7 }, label = { Text("-7 d") })
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Neuer Termin: ${baseDay + shiftDays}.12.2026",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Versatz: ${if (shiftDays >= 0) "+$shiftDays" else "$shiftDays"} Tage",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        SuggestionChip(onClick = { shiftDays += 7 }, label = { Text("+7 d") })
    }
}

@Composable
private fun DemoSearchQuersuche() {
    var quersucheOn by remember { mutableStateOf(true) }
    val infiniteTransition = rememberInfiniteTransition(label = "arrowPulse")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowOffset"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (quersucheOn) "Quersuche: 'Miete'" else "Nur Dez 2026: 'Miete'",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .offset(x = arrowOffset.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = if (quersucheOn) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (quersucheOn) "Quersuche AN → 12 Treffer (alle Monate)" else "Quersuche AUS → 1 Treffer (nur Dez)",
                style = MaterialTheme.typography.labelSmall,
                color = if (quersucheOn) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = quersucheOn, onCheckedChange = { quersucheOn = it })
        }
    }
}

@Composable
private fun DemoCalculator() {
    val demoRows = listOf("Einkauf" to -42.50, "Tanken" to -65.00, "Erstattung" to 25.00)
    val selectedIndices = remember { mutableStateListOf(0, 1) }
    val sum = selectedIndices.sumOf { demoRows[it].second }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        demoRows.forEachIndexed { idx, (name, amount) ->
            val inCalc = idx in selectedIndices
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (inCalc) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface
                    )
                    .clickable {
                        if (inCalc) selectedIndices.remove(idx) else selectedIndices.add(idx)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (inCalc) Icons.Default.Remove else Icons.Default.Add,
                        contentDescription = null,
                        tint = if (inCalc) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(name, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = String.format(Locale.GERMANY, "%.2f €", amount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = "Live-Rechensumme (${selectedIndices.size}): ${String.format(Locale.GERMANY, "%.2f €", sum)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (sum >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
        )
    }
}

@Composable
private fun DemoBalanceBuckets() {
    val buckets = listOf("Konto", "Bar", "Briefumschlag", "Ignorieren")
    var chosen by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(buckets.indices.toList()) { idx ->
                FilterChip(
                    selected = chosen == idx,
                    onClick = { chosen = idx },
                    label = { Text(buckets[idx], style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        val explanation = when (chosen) {
            0 -> "Zählt zu Rest Konto → fließt ins Gesamt-Restgeld ein."
            1 -> "Zählt zu Rest Bar → fließt ins Gesamt-Restgeld ein."
            2 -> "Wird separat als Briefumschlag ausgewiesen (nicht im Gesamt-Restgeld)."
            else -> "Wird in Bilanz & Vergleich vollständig ausgeblendet."
        }
        Text(explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoCompareDrilldown() {
    var stage by remember { mutableIntStateOf(1) } // 1 = Kategorie->Zwecke, 2 = Zweck->Buchungen
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { stage = if (stage == 1) 2 else 1 }
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Miete (Stufe 1: Anteil)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("70,6 % · -610 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
            }
            LinearProgressIndicator(
                progress = { 0.706f },
                color = Color(0xFF1565C0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            AnimatedVisibility(visible = stage == 2) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Stufe 2: 01.12.2026 · Miete Dez", style = MaterialTheme.typography.labelSmall)
                        Text("-610,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                }
            }
            Text(
                text = if (stage == 1) "Tippen → Einzelbuchungen aufklappen" else "Tippen → Einzelbuchungen einklappen",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DemoTrashRecovery() {
    var restored by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (restored) "Wiederhergestellt!" else "Gelöschte Buchung (Einkauf)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (restored) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (restored) "Ist wieder auf der Startseite sichtbar." else "Tippe auf den Pfeil zum Zurückholen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { restored = !restored },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (restored) Icons.Default.Delete else Icons.Default.Restore,
                    contentDescription = null,
                    tint = if (restored) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
private fun DemoBackupPreviewShare() {
    var activeAction by remember { mutableIntStateOf(0) }
    val hints = listOf(
        "Exportiert EasyLife.db inkl. WAL-Checkpoint in deinen Wunschordner.",
        "Zeigt Buchungszahl, Kontostand & Zeitraum einer .db-Datei an – ohne Daten zu überschreiben.",
        "Sendet eine frische Backup-Kopie direkt per Share-Sheet (z. B. Drive, E-Mail, Messenger)."
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = activeAction == 0,
                onClick = { activeAction = 0 },
                leadingIcon = { Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Export", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeAction == 1,
                onClick = { activeAction = 1 },
                leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Vorschau", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeAction == 2,
                onClick = { activeAction = 2 },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Teilen", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
        }
        Text(hints[activeAction], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoStylingThemeSwitch() {
    val swatches = listOf(
        Triple("Klassik", Color(0xFF1D5CC4), "#1D5CC4"),
        Triple("Midnight", Color(0xFF64A8FF), "#64A8FF"),
        Triple("Smaragd", Color(0xFF1B6E3A), "#1B6E3A"),
        Triple("Gold", Color(0xFFE5B84B), "#E5B84B")
    )
    var selected by remember { mutableIntStateOf(0) }
    val (name, color, hex) = swatches[selected]

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEachIndexed { idx, (_, c, _) ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (selected == idx) 3.dp else 1.dp,
                            color = if (selected == idx) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { selected = idx }
                )
            }
        }
        Text(
            text = "$name · $hex",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
