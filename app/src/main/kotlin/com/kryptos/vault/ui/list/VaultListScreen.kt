package com.kryptos.vault.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fmz.kryptos.R
import com.kryptos.vault.KryptosApp
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.data.Template
import com.kryptos.vault.data.VaultEntry
import com.kryptos.vault.ui.VaultViewModel
import com.kryptos.vault.ui.account.AccountSheet
import com.kryptos.vault.ui.cards.CompactHeroCard
import com.kryptos.vault.ui.components.NativeAdCard
import com.kryptos.vault.ui.theme.AppShapeCard
import com.kryptos.vault.ui.theme.AppShapeChip
import com.kryptos.vault.ui.theme.AppShapeInput
import com.kryptos.vault.ui.theme.ExpiryInfo
import com.kryptos.vault.ui.theme.ExpiryState
import com.kryptos.vault.ui.theme.KryptosThemeTokens
import com.kryptos.vault.ui.theme.expiryInfo
import com.kryptos.vault.ui.theme.visuals
import kotlin.math.absoluteValue

private const val STACK_THRESHOLD = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultListScreen(
    viewModel: VaultViewModel,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onQrScan: () -> Unit,
    onSignOut: () -> Unit,
) {
    val entries by viewModel.entries.collectAsState()
    val adsRemoved by viewModel.adsRemoved.collectAsState()
    val ctx = LocalContext.current
    val auth = remember { (ctx.applicationContext as KryptosApp).authManager }
    val photoUrl = auth.currentAccount?.photoUrl
    var showAccount by remember { mutableStateOf(false) }

    VaultListContent(
        entries = entries,
        adsRemoved = adsRemoved,
        photoUrl = photoUrl,
        onOpen = onOpen,
        onAdd = onAdd,
        onQrScan = onQrScan,
        onOpenAccount = { showAccount = true },
    )

    if (showAccount) {
        AccountSheet(
            onDismiss = { showAccount = false },
            onSignOut = {
                showAccount = false
                onSignOut()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaultListContent(
    entries: List<VaultEntry>,
    adsRemoved: Boolean,
    photoUrl: String?,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onQrScan: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<Template?>(null) }
    var filterExpiringOnly by remember { mutableStateOf(false) }

    val expiryMap = remember(entries) {
        entries.associate { it.id to it.expiryInfo() }
    }
    val expiringCount = remember(expiryMap) {
        expiryMap.values.count { it.state != ExpiryState.NONE }
    }

    val grouped = remember(entries) {
        Template.entries.mapNotNull { t ->
            val es = entries.filter { it.template == t }
            if (es.isEmpty()) null else t to es
        }
    }

    val filtered = remember(entries, query, activeCategory, filterExpiringOnly, expiryMap) {
        val q = query.trim().lowercase()
        entries.filter { e ->
            val catOk = activeCategory == null || e.template == activeCategory
            val queryOk = q.isEmpty() || e.matches(q)
            val expOk = !filterExpiringOnly || (expiryMap[e.id]?.state != ExpiryState.NONE)
            catOk && queryOk && expOk
        }
    }

    val subtitle = remember(entries.size, grouped.size) {
        if (entries.isEmpty()) {
            "AES-256 · Zero-knowledge"
        } else {
            val itemLabel = if (entries.size == 1) "1 item" else "${entries.size} items"
            "$itemLabel · Encrypted"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 16.dp, end = 4.dp)
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                RoundedCornerShape(13.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_launcher_monochrome),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
                title = {
                    Column(modifier = Modifier.padding(start = 6.dp)) {
                        Text(
                            text = "My Vault",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = onQrScan,
                        shape = CircleShape,
                        color = KryptosThemeTokens.colors.cardSurface,
                        border = BorderStroke(1.dp, KryptosThemeTokens.colors.cardBorder),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = stringResource(R.string.scan_qr_code),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        onClick = onOpenAccount,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(40.dp),
                    ) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Account",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Account",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (entries.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    text = {
                        Text(
                            text = stringResource(R.string.add_entry),
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = onAdd,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (entries.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                AnimatedVisibility(
                    visible = expiringCount > 0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    ExpiryAlertBanner(
                        count = expiringCount,
                        active = filterExpiringOnly,
                        onToggle = { filterExpiringOnly = !filterExpiringOnly },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    )
                }

                CategoryChips(
                    totalCount = entries.size,
                    grouped = grouped,
                    activeCategory = activeCategory,
                    onCategory = { activeCategory = it },
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            }

            when {
                entries.isEmpty() -> EmptyVaultState(
                    onAdd = onAdd,
                    onQrScan = onQrScan,
                    modifier = Modifier.weight(1f),
                )

                filtered.isEmpty() -> NoMatchesState(
                    query = query,
                    filterExpiringOnly = filterExpiringOnly,
                    onReset = {
                        query = ""
                        activeCategory = null
                        filterExpiringOnly = false
                    },
                    modifier = Modifier.weight(1f),
                )

                else -> {
                    val activeGroups = remember(filtered) {
                        Template.entries.mapNotNull { t ->
                            val es = filtered.filter { it.template == t }
                            if (es.isEmpty()) null else t to es
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 104.dp, top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        activeGroups.forEach { (template, items) ->
                            item(key = "header_${template.name}") {
                                CategoryHeader(template = template, count = items.size)
                            }
                            if (items.size > STACK_THRESHOLD && activeCategory == null) {
                                item(key = "stack_${template.name}") {
                                    EntryStack(
                                        entries = items,
                                        expiryMap = expiryMap,
                                        onOpen = onOpen,
                                    )
                                }
                            } else {
                                items(items, key = { "row_${it.id}" }) { entry ->
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        HeroCardTile(
                                            entry = entry,
                                            expiryInfo = expiryMap[entry.id],
                                            onClick = { onOpen(entry.id) },
                                        )
                                    }
                                }
                            }
                        }
                        if (!adsRemoved) {
                            item(key = "native_ad") {
                                NativeAdCard(
                                    adUnitId = "ca-app-pub-1016705366714872/4650414807",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpiryAlertBanner(
    count: Int,
    active: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = KryptosThemeTokens.colors
    val bg by animateColorAsState(
        targetValue = if (active) tokens.warning else tokens.warningContainer,
        label = "ExpiryBannerBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.surface else tokens.warning,
        label = "ExpiryBannerFg",
    )
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, tokens.warning.copy(alpha = if (active) 0f else 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (count == 1) "1 item expired or expiring soon" else "$count items expired or expiring soon",
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (active) "Show all" else "Filter",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val tokens = KryptosThemeTokens.colors

    Surface(
        shape = AppShapeInput,
        color = tokens.cardSurface,
        border = BorderStroke(1.dp, tokens.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_vault_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(
    totalCount: Int,
    grouped: List<Pair<Template, List<VaultEntry>>>,
    activeCategory: Template?,
    onCategory: (Template?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "chip_all") {
            CategoryPill(
                label = "All",
                count = totalCount,
                icon = null,
                selected = activeCategory == null,
                onClick = { onCategory(null) },
            )
        }
        items(grouped, key = { it.first.name }) { (template, items) ->
            val visuals = template.visuals()
            CategoryPill(
                label = visuals.pluralLabel,
                count = items.size,
                icon = visuals.icon,
                selected = activeCategory == template,
                onClick = { onCategory(if (activeCategory == template) null else template) },
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    count: Int,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = KryptosThemeTokens.colors
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else tokens.cardSurface,
        label = "ChipBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        label = "ChipFg",
    )
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder

    Surface(
        onClick = onClick,
        shape = AppShapeChip,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) contentColor else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = if (selected) 0.8f else 0.55f),
            )
        }
    }
}

@Composable
private fun CategoryHeader(template: Template, count: Int) {
    val visuals = template.visuals()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = visuals.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = visuals.pluralLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (count == 1) "1 item" else "$count items · Swipe",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyVaultState(
    onAdd: () -> Unit,
    onQrScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.size(88.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.vault_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Store passports, payment cards, IDs, API keys, and notes — encrypted locally with AES-256.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAdd,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Add Your First Item",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = onQrScan,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Scan QR Code",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun NoMatchesState(
    query: String,
    filterExpiringOnly: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.vault_no_match_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = if (query.isNotBlank()) {
                    stringResource(R.string.vault_no_match, query)
                } else if (filterExpiringOnly) {
                    "No expiring items match the current category."
                } else {
                    "Try clearing your active filter."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Clear filters")
            }
        }
    }
}

@Composable
private fun HeroCardTile(
    entry: VaultEntry,
    expiryInfo: ExpiryInfo?,
    onClick: () -> Unit,
) {
    val fields = remember(entry.fieldsJson) {
        runCatching { FieldsCodec.decode(entry.fieldsJson) }.getOrDefault(emptyList())
    }
    Surface(
        onClick = onClick,
        shape = AppShapeCard,
        shadowElevation = if (KryptosThemeTokens.colors.isDark) 4.dp else 8.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompactHeroCard(
            template = entry.template,
            title = entry.title.ifBlank { entry.template.visuals().singularLabel },
            fields = fields,
            attachment = entry.attachment,
            expiryInfo = expiryInfo,
        )
    }
}

@Composable
private fun EntryStack(
    entries: List<VaultEntry>,
    expiryMap: Map<Long, ExpiryInfo>,
    onOpen: (Long) -> Unit,
) {
    val pagerState: PagerState = rememberPagerState(pageCount = { entries.size })
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(start = 16.dp, end = 38.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val rawOffset = pagerState.currentPage - page + pagerState.currentPageOffsetFraction
            val absOffset = rawOffset.absoluteValue.coerceIn(0f, 1.5f)
            val scale by animateFloatAsState(
                targetValue = 1f - (absOffset.coerceAtMost(1f) * 0.045f),
                label = "CardScale",
            )
            val alpha by animateFloatAsState(
                targetValue = 1f - (absOffset.coerceAtMost(1f) * 0.28f),
                label = "CardAlpha",
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            ) {
                val item = entries[page]
                HeroCardTile(
                    entry = item,
                    expiryInfo = expiryMap[item.id],
                    onClick = { onOpen(item.id) },
                )
            }
        }

        if (entries.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(entries.size.coerceAtMost(10)) { index ->
                    val isSelected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 20.dp else 6.dp,
                        label = "DotWidth",
                    )
                    val color by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "DotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

private fun VaultEntry.matches(q: String): Boolean {
    if (title.lowercase().contains(q)) return true
    val visuals = template.visuals()
    if (visuals.singularLabel.lowercase().contains(q) || visuals.pluralLabel.lowercase().contains(q)) return true
    return FieldsCodec.decode(fieldsJson).any { (k, v) ->
        k.lowercase().contains(q) || v.lowercase().contains(q)
    }
}
