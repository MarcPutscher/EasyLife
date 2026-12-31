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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.HelpArticle
import com.example.easylife.data.util.HelpCategory
import com.example.easylife.data.util.HelpDemoType
import com.example.easylife.data.util.HelpGuideRepository
import com.example.easylife.data.util.QuickTip
import com.example.easylife.data.util.StylingProfileConverter
import com.example.easylife.ui.components.EasyLifeTopBar
import com.example.easylife.ui.components.TransactionIconBadge
import com.example.easylife.ui.components.TransactionIconBadgeByKey
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun HelpGuideScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<HelpCategory?>(null) }
    var expandedArticleId by remember { mutableStateOf<String?>(null) }
    val showExtraInfo by ExtraInfoState.showExtraInfo.collectAsState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val filteredArticles = remember(searchQuery, selectedCategory) {
        HelpGuideRepository.searchArticles(
            query = searchQuery,
            category = selectedCategory
        )
    }

    val groupedArticles = remember(filteredArticles, searchQuery) {
        if (searchQuery.isNotBlank()) {
            listOf(null to filteredArticles)
        } else {
            HelpCategory.entries.mapNotNull { category ->
                val list = filteredArticles.filter { it.category == category }
                if (list.isNotEmpty()) category to list else null
            }
        }
    }

    val showDailyTips = searchQuery.isBlank() && selectedCategory == null

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Anleitung & Hilfe",
                subtitle = if (showExtraInfo) "· ${filteredArticles.size} Themen" else null,
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Einsteiger-Begrüßung
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tippen Sie einfach auf ein Thema, um eine klare Schritt-für-Schritt-Anleitung und eine kleine Vorschau zum Ausprobieren zu öffnen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 0. Wischbare Praxis-Tipps (Tipp des Tages)
            if (showDailyTips && HelpGuideRepository.dailyTips.isNotEmpty()) {
                item(key = "daily_tips_carousel") {
                    DailyTipsCarousel(
                        tips = HelpGuideRepository.dailyTips,
                        onOpenArticle = { articleId ->
                            searchQuery = ""
                            selectedCategory = null
                            expandedArticleId = articleId
                            // Exakten Listen-Index berechnen (5 Kopf-Items vor den Gruppen:
                            // Intro, Karussell, Suche, Schnell-Chips, Kategorien)
                            var targetIndex = 5
                            var found = false
                            for ((cat, list) in groupedArticles) {
                                if (cat != null) targetIndex += 1
                                val pos = list.indexOfFirst { it.id == articleId }
                                if (pos >= 0) {
                                    targetIndex += pos
                                    found = true
                                    break
                                }
                                targetIndex += list.size
                            }
                            if (found) {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(targetIndex)
                                }
                            }
                        }
                    )
                }
            }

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
                    placeholder = { Text("Wonach suchen Sie? (z. B. wischen, Quersuche, PDF...)") },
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

            // 2. Schnell-Suchbegriffe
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

            // 3. Themenbereich-Auswahl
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

            // 4. Hilfe-Karten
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
                                text = "Kein passender Eintrag gefunden",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Probieren Sie ein einfaches Wort wie 'wischen', 'Monat wechseln', 'Papierkorb', 'PDF' oder 'Farben'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = {
                                searchQuery = ""
                                selectedCategory = null
                            }) {
                                Text(
                                    if (showExtraInfo) {
                                        "Alle ${HelpGuideRepository.allArticles.size} Themen anzeigen"
                                    } else {
                                        "Alle Themen anzeigen"
                                    }
                                )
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
            // Kopfzeile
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

            // Ausgeklappter Einsteiger-Bereich
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()

                    // 1. Wofür ist das gut?
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Wofür ist das gut?",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 2. Schritt-für-Schritt-Anleitung (1, 2, 3)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Schritt-für-Schritt-Anleitung",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            article.steps.forEachIndexed { idx, stepText ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Text(
                                        text = stepText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Besonderer Bedien- / Gesten-Hinweis
                    val tip = article.gestureTip
                    if (!tip.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TouchApp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // 4. Alltags-Beispiel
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

                    // 5. Wo finde ich das?
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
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

                    // 6. Interaktive Mini-Demo mit visuellen Bedienhilfen
                    InteractiveDemoContainer(demoType = article.demoType)

                    // 7. Direkt dorthin springen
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

// =========================================================================
// VISUELLE BEDIENHILFEN (PULSIERENDER KREIS & ANIMIERTER WISCH-HINWEIS)
// =========================================================================

@Composable
private fun PulsingTapDot(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "tapPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    Box(modifier = modifier.size(22.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .scale(scale)
                .alpha(alpha)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun AnimatedHorizontalWipeHint(label: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "wipeHint")
    val offsetX by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "wipeX"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Swipe,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(16.dp)
                .offset(x = offsetX.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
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
                    text = "Hier direkt ausprobieren",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when (demoType) {
                HelpDemoType.TIP_FIRST_STEPS_CHECKLIST -> DemoTipFirstStepsChecklist()
                HelpDemoType.TIP_MONTHLY_ROUTINE -> DemoTipMonthlyRoutine()
                HelpDemoType.TIP_ENVELOPE_METHOD -> DemoTipEnvelopeMethod()
                HelpDemoType.TIP_TROUBLESHOOT_BALANCE -> DemoTipTroubleshootBalance()
                HelpDemoType.TIP_PLAN_FUTURE_COSTS -> DemoTipPlanFutureCosts()
                HelpDemoType.TIP_BACKUP_GOLDEN_RULE -> DemoTipBackupGoldenRule()
                HelpDemoType.TIP_FLOATING_MENU_GUIDE -> DemoTipFloatingMenuGuide()
                HelpDemoType.TIP_COMBO_SEARCH_CALC -> DemoTipComboSearchCalc()
                HelpDemoType.TIP_HIDE_SINGLE_FROM_BALANCE -> DemoTipHideSingleFromBalance()
                HelpDemoType.TIP_MULTI_PROFILES_SWITCH -> DemoTipMultiProfilesSwitch()
                HelpDemoType.TIP_HIDDEN_FEATURES_EXPANDABLES -> DemoHiddenFeaturesExpandables()
                HelpDemoType.HOME_SALDO_ENVELOPE -> DemoHomeSaldoEnvelope()
                HelpDemoType.HOME_SALDO_STICHTAG -> DemoSaldoStichtag()
                HelpDemoType.HOME_PERIOD_SWITCH -> DemoHomePeriodSwitch()
                HelpDemoType.HOME_BUDGET_SWIPE -> DemoBudgetSwipePager()
                HelpDemoType.BOOKING_CREATE_SINGLE -> DemoSingleBookingCreate()
                HelpDemoType.BOOKING_RECEIPT_SCANNER -> DemoBookingReceiptScanner()
                HelpDemoType.BOOKING_ZWECK_SAFETY -> DemoZweckSafetySwitch()
                HelpDemoType.BOOKING_COMPLEMENTARY -> DemoComplementaryBooking()
                HelpDemoType.HOME_FILTERS_SORT_DETAILS -> DemoHomeFiltersSortDetails()
                HelpDemoType.RECURRING_CREATE_1_356 -> DemoRecurringCreate1To356()
                HelpDemoType.RECURRING_EDIT_3MODES -> DemoRecurringEdit3Modes()
                HelpDemoType.RECURRING_SHIFT_DAYS -> DemoRecurringShiftDays()
                HelpDemoType.RECURRING_DELETE_3MODES -> DemoRecurringDelete3Modes()
                HelpDemoType.SEARCH_BAR_SUGGESTIONS -> DemoSearchBarSuggestions()
                HelpDemoType.SEARCH_QUERSUCHE_7SWITCHES -> DemoSearchQuersuche()
                HelpDemoType.CALCULATOR_LIVE_LIST -> DemoCalculatorLiveList()
                HelpDemoType.BALANCE_ACCORDION_SUMMARY -> DemoBalanceAccordion()
                HelpDemoType.BALANCE_7BUCKETS_PROFILES -> DemoBalance7Buckets()
                HelpDemoType.BALANCE_CHARTS_AND_PDF -> DemoBalanceChartsAndPdf()
                HelpDemoType.COMPARE_2STAGE_CLICK -> DemoCompare2StageClick()
                HelpDemoType.TRASH_RECOVER_OR_DELETE -> DemoTrashRecovery()
                HelpDemoType.NOTIFICATIONS_AND_METADATA -> DemoNotificationsMetadata()
                HelpDemoType.SETTINGS_EXTRA_INFO_SWITCH -> DemoSettingsExtraInfo()
                HelpDemoType.BACKUP_EXPORT_INSPECT_SHARE -> DemoBackupExportInspectShare()
                HelpDemoType.APP_UPDATES_ONE_CLICK -> DemoAppUpdatesOneClick()
                HelpDemoType.STYLING_THEME_TEMPLATES -> DemoStylingThemeTemplates()
                HelpDemoType.STYLING_COLOR_PICKER -> DemoStylingColorPicker()
                HelpDemoType.ICONS_AUTO_OFFLINE -> DemoAutoTransactionIcons()
                HelpDemoType.ICONS_CUSTOM_RULES_COLOR_WHEEL -> DemoCustomIconRuleEditor()
                HelpDemoType.BETA_FIXED_COSTS -> DemoBetaFixedCosts()
                HelpDemoType.BETA_FIXED_COSTS_REMINDERS -> DemoBetaFixedCostsReminders()
                HelpDemoType.BETA_SPENDING_INSIGHTS -> DemoBetaSpendingInsights()
                HelpDemoType.BETA_INSIGHTS_FORECAST_CHART -> DemoBetaInsightsForecastChart()
                HelpDemoType.BETA_RECEIPT_ARCHIVE -> DemoBetaReceiptArchive()
                HelpDemoType.BETA_RECEIPT_WARRANTY_TRACKING -> DemoBetaReceiptWarrantyTracking()
                HelpDemoType.BETA_WIDGET_QUICK_BOOKING -> DemoBetaWidgetQuickBooking()
                HelpDemoType.BETA_QUICK_TEMPLATES -> DemoBetaQuickTemplates()
                HelpDemoType.BETA_PRIVACY_SECURITY -> DemoBetaPrivacySecurity()
                HelpDemoType.BETA_DISCRETE_MODE -> DemoBetaDiscreteMode()
                HelpDemoType.BETA_AUTO_BACKUP_ALERTS -> DemoBetaAutoBackupAlerts()
                HelpDemoType.BETA_BUDGET_ALERTS_ROLLOVER -> DemoBetaBudgetAlertsRollover()
            }
        }
    }
}

// =========================================================================
// 24 INTERAKTIVE MINI-DEMOS
// =========================================================================

@Composable
private fun DemoHomeSaldoEnvelope() {
    var showEnvelope by remember { mutableStateOf(false) }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PulsingTapDot()
                    Column {
                        Text("Stand", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (showEnvelope) "Nochmal tippen zum Einklappen" else "Hier antippen für Briefumschlag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text("1.420,50 €", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            }
            AnimatedVisibility(visible = showEnvelope) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Mail, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Stand des Briefumschlages", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("350,00 €", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }
            }
        }
    }
}

@Composable
private fun DemoSaldoStichtag() {
    var customDate by remember { mutableStateOf(false) }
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
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Stand", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (customDate) "Stand bis 31.12.2026" else "Stand bis heute",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (customDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (customDate) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.clickable { customDate = !customDate }
                    )
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { customDate = !customDate }
                    )
                    if (customDate) {
                        Text(
                            text = "Heute",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { customDate = false }
                        )
                    } else {
                        PulsingTapDot()
                    }
                }
            }
            Text(
                text = if (customDate) "1.110,00 €" else "1.420,50 €",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
private fun DemoHomePeriodSwitch() {
    val months = listOf("Okt 2026", "Nov 2026", "Dez 2026", "Jan 2027")
    var idx by remember { mutableIntStateOf(2) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { if (idx > 0) idx-- }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Vorheriger Monat")
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = months[idx],
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            IconButton(onClick = { if (idx < months.lastIndex) idx++ }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nächster Monat")
            }
        }
        if (idx != 2) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SuggestionChip(onClick = { idx = 2 }, label = { Text("Zurück zu Heute (Dez 2026)") })
            }
        } else {
            AnimatedHorizontalWipeHint("Pfeile antippen oder in der Jahresliste seitlich wischen")
        }
    }
}

