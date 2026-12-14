package com.kryptos.vault.ui.detail

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fmz.kryptos.R
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.data.Template
import com.kryptos.vault.data.VaultEntry
import com.kryptos.vault.data.shareId
import com.kryptos.vault.security.SecureClipboard
import com.kryptos.vault.ui.VaultViewModel
import com.kryptos.vault.ui.cards.HeroCard
import com.kryptos.vault.ui.cards.Mono
import com.kryptos.vault.ui.components.NativeAdCard
import com.kryptos.vault.ui.scan.QrGenerator
import com.kryptos.vault.ui.scan.QrSharer
import com.kryptos.vault.ui.theme.AppShapeContainer
import com.kryptos.vault.ui.theme.AppShapeSheet
import com.kryptos.vault.ui.theme.KryptosThemeTokens
import com.kryptos.vault.ui.theme.expiryInfo
import com.kryptos.vault.ui.theme.visuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryDetailScreen(
    id: Long,
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    var entry by remember { mutableStateOf<VaultEntry?>(null) }
    LaunchedEffect(id) { entry = viewModel.get(id) }
    val adsRemoved by viewModel.adsRemoved.collectAsState()
    val ctx = LocalContext.current

    EntryDetailContent(
        entry = entry,
        adsRemoved = adsRemoved,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = { current ->
            viewModel.delete(current)
            onBack()
        },
        onCopyValue = { label, value ->
            SecureClipboard.copy(ctx, label, value)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryDetailContent(
    entry: VaultEntry?,
    adsRemoved: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (VaultEntry) -> Unit,
    onCopyValue: (label: String, value: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val revealed = remember { mutableStateMapOf<Int, Boolean>() }
    var confirmDelete by remember { mutableStateOf(false) }
    var qrData by remember { mutableStateOf<String?>(null) }
    var showAllSecrets by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var copiedIndex by remember { mutableStateOf<Int?>(null) }
    var fullscreenBitmap by remember { mutableStateOf<Bitmap?>(null) }

    fun copyWithFeedback(label: String, value: String, index: Int? = null) {
        onCopyValue(label, value)
        scope.launch {
            if (index != null) {
                copiedIndex = index
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            launch {
                snackbarHostState.showSnackbar(
                    message = "Copied $label · clears in 30s",
                    duration = SnackbarDuration.Short,
                )
            }
            if (index != null) {
                delay(1600)
                if (copiedIndex == index) copiedIndex = null
            }
        }
    }

    fun sharePayload(current: VaultEntry): String {
        val allFields = FieldsCodec.decode(current.fieldsJson)
        val shareFields = if (current.template == Template.QR_CODE) {
            val qrContent = allFields
                .firstOrNull { it.first.equals("Data", ignoreCase = true) || it.first.equals("Content", ignoreCase = true) }
                ?.second
                .orEmpty()
            allFields
                .filterNot { it.first.equals("Data", ignoreCase = true) || it.first.equals("Content", ignoreCase = true) }
                .let { fields -> if (qrContent.isBlank()) fields else listOf("Data" to qrContent) + fields }
        } else {
            allFields
        }
        return JSONObject().apply {
            put("kryptos", 1)
            put("template", current.template.shareId())
            put("title", current.title)
            put("fields", JSONObject().apply {
                shareFields.forEach { put(it.first, it.second) }
            })
        }.toString()
    }

    fun rawQrPayload(current: VaultEntry): String? {
        if (current.template != Template.QR_CODE) return null
        val allFields = FieldsCodec.decode(current.fieldsJson)
        return allFields
            .firstOrNull { it.first.equals("Data", ignoreCase = true) || it.first.equals("Content", ignoreCase = true) }
            ?.second
            ?.takeIf { it.isNotBlank() }
            ?: allFields.firstOrNull()?.second?.takeIf { it.isNotBlank() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Column {
                        Text(
                            text = entry?.title?.ifBlank { entry.template.visuals().singularLabel } ?: "Entry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        entry?.let {
                            Text(
                                text = it.template.visuals().singularLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        onClick = onEdit,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            entry?.let { current ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.share_entry)) },
                                    leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                                    onClick = {
                                        overflowExpanded = false
                                        qrData = sharePayload(current)
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.delete),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        confirmDelete = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        val current = entry ?: return@Scaffold

        val allFields = remember(current.fieldsJson) { FieldsCodec.decode(current.fieldsJson) }
        val detailFields = remember(allFields) { allFields.filter { it.second.isNotBlank() } }
        val hasSecretFields = remember(detailFields, current.template) {
            detailFields.any { looksSecretFor(current.template, it.first) }
        }
        val primaryCopyField = remember(detailFields, current.template) {
            primaryCopyTarget(current.template, detailFields)
        }
        val expiryInfo = remember(current.fieldsJson, current.template) { current.expiryInfo() }

        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 40.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Hero Physical Card
            item(key = "hero") {
                HeroCard(
                    template = current.template,
                    title = current.title,
                    fields = allFields,
                    attachment = current.attachment,
                    expiryInfo = expiryInfo,
                    onCopy = { label, value -> copyWithFeedback(label, value) },
                    onShare = { _, _ -> qrData = sharePayload(current) },
                    interactive = true,
                )
            }

            // 2. Quick Actions Row
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (primaryCopyField != null) {
                        QuickActionTile(
                            icon = Icons.Filled.ContentCopy,
                            label = "Copy ${shortCopyLabel(primaryCopyField.first)}",
                            onClick = { copyWithFeedback(primaryCopyField.first, primaryCopyField.second) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (hasSecretFields) {
                        QuickActionTile(
                            icon = if (showAllSecrets) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            label = if (showAllSecrets) "Hide Secrets" else "Reveal All",
                            highlighted = showAllSecrets,
                            onClick = { showAllSecrets = !showAllSecrets },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    QuickActionTile(
                        icon = Icons.Filled.QrCode2,
                        label = "Share QR",
                        onClick = { qrData = sharePayload(current) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 3. Grouped Details Container
            if (detailFields.isNotEmpty()) {
                item(key = "details_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Saved Details")
                        Surface(
                            shape = AppShapeContainer,
                            color = KryptosThemeTokens.colors.cardSurface,
                            border = BorderStroke(1.dp, KryptosThemeTokens.colors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                detailFields.forEachIndexed { index, (name, value) ->
                                    val isSecret = looksSecretFor(current.template, name)
                                    val show = !isSecret || (revealed[index] == true) || showAllSecrets
                                    val displayValue = if (show) {
                                        value
                                    } else {
                                        "\u2022".repeat(value.length.coerceIn(6, 16))
                                    }
                                    DetailFieldRow(
                                        name = name,
                                        value = displayValue,
                                        isSecret = isSecret,
                                        revealed = show,
                                        copied = copiedIndex == index,
                                        onToggleReveal = {
                                            if (showAllSecrets) {
                                                showAllSecrets = false
                                                revealed[index] = false
                                            } else {
                                                revealed[index] = !(revealed[index] ?: false)
                                            }
                                        },
                                        onCopy = { copyWithFeedback(name, value, index = index) },
                                    )
                                    if (index < detailFields.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.75.dp,
                                            color = KryptosThemeTokens.colors.cardBorder,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Original Attachment Preview
            current.attachment?.let { bytes ->
                item(key = "attachment") {
                    val configuration = LocalConfiguration.current
                    val density = LocalDensity.current
                    val targetWidthPx = with(density) {
                        (configuration.screenWidthDp.dp - 32.dp).toPx().toInt().coerceAtLeast(1)
                    }
                    var bmp by remember(bytes) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(bytes, targetWidthPx) {
                        bmp = withContext(Dispatchers.Default) {
                            decodeSampledBitmap(bytes, targetWidthPx)
                        }
                    }
                    bmp?.let { currentBmp ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Scanned Document")
                            Surface(
                                onClick = { fullscreenBitmap = currentBmp },
                                shape = AppShapeContainer,
                                color = KryptosThemeTokens.colors.cardSurface,
                                border = BorderStroke(1.dp, KryptosThemeTokens.colors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box {
                                    Image(
                                        bitmap = currentBmp.asImageBitmap(),
                                        contentDescription = "Original attachment",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(
                                                (currentBmp.width.toFloat() / currentBmp.height.toFloat())
                                                    .coerceIn(0.65f, 2.2f),
                                            )
                                            .clip(AppShapeContainer),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.62f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ZoomIn,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "Tap to view",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Clipboard Security Notice
            item(key = "security_note") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockClock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.clipboard_security_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!adsRemoved) {
                item(key = "native_ad") {
                    NativeAdCard(
                        adUnitId = "ca-app-pub-1016705366714872/4650414807",
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(stringResource(R.string.delete_this_entry)) },
                text = {
                    Text(stringResource(R.string.delete_entry_warning, current.title.ifBlank { "Untitled" }))
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        onDelete(current)
                    }) {
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }

        qrData?.let { data ->
            QrShareBottomSheet(
                data = data,
                genericData = rawQrPayload(current),
                title = current.title,
                onDismiss = { qrData = null },
            )
        }

        fullscreenBitmap?.let { bmp ->
            AttachmentLightbox(
                bitmap = bmp,
                onDismiss = { fullscreenBitmap = null },
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val tokens = KryptosThemeTokens.colors
    val bg = if (highlighted) MaterialTheme.colorScheme.primaryContainer else tokens.cardSurface
    val fg = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val border = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else tokens.cardBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) fg else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun DetailFieldRow(
    name: String,
    value: String,
    isSecret: Boolean,
    revealed: Boolean,
    copied: Boolean,
    onToggleReveal: () -> Unit,
    onCopy: () -> Unit,
) {
    val isMono = shouldUseMonoField(name)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontFamily = if (isMono) Mono else FontFamily.Default,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = if (isMono) "tnum" else null,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
        if (isSecret) {
            IconButton(onClick = onToggleReveal) {
                Icon(
                    imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (revealed) "Hide" else "Reveal",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        IconButton(onClick = onCopy) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "CopyIcon",
            ) { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = if (isCopied) "Copied" else "Copy",
                    tint = if (isCopied) {
                        KryptosThemeTokens.colors.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QrShareBottomSheet(
    data: String,
    genericData: String?,
    title: String,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showKryptosPayload by remember(data, genericData) { mutableStateOf(genericData == null) }
    val displayData = if (showKryptosPayload || genericData == null) data else genericData
    var bitmap by remember(displayData) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(displayData) {
        bitmap = withContext(Dispatchers.Default) {
            QrGenerator.generate(displayData)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = AppShapeSheet,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (showKryptosPayload) "Share with Kryptos" else "Original QR Code",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (showKryptosPayload) {
                    "Scan this code from another Kryptos device to import this entry offline."
                } else {
                    "Any camera or QR scanner can read this standard QR payload."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (genericData != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SegmentedTogglePill(
                            label = "Original QR",
                            selected = !showKryptosPayload,
                            onClick = { showKryptosPayload = false },
                            modifier = Modifier.weight(1f),
                        )
                        SegmentedTogglePill(
                            label = "Kryptos Import",
                            selected = showKryptosPayload,
                            onClick = { showKryptosPayload = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                modifier = Modifier.size(224.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val currentBmp = bitmap
                    if (currentBmp != null) {
                        Image(
                            bitmap = currentBmp.asImageBitmap(),
                            contentDescription = "QR Code",
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = {
                    bitmap?.let { QrSharer.share(ctx, it, title) }
                },
                enabled = bitmap != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.share_qr_image),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SegmentedTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AttachmentLightbox(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
                .padding(20.dp),
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Full screen document",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center),
            )
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp)
                    .size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private fun primaryCopyTarget(
    template: Template,
    fields: List<Pair<String, String>>,
): Pair<String, String>? {
    val preferred = when (template) {
        Template.PAYMENT_CARD -> listOf("number", "card number")
        Template.PASSPORT -> listOf("passport number")
        Template.ID_CARD -> listOf("id number")
        Template.DRIVERS_LICENSE -> listOf("license number")
        Template.BANK_ACCOUNT -> listOf("account number", "iban")
        Template.TAX_NUMBER -> listOf("tax number")
        Template.API_KEY -> listOf("key", "secret")
        Template.NOTE -> listOf("content")
        Template.QR_CODE -> listOf("data", "content")
        Template.BIRTH_CERTIFICATE -> listOf("registration number", "full name")
    }
    return preferred.firstNotNullOfOrNull { key ->
        fields.firstOrNull { it.first.equals(key, ignoreCase = true) }
    } ?: fields.firstOrNull()
}

private fun shortCopyLabel(name: String): String {
    val n = name.lowercase()
    return when {
        n.contains("number") -> "Number"
        n == "iban" -> "IBAN"
        n == "key" -> "Key"
        n == "content" -> "Note"
        n == "data" -> "Data"
        else -> name.take(10)
    }
}

private fun shouldUseMonoField(name: String): Boolean {
    val lower = name.lowercase()
    return lower.contains("number") || lower.contains("expiry") || lower.contains("cvv") ||
        lower.contains("cvc") || lower == "key" || lower.contains("secret") || lower.contains("token") ||
        lower.contains("pin") || lower.contains("iban")
}

private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

private fun looksSecret(name: String): Boolean {
    val n = name.lowercase()
    return listOf(
        "password", "pin", "cvv", "cvc", "secret", "token", "key", "code", "ssn",
        "account number", "account no", "iban", "tax number", "tax id",
    ).any { it in n }
}

private fun looksSecretFor(template: Template, name: String): Boolean {
    val n = name.lowercase()
    if (template == Template.PAYMENT_CARD && (n == "number" || n.contains("card number"))) return true
    return looksSecret(name)
}