@Composable
private fun DemoBudgetSwipePager() {
    val demoBudgets = listOf(
        Triple("Monat (ohne Miete)", 0.64f, "Rest: 216,00 €"),
        Triple("Einkaufen", 0.90f, "Rest: 35,00 €"),
        Triple("Freizeit", 1.0f, "Überzogen: 15,00 €")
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedHorizontalWipeHint("Mit dem Finger seitlich wischen")
            Row(verticalAlignment = Alignment.CenterVertically) {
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
}

@Composable
private fun DemoSingleBookingCreate() {
    var isIncome by remember { mutableStateOf(false) }
    var inEnvelope by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isIncome,
                onClick = { isIncome = false },
                label = { Text("Ausgabe (−)") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = isIncome,
                onClick = { isIncome = true },
                label = { Text("Einnahme (+)") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Im Briefumschlag verbuchen", style = MaterialTheme.typography.labelSmall)
            Switch(checked = inEnvelope, onCheckedChange = { inEnvelope = it })
        }
        Text(
            text = "Ergebnis: ${if (isIncome) "+25,00 €" else "−25,00 €"} (${if (inEnvelope) "Briefumschlag" else "Hauptkonto"})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isIncome) Color(0xFF2E7D32) else Color(0xFFC62828)
        )
    }
}

@Composable
private fun DemoZweckSafetySwitch() {
    var editUnlocked by remember { mutableStateOf(false) }
    val demoZwecke = listOf("Einkauf", "Bäcker")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("Neuer Zweck", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!editUnlocked) PulsingTapDot()
                FilterChip(
                    selected = editUnlocked,
                    onClick = { editUnlocked = !editUnlocked },
                    label = { Text(if (editUnlocked) "Fertig" else "Verwalten", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        demoZwecke.forEach { name ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, style = MaterialTheme.typography.labelMedium)
                    if (editUnlocked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Umbenennen", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Text("Geschützt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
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
            Text("Gegenbuchung (Umbuchung) erstellen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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
                    Text("−100,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                }
                AnimatedVisibility(visible = enabled) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("2. Bareinzahlung (Bargeld)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text("+100,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoHomeFiltersSortDetails() {
    var groupByZweck by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !groupByZweck,
                onClick = { groupByZweck = false },
                label = { Text("Nach Datum") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = groupByZweck,
                onClick = { groupByZweck = true },
                label = { Text("Nach Zweck") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mehr Details einblenden", style = MaterialTheme.typography.labelSmall)
            Switch(checked = showDetails, onCheckedChange = { showDetails = it })
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (groupByZweck) "Überschrift: Einkauf" else "Überschrift: Donnerstag, 24.12.2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text("Einkauf · −32,40 €", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                AnimatedVisibility(visible = showDetails) {
                    Text(
                        text = "ID: #412 · Konto: Hauptkonto · In Bilanz: Ja",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoRecurringCreate1To356() {
    var useEndDate by remember { mutableStateOf(false) }
    val selectedMonths = remember { mutableStateListOf("Jan", "Apr", "Jul", "Okt") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !useEndDate,
                onClick = { useEndDate = false },
                label = { Text("Anzahl (1–356)") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = useEndDate,
                onClick = { useEndDate = true },
                label = { Text("Bis Enddatum") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Jan", "Apr", "Jul", "Okt").forEach { m ->
                val active = m in selectedMonths
                FilterChip(
                    selected = active,
                    onClick = { if (active) selectedMonths.remove(m) else selectedMonths.add(m) },
                    label = { Text(m, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            text = if (useEndDate) {
                "Erzeugt alle Termine (${selectedMonths.joinToString(", ")}) bis zum Enddatum."
            } else {
                "Erzeugt die gewünschte Anzahl Termine (1 bis 356) für: ${selectedMonths.joinToString(", ")}."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DemoRecurringEdit3Modes() {
    val modes = listOf("Nur diesen", "Ganze Serie", "Ab Datum")
    var selected by remember { mutableIntStateOf(2) }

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
            0 -> "Ändert nur diesen einen Monat. Alle anderen Termine bleiben gleich."
            1 -> "Ändert nur die von Ihnen angepassten Felder für die ganze Serie – frühere Sonderbeträge bleiben geschützt."
            else -> "Übernimmt Ihre Änderung ab diesem Datum für alle zukünftigen Termine (ideal bei Preiserhöhung)."
        }
        Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoRecurringShiftDays() {
    var shiftDays by remember { mutableIntStateOf(0) }
    val baseDay = 10
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SuggestionChip(onClick = { shiftDays -= 7 }, label = { Text("−7 Tage") })
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Neuer Tag: ${baseDay + shiftDays}.12.2026",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Versatz: ${if (shiftDays >= 0) "+$shiftDays" else "$shiftDays"} Tage",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        SuggestionChip(onClick = { shiftDays += 7 }, label = { Text("+7 Tage") })
    }
}

@Composable
private fun DemoRecurringDelete3Modes() {
    val options = listOf("Nur diesen", "Ab Datum", "Ganze Serie")
    var selected by remember { mutableIntStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val preview = when (selected) {
            0 -> "Nur Dez 2026 wandert in den Papierkorb. Jan–Nov & 2027 bleiben aktiv."
            1 -> "Dez 2026 und alle späteren Monate wandern in den Papierkorb. Jan–Nov bleiben erhalten."
            else -> "Alle Termine dieser Serie wandern als Bündel sicher in den Papierkorb."
        }
        Text(preview, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun DemoSearchBarSuggestions() {
    val suggestions = remember { mutableStateListOf("Einkauf", "Tankstelle", "Miete") }
    var activeTerm by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (activeTerm.isBlank()) "Vorschlag unten antippen..." else "Suche: $activeTerm",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(suggestions) { word ->
                FilterChip(
                    selected = activeTerm == word,
                    onClick = { activeTerm = if (activeTerm == word) "" else word },
                    label = { Text(word, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoSearchQuersuche() {
    var quersucheOn by remember { mutableStateOf(true) }
    val infiniteTransition = rememberInfiniteTransition(label = "arrowPulse")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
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
                        text = if (quersucheOn) "Alle Jahre: 'Miete'" else "Nur Dez 2026: 'Miete'",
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
                text = if (quersucheOn) "Quersuche AN → 12 Treffer (alle Jahre)" else "Quersuche AUS → 1 Treffer (nur Dez)",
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
private fun DemoCalculatorLiveList() {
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
            text = "Rechensumme (${selectedIndices.size} gewählt): ${String.format(Locale.GERMANY, "%.2f €", sum)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (sum >= 0) Color(0xFF2E7D32) else Color(0xFFC62828)
        )
    }
}

@Composable
private fun DemoBalanceAccordion() {
    var expanded by remember { mutableStateOf(false) }
    var chosenPeriod by remember { mutableStateOf("Dezember 2026") }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!expanded) {
                    PulsingTapDot()
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(chosenPeriod, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Nov 2026", "Dezember 2026", "Ganzes Jahr").forEach { option ->
                        FilterChip(
                            selected = chosenPeriod == option,
                            onClick = {
                                chosenPeriod = option
                                expanded = false
                            },
                            label = { Text(option, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoBalance7Buckets() {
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
            0 -> "Zählt zu Rest Konto → wird im Gesamt-Restgeld berücksichtigt."
            1 -> "Zählt zu Rest Bar → wird im Gesamt-Restgeld berücksichtigt."
            2 -> "Wird als eigener Briefumschlag ausgewiesen (nicht im Gesamt-Restgeld)."
            else -> "Wird in Bilanz & Vergleich ausgeblendet (perfekt für Umbuchungen)."
        }
        Text(explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DemoBalanceChartsAndPdf() {
    var chartMode by remember { mutableStateOf(false) }
    var pdfSaved by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = chartMode,
                onClick = { chartMode = !chartMode },
                leadingIcon = {
                    Icon(
                        if (chartMode) Icons.Default.TableRows else Icons.Default.BarChart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (chartMode) "Diagramm AN" else "Tabelle AN") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = pdfSaved,
                onClick = { pdfSaved = !pdfSaved },
                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (pdfSaved) "PDF gespeichert" else "PDF erstellen") },
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = if (chartMode) {
                "Diagramm-Ansicht zeigt Balken für den gesamten Zeitraum & einzelne Zwecke."
            } else {
                "Tabellen-Ansicht listet jeden Zweck mit Anzahl und Euro-Summe auf."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DemoCompare2StageClick() {
    var stage by remember { mutableIntStateOf(0) } // 0 = Kategorie zu, 1 = Zweck-Balken, 2 = Einzelbuchungen

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { stage = (stage + 1) % 3 }
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PulsingTapDot()
                    Text("Ausgaben Konto", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = when (stage) {
                        0 -> "Antippen (Stufe 1)"
                        1 -> "Antippen (Stufe 2)"
                        else -> "Wieder zuklappen"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(visible = stage >= 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Stufe 1: Miete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("70,6 % · −610 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
                    }
                    LinearProgressIndicator(
                        progress = { 0.706f },
                        color = Color(0xFF1565C0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }
            }
            AnimatedVisibility(visible = stage >= 2) {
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
                        Text("−610,00 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    }
                }
            }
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
                    text = if (restored) "Wieder sichtbar auf der Startseite." else "Tippen Sie rechts auf den grünen Pfeil.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { restored = !restored }, modifier = Modifier.size(34.dp)) {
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
private fun DemoNotificationsMetadata() {
    var synced by remember { mutableStateOf(false) }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = if (synced) "3 Erinnerungen abgeglichen" else "Erinnerung: Miete endet Dez",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Tippen zum Testen des Abgleichs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            SuggestionChip(
                onClick = { synced = !synced },
                label = { Text(if (synced) "OK" else "Abgleichen", style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}

@Composable
private fun DemoBackupExportInspectShare() {
    var activeAction by remember { mutableIntStateOf(0) }
    val hints = listOf(
        "Speichert eine vollständige Sicherungsdatei Ihrer gesamten Datenbank im gewählten Ordner.",
        "Zeigt Buchungszahl, Kontostand & Zeitraum einer Sicherung gefahrlos vorab an.",
        "Schickt eine frische Sicherungskopie direkt über das Teilen-Menü Ihres Handys weiter."
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = activeAction == 0,
                onClick = { activeAction = 0 },
                leadingIcon = { Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Sichern", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeAction == 1,
                onClick = { activeAction = 1 },
                leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Prüfen", style = MaterialTheme.typography.labelSmall) },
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
private fun DemoStylingThemeTemplates() {
    val itemsList = listOf(
        Triple("Klassik (Hell)", Color(0xFFF4F7FB), Color(0xFF1D5CC4)),
        Triple("Dunkelblau", Color(0xFF0D1526), Color(0xFF64A8FF)),
        Triple("Anthrazit/Gold", Color(0xFF16161A), Color(0xFFE5B84B)),
        Triple("Smaragd (Hell)", Color(0xFFF2F7F3), Color(0xFF1B6E3A))
    )
    var selected by remember { mutableIntStateOf(1) }
    val (name, bg, accent) = itemsList[selected]
    val textOnBg = if (selected == 1 || selected == 2) Color.White else Color(0xFF111111)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(itemsList.indices.toList()) { idx ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    label = { Text(itemsList[idx].first, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = bg,
            border = BorderStroke(1.dp, accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vorschau: $name", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = textOnBg)
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
private fun DemoStylingColorPicker() {
    var hue by remember { mutableFloatStateOf(215f) }
    val argb = StylingProfileConverter.hsvToArgb(hue, 0.78f, 0.80f)
    val hex = StylingProfileConverter.argbToHex(argb)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Slider(
                value = hue,
                onValueChange = { hue = it },
                valueRange = 0f..359f,
                modifier = Modifier.weight(1f)
            )
            Text(hex, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        AnimatedHorizontalWipeHint("Regler mit dem Finger verschieben → Farbcode ändert sich live")
    }
}

// =========================================================================
// WISCHBARE PRAXIS-TIPPS (KARUSSELL) & 10 NEUE TIPP-DEMOS (PHASE 4.3)
// =========================================================================

@Composable
private fun DailyTipsCarousel(
    tips: List<QuickTip>,
    onOpenArticle: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { tips.size })

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Praxis-Tipp ${pagerState.currentPage + 1}/${tips.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedHorizontalWipeHint("Seitlich wischen")
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val tip = tips[page]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tip.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tip.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { onOpenArticle(tip.linkedArticleId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Anleitung öffnen", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(tips.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (isSelected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoTipFirstStepsChecklist() {
    val itemsList = listOf(
        "Vorhandene Sicherung prüfen oder leer starten",
        "Gehalt & Miete als Dauerauftrag anlegen",
        "Zwecke im Bilanzprofil den 7 Eimern zuordnen",
        "Erstes Monats-Budget für Einkäufe setzen"
    )
    val checked = remember { mutableStateListOf(true, false, false, false) }
    val doneCount = checked.count { it }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Start-Checkliste zum Abhaken",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$doneCount / ${itemsList.size} erledigt",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { doneCount.toFloat() / itemsList.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        itemsList.forEachIndexed { idx, label ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { checked[idx] = !checked[idx] }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked[idx],
                        onCheckedChange = { checked[idx] = it }
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (checked[idx]) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoTipMonthlyRoutine() {
    val steps = listOf(
        "1. Bilanz" to "Monats-Restgeld prüfen: Konto + Bar = +284,40 € übrig.",
        "2. Vergleich" to "Mit dem Vormonat vergleichen: Einkäufe 35 € günstiger.",
        "3. Backup" to "Einmal auf 'Backup exportieren' tippen – Daten sicher gesichert.",
        "4. Neuer Monat" to "Ab dem 1. startet EasyLife automatisch frisch im neuen Monat."
    )
    var selected by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(steps.indices.toList()) { idx ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    label = { Text(steps[idx].first, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = steps[selected].second,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun DemoTipEnvelopeMethod() {
    var envelopeAmount by remember { mutableIntStateOf(200) }
    val bankBalance = 1420

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hauptkonto (bleibt unverändert)", style = MaterialTheme.typography.labelSmall)
                    Text("$bankBalance,00 €", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Mail, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Briefumschlag (Urlaub)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("$envelopeAmount,00 €", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { envelopeAmount += 100 },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                Text("+100 € ansparen", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = { if (envelopeAmount >= 100) envelopeAmount -= 100 },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                Text("−100 € entnehmen", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DemoTipTroubleshootBalance() {
    val causes = listOf(
        "Neuer Zweck fehlt" to "Öffnen Sie das Bilanzprofil (Optionen → Bilanzprofile) und weisen Sie den neuen Zweck dem passenden Eimer zu.",
        "Umbuchung doppelt" to "Setzen Sie Ihren Umbuchungs-Zweck im Bilanzprofil auf 'Ignorieren', damit er nicht doppelt zählt.",
        "Buchung ausgeblendet" to "Tippen Sie die Buchung an und prüfen Sie, ob 'In Bilanz anzeigen' eingeschaltet ist.",
        "Falsches Profil" to "Prüfen Sie oben rechts in der Bilanz, ob Profil P1 statt P2 gewählt ist."
    )
    var selected by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(causes.indices.toList()) { idx ->
                FilterChip(
                    selected = selected == idx,
                    onClick = { selected = idx },
                    label = { Text(causes[idx].first, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = causes[selected].second,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun DemoTipPlanFutureCosts() {
    var showFuture by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !showFuture,
                onClick = { showFuture = false },
                label = { Text("Stand bis heute", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = showFuture,
                onClick = { showFuture = true },
                label = { Text("Vorschau 31.01.", style = MaterialTheme.typography.labelSmall) }
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showFuture) "Inkl. KFZ-Versicherung (−420 €)" else "Aktueller Kontostand",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (showFuture) "980,00 €" else "1.400,00 €",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (showFuture) Color(0xFFE65100) else Color(0xFF2E7D32)
                    )
                }
                Text(
                    text = if (showFuture) "So sehen Sie geplante Fixkosten schon Wochen vorher." else "Tippen Sie oben auf 'Vorschau 31.01.', um künftige Kosten einzurechnen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DemoTipBackupGoldenRule() {
    val rules = listOf(
        "1x pro Monat sichern (z. B. nach Gehaltseingang)",
        "Sicherungsdatei per 'Backup teilen' extern ablegen",
        "Vor dem Import erst mit 'Backup einsehen' prüfen"
    )
    val checked = remember { mutableStateListOf(true, true, false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rules.forEachIndexed { idx, rule ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { checked[idx] = !checked[idx] }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked[idx],
                        onCheckedChange = { checked[idx] = it }
                    )
                    Text(rule, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(
            text = if (checked.all { it }) "Perfekt geschützt – selbst bei Handywechsel geht nichts verloren!" else "Tippen Sie die dritte Regel an, um Ihre Sicherungs-Routine zu vervollständigen.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DemoTipFloatingMenuGuide() {
    val tabs = listOf(
        Triple("Home", Icons.Default.Home, "Startseite: Kontostand, Datum, wischbare Budgets & Buchungsliste."),
        Triple("Bilanz", Icons.Default.AccountBalance, "Monats- & Jahresbilanz mit Rest Konto, Rest Bar, Diagrammen & PDF."),
        Triple("Vergleich", Icons.AutoMirrored.Filled.CompareArrows, "Zwei Zeiträume nebeneinander vergleichen & bis zur Einzelbuchung aufklappen."),
        Triple("Papierkorb", Icons.Default.Delete, "Gelöschte Buchungen gefahrlos wiederherstellen oder endgültig leeren."),
        Triple("Optionen", Icons.Default.Settings, "Backups, Zwecke, Bilanzprofile, Farben, Erinnerungen & diese Hilfe.")
    )
    var selected by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, (label, icon, _) ->
                    val isSelected = selected == idx
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.clickable { selected = idx }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isSelected) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = tabs[selected].third,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DemoTipComboSearchCalc() {
    var quersucheOn by remember { mutableStateOf(true) }
    var sumSelected by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = quersucheOn,
                onClick = { quersucheOn = !quersucheOn },
                label = { Text("1. Quersuche: 'Urlaub'", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = sumSelected,
                onClick = { sumSelected = !sumSelected },
                label = { Text("2. Zusammenrechnen", style = MaterialTheme.typography.labelSmall) }
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (quersucheOn) "Treffer über alle Monate: Hotel (−420 €), Zug (−145 €), Essen (−80 €)"
                    else "Nur aktueller Monat: 1 Treffer (−80 €)",
                    style = MaterialTheme.typography.labelSmall
                )
                if (sumSelected) {
                    Text(
                        text = if (quersucheOn) "Gesamtsumme: −645,00 € (3 Buchungen)" else "Gesamtsumme: −80,00 € (1 Buchung)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoTipHideSingleFromBalance() {
    var showInBalance by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auslage Konzerttickets (−120 €)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("In Bilanz anzeigen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = showInBalance, onCheckedChange = { showInBalance = it })
            }
        }
        Text(
            text = if (showInBalance) "Kontostand: zählt mit · Monatsbilanz: zählt als −120 € Ausgabe mit."
            else "Kontostand: zählt weiter exakt mit · Monatsbilanz: sauber ausgeblendet!",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DemoTipMultiProfilesSwitch() {
    var useProfile2 by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !useProfile2,
                onClick = { useProfile2 = false },
                label = { Text("P1: Alles komplett", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = useProfile2,
                onClick = { useProfile2 = true },
                label = { Text("P2: Nur Alltagskosten", style = MaterialTheme.typography.labelSmall) }
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (useProfile2) "Profil P2 (ohne Miete & Strom): Alltagskosten = −340,00 €"
                    else "Profil P1 (alle Ausgaben): Gesamtausgaben = −1.140,00 €",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ihre echten Buchungen bleiben dabei völlig unverändert – Sie wechseln nur die Sichtweise.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DemoBookingReceiptScanner() {
    var milkSelected by remember { mutableStateOf(true) }
    var breadSelected by remember { mutableStateOf(true) }
    var litterSelected by remember { mutableStateOf(true) }
    var litterAsTiere by remember { mutableStateOf(true) }
    var rememberRule by remember { mutableStateOf(true) }

    val einkaufSum = (if (milkSelected) 2.98 else 0.0) +
        (if (breadSelected) 2.49 else 0.0) +
        (if (litterSelected && !litterAsTiere) 6.99 else 0.0)
    val tiereSum = if (litterSelected && litterAsTiere) 6.99 else 0.0

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Beispiel-Bon (REWE) – Artikel abhaken & Katzenstreu aufteilen:",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { milkSelected = !milkSelected },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = milkSelected, onCheckedChange = { milkSelected = it }, modifier = Modifier.size(28.dp))
                        Text("2x Vollmilch · 2,98 €", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("Einkauf", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { breadSelected = !breadSelected },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = breadSelected, onCheckedChange = { breadSelected = it }, modifier = Modifier.size(28.dp))
                        Text("1x Brot · 2,49 €", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("Einkauf", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { litterSelected = !litterSelected }
                    ) {
                        Checkbox(checked = litterSelected, onCheckedChange = { litterSelected = it }, modifier = Modifier.size(28.dp))
                        Text("1x Katzenstreu · 6,99 €", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                    FilterChip(
                        selected = litterAsTiere,
                        onClick = { litterAsTiere = !litterAsTiere },
                        label = { Text(if (litterAsTiere) "Tiere" else "Einkauf", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                AnimatedVisibility(visible = litterSelected && litterAsTiere) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rememberRule = !rememberRule }
                            .padding(start = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = rememberRule, onCheckedChange = { rememberRule = it }, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Für zukünftige Bons merken (katzenstreu → Tiere)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val txCount = (if (einkaufSum > 0.0) 1 else 0) + (if (tiereSum > 0.0) 1 else 0)
                Text(
                    text = "Ergebnis: $txCount Buchung(en) werden erstellt",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (einkaufSum > 0.0) {
                    Text(
                        text = "• Einkauf: ${String.format(Locale.GERMAN, "%.2f", einkaufSum)} €",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (tiereSum > 0.0) {
                    Text(
                        text = "• Tiere: ${String.format(Locale.GERMAN, "%.2f", tiereSum)} € (REWE: 1x Katzenstreu)",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoAppUpdatesOneClick() {
    var step by remember { mutableIntStateOf(0) } // 0 = prüfen, 1 = verfügbar, 2 = fertig

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Installiert: v1.0.0"
                            1 -> "Neue Version v1.1.0 gefunden!"
                            else -> "Download abgeschlossen (100 %)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (step >= 1) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface
                    )
                    if (step == 0) PulsingTapDot()
                }
                if (step == 2) {
                    LinearProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    Text(
                        text = "Tippen Sie im System-Fenster auf 'Installieren' – alle Buchungen bleiben erhalten.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { step = (step + 1) % 3 },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Nach App-Updates suchen"
                            1 -> "Jetzt herunterladen & installieren"
                            else -> "Vorschau zurücksetzen"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoHiddenFeaturesExpandables() {
    var homeBarExpanded by remember { mutableStateOf(false) }
    var bonItemsExpanded by remember { mutableStateOf(false) }
    var envelopeExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 1. Ausklappbare Datums- & Budget-Leiste auf der Startseite
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { homeBarExpanded = !homeBarExpanded }
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Startseite: Dez 2026 · Monat 64%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (homeBarExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedVisibility(visible = homeBarExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "< Dez 2026 >",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF2E7D32).copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Budget: 448 / 700 €",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Versteckter Briefumschlag-Stand
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { envelopeExpanded = !envelopeExpanded }
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stand-Karte: 1.240,00 €",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (envelopeExpanded) "Briefumschlag offen" else "Antippen",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedVisibility(visible = envelopeExpanded) {
                    Text(
                        text = "Briefumschlag-Stand: 180,00 €",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }

        // 3. Ausklappbare Artikelliste im Split-Bon-Fenster
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { bonItemsExpanded = !bonItemsExpanded }
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Split-Bon: Artikel anzeigen & anpassen (2)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (bonItemsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedVisibility(visible = bonItemsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("• 2x Vollmilch · 2,98 € (Notiz: Aus)", style = MaterialTheme.typography.labelSmall)
                        Text("• 1x Brot · 2,49 € (Notiz: Aus)", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "+ Fehlenden Artikel hinzufügen (Summe aktualisiert sich live)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoSettingsExtraInfo() {
    var showExtra by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Zusätzliche Infos",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Switch(checked = showExtra, onCheckedChange = { showExtra = it })
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (showExtra) "Startseite: EasyLife · 42 Einträge" else "Startseite: EasyLife",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (showExtra) "Hilfe: Anleitung & Hilfe · 37 Themen" else "Hilfe: Anleitung & Hilfe",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = if (showExtra) {
                        "Optionen: Datenbankgröße 184 KB, Metadaten & Bon-Rohtext sichtbar"
                    } else {
                        "Optionen: Technische Zähler, Metadaten & Bon-Rohtext ausgeblendet"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showExtra) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DemoAutoTransactionIcons() {
    val examples = listOf(
        Triple("Einkauf", "Kaufland: Milch, Brot", "−14,80 €"),
        Triple("Tiere", "Kaufland: 1x Katzenstreu", "−6,99 €"),
        Triple("Kleidung", "Zalando Winterjacke", "−59,90 €"),
        Triple("Sonstiges", "Deutsche Post Einschreiben", "−3,60 €")
    )
    var selectedIdx by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        examples.forEachIndexed { idx, (zweck, notiz, betrag) ->
            val isSelected = idx == selectedIdx
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedIdx = idx }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionIconBadge(
                        zweck = zweck,
                        notiz = notiz,
                        isExpense = true,
                        size = 32.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(zweck, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(notiz, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(betrag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                }
            }
        }
    }
}

@Composable
private fun DemoCustomIconRuleEditor() {
    val demoIcons = listOf(
        "topic_cat" to "Katze",
        "brand_kaufland" to "Kaufland",
        "mat_bakery_dining" to "Bäckerei",
        "mat_favorite" to "Herz"
    )
    val demoColors = listOf(
        null to "Standard",
        "#8E24AA" to "Violett",
        "#2E7D32" to "Grün",
        "#1565C0" to "Blau"
    )
    var iconIdx by remember { mutableIntStateOf(0) }
    var colorIdx by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TransactionIconBadgeByKey(
                    iconKey = demoIcons[iconIdx].first,
                    customColorHex = demoColors[colorIdx].first,
                    size = 42.dp
                )
                Column {
                    Text(
                        text = "Vorschau: ${demoIcons[iconIdx].second}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Farbe: ${demoColors[colorIdx].second} (im Farbkreis frei wählbar)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(demoIcons.indices.toList()) { idx ->
                FilterChip(
                    selected = iconIdx == idx,
                    onClick = { iconIdx = idx },
                    label = { Text(demoIcons[idx].second, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(demoColors.indices.toList()) { idx ->
                FilterChip(
                    selected = colorIdx == idx,
                    onClick = { colorIdx = idx },
                    label = { Text(demoColors[idx].second, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaFixedCosts() {
    var includeYearly by remember { mutableStateOf(true) }
    val monthlyTotal = if (includeYearly) 745.0 else 695.0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Monatliche Fixkosten: ${String.format(Locale.GERMAN, "%.2f €", monthlyTotal)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("• Miete: 650,00 €/Monat", style = MaterialTheme.typography.labelSmall)
                Text("• Mobilfunk: 45,00 €/Monat", style = MaterialTheme.typography.labelSmall)
                if (includeYearly) {
                    Text(
                        "• Kfz-Versicherung (600 €/Jahr): +50,00 €/Monat",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }
        FilterChip(
            selected = includeYearly,
            onClick = { includeYearly = !includeYearly },
            label = {
                Text(
                    if (includeYearly) "Jahresverträge anteilig eingerechnet" else "Jahresverträge einrechnen",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        )
    }
}

@Composable
private fun DemoBetaSpendingInsights() {
    var showDrilldown by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDrilldown = !showDrilldown }
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#1 Kaufland · 5 Besuche", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("214,50 €", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text("Ø 42,90 € pro Einkauf · −11 % unter deinem 6-Monats-Schnitt", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                AnimatedVisibility(visible = showDrilldown) {
                    Text(
                        "Einzelbuchungen: 02.06. (38,40 €), 09.06. (51,20 €), 16.06. (44,90 €)...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            text = if (showDrilldown) "Tippen zum Einklappen" else "Auf den Händler tippen für Einzelbuchungen",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DemoBetaReceiptArchive() {
    var warrantyMonths by remember { mutableIntStateOf(24) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MediaMarkt Kopfhörer · 149,99 €", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = if (warrantyMonths > 0) "Garantie aktiv: $warrantyMonths Monate (lokal gespeichert)" else "Ohne Garantie-Frist gespeichert",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (warrantyMonths > 0) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "Keine", 12 to "12 Mon.", 24 to "24 Mon.").forEach { (m, label) ->
                FilterChip(
                    selected = warrantyMonths == m,
                    onClick = { warrantyMonths = m },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaWidgetQuickBooking() {
    var selectedTemplate by remember { mutableStateOf("Bäcker · 3,50 €") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Vorausgefülltes Formular bereit:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(selectedTemplate, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Bäcker · 3,50 €", "Kantine · 6,50 €", "Tanken · 60 €").forEach { item ->
                FilterChip(
                    selected = selectedTemplate == item,
                    onClick = { selectedTemplate = item },
                    label = { Text(item.substringBefore(" ·"), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaPrivacySecurity() {
    var discrete by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Column {
                    Text("Kontostand", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (discrete) "•••,•• €" else "1.245,80 €",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilterChip(
                    selected = discrete,
                    onClick = { discrete = !discrete },
                    label = { Text(if (discrete) "Diskret aktiv" else "Sichtbar", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaAutoBackupAlerts() {
    var keepCount by remember { mutableIntStateOf(5) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ordner-Auto-Backup: aktiv (Wöchentlich)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Rotation: Es bleiben automatisch die letzten $keepCount Sicherungen im Ordner.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(3, 5, 10).forEach { count ->
                FilterChip(
                    selected = keepCount == count,
                    onClick = { keepCount = count },
                    label = { Text("Letzte $count", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaFixedCostsReminders() {
    var hasReminder by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Frei verfügbar bis Monatsende: 420,00 €", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                Text("≈ 35,00 € pro Tag (noch 12 Tage)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasReminder) {
                    Text("Notiz am Vertrag: Bis 30.09. kündbar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        FilterChip(
            selected = hasReminder,
            onClick = { hasReminder = !hasReminder },
            label = { Text(if (hasReminder) "Kündigungs-Notiz hinterlegt" else "Notiz hinzufügen", style = MaterialTheme.typography.labelSmall) }
        )
    }
}

@Composable
private fun DemoBetaInsightsForecastChart() {
    var risingMode by remember { mutableStateOf(true) }
    val bars = if (risingMode) {
        listOf("Mär" to 100, "Apr" to 120, "Mai" to 140, "Jun" to 160, "Jul*" to 180, "Aug*" to 200)
    } else {
        listOf("Mär" to 140, "Apr" to 120, "Mai" to 100, "Jun" to 85, "Jul*" to 70, "Aug*" to 55)
    }
    val maxVal = bars.maxOf { it.second }.toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    bars.forEach { (label, value) ->
                        val isForecast = label.endsWith("*")
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height((48f * (value / maxVal)).dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(
                                        if (isForecast) Color(0xFF9E9E9E).copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                    )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, color = if (isForecast) Color(0xFF757575) else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Text(
                    text = if (risingMode) "Grau (*) = Zukunfts-Prognose (steigender Trend)" else "Grau (*) = Zukunfts-Prognose (fallender Trend)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (risingMode) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = risingMode, onClick = { risingMode = true }, label = { Text("Einkauf (steigend)", style = MaterialTheme.typography.labelSmall) })
            FilterChip(selected = !risingMode, onClick = { risingMode = false }, label = { Text("Tanken (fallend)", style = MaterialTheme.typography.labelSmall) })
        }
    }
}

@Composable
private fun DemoBetaReceiptWarrantyTracking() {
    var filterMode by remember { mutableIntStateOf(0) } // 0 = Aktiv, 1 = Bald ablaufend
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (filterMode == 0) "MediaMarkt Kopfhörer · Aktiv" else "IKEA Lampe · Läuft in 25 Tagen ab",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (filterMode == 0) Color(0xFF1B5E20) else Color(0xFFE65100)
                )
                Text("1 Tipp öffnet Vollbild-Zoom & Teilen für Reklamationen.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("Mit Garantie", style = MaterialTheme.typography.labelSmall) })
            FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("Bald ablaufend", style = MaterialTheme.typography.labelSmall) })
        }
    }
}

@Composable
private fun DemoBetaQuickTemplates() {
    var activeChip by remember { mutableStateOf("Bäcker · 3,50 €") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("1-Tipp-Leiste & Widget-Schnellbuchungen:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("⚡ $activeChip → Formular sofort bereit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Bäcker · 3,50 €", "Kantine · 6,50 €", "Tanken · 60 €").forEach { item ->
                FilterChip(
                    selected = activeChip == item,
                    onClick = { activeChip = item },
                    label = { Text(item.substringBefore(" ·"), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaDiscreteMode() {
    var hidden by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Column {
                    Text("Stand · Budget · Widget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (hidden) "•••,•• €" else "1.245,80 €",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilterChip(
                    selected = hidden,
                    onClick = { hidden = !hidden },
                    label = { Text(if (hidden) "Auge: Diskret" else "Auge: Sichtbar", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun DemoBetaBudgetAlertsRollover() {
    var rollover by remember { mutableStateOf(true) }
    val effectiveGoal = if (rollover) 445.0 else 400.0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Einkaufs-Budget Juni: ${String.format(Locale.GERMAN, "%.2f €", effectiveGoal)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (rollover) "400,00 € Basis + 45,00 € Restbudget aus Mai · Warnung bei 80 % & 100 %" else "400,00 € Basis-Budget · Warnung bei 80 % & 100 %",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FilterChip(
            selected = rollover,
            onClick = { rollover = !rollover },
            label = {
                Text(
                    if (rollover) "Restbudget-Übertrag aktiv" else "Übertrag aktivieren",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        )
    }
}
