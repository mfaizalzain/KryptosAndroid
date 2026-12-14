package com.kryptos.vault.ui.edit

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import com.fmz.kryptos.R
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.data.Template
import com.kryptos.vault.data.VaultEntry
import com.kryptos.vault.data.templateFromShareId
import com.kryptos.vault.ui.VaultViewModel
import com.kryptos.vault.ui.cards.CompactHeroCard
import com.kryptos.vault.ui.components.NativeAdCard
import com.kryptos.vault.ui.scan.QrPayloads
import com.kryptos.vault.ui.theme.AppShapeCard
import com.kryptos.vault.ui.theme.AppShapeChip
import com.kryptos.vault.ui.theme.AppShapeContainer
import com.kryptos.vault.ui.theme.AppShapeInput
import com.kryptos.vault.ui.theme.KryptosThemeTokens
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ScanResultKeys {
    const val PARSED_FIELDS_JSON = "scan_parsed_fields_json"
    const val RAW_TEXT = "scan_raw_text"
    const val ATTACHMENT = "scan_attachment"
    const val NFC_PREFILL_FIELDS_JSON = "nfc_prefill_fields_json"
    const val PREFILL_TEMPLATE = "prefill_template"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditScreen(
    id: Long,
    viewModel: VaultViewModel,
    onDone: () -> Unit,
    onScan: (Template) -> Unit,
    onQrScan: () -> Unit = {},
    onNfcScan: (Template, String) -> Unit = { _, _ -> },
    savedStateHandle: SavedStateHandle? = null,
) {
    val scope = rememberCoroutineScope()
    var loaded by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var titleError by rememberSaveable { mutableStateOf(false) }
    var template by rememberSaveable(stateSaver = TemplateSaver) { mutableStateOf(Template.ID_CARD) }
    val fields = rememberSaveable(saver = FieldsListSaver) { mutableStateListOf<Pair<String, String>>() }
    var existingAttachment by remember { mutableStateOf<ByteArray?>(null) }
    var existingCreatedAt by remember { mutableStateOf<Long?>(null) }
    var duplicateToConfirm by remember { mutableStateOf<VaultEntry?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val adsRemoved by viewModel.adsRemoved.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var datePickerTargetIndex by remember { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val titleFocusRequester = remember { FocusRequester() }
    val tokens = KryptosThemeTokens.colors

    fun doSave(force: Boolean = false) {
        if (isSaving) return

        if (title.isBlank()) {
            titleError = true
            scope.launch {
                val formIndex = if (template == Template.QR_CODE) 4 else 3
                listState.animateScrollToItem(formIndex)
                titleFocusRequester.requestFocus()
                snackbarHostState.showSnackbar("Please enter a title.")
            }
            return
        }
        titleError = false

        val savableFields = fieldsForSave(template, fields.toList())
        val entry = VaultEntry(
            id = id,
            template = template,
            title = title,
            fieldsJson = FieldsCodec.encode(savableFields),
            attachment = existingAttachment,
            createdAt = existingCreatedAt ?: System.currentTimeMillis(),
        )

        isSaving = true

        if (!force) {
            val dup = viewModel.findDuplicate(entry)
            if (dup != null) {
                duplicateToConfirm = dup
                isSaving = false
                return
            }
        }

        scope.launch {
            try {
                kotlinx.coroutines.withTimeout(10000) {
                    viewModel.upsert(entry)
                }
                onDone()
            } catch (t: Throwable) {
                snackbarHostState.showSnackbar("Error: ${t.localizedMessage ?: "Failed to save"}")
                isSaving = false
            }
        }
    }

    LaunchedEffect(id) {
        if (loaded) return@LaunchedEffect

        val prefillTemplate = savedStateHandle?.get<String>(ScanResultKeys.PREFILL_TEMPLATE)
            ?.let { runCatching { Template.valueOf(it) }.getOrNull() }

        if (id != 0L) {
            viewModel.get(id)?.let { e ->
                title = e.title
                template = e.template
                fields.clear()
                val decoded = FieldsCodec.decode(e.fieldsJson).map { (k, v) ->
                    val isExpiry = e.template == Template.PAYMENT_CARD && isExpiryField(k)
                    k to if (isExpiry) v.filter { it.isDigit() }.take(4) else v
                }
                fields.addAll(decoded)
                existingAttachment = e.attachment
                existingCreatedAt = e.createdAt
            }
        } else {
            if (prefillTemplate != null) {
                template = prefillTemplate
            }
            if (fields.isEmpty()) {
                defaultFieldsFor(template).forEach { fields.add(it to "") }
            }
        }
        loaded = true
        savedStateHandle?.remove<String>(ScanResultKeys.PREFILL_TEMPLATE)
    }

    val parsedJsonState = savedStateHandle
        ?.getStateFlow<String?>(ScanResultKeys.PARSED_FIELDS_JSON, null)
        ?.collectAsState()
    LaunchedEffect(parsedJsonState?.value, loaded) {
        if (!loaded) return@LaunchedEffect
        val handle = savedStateHandle ?: return@LaunchedEffect
        val parsedJson: String? = handle[ScanResultKeys.PARSED_FIELDS_JSON]
        val rawText: String? = handle[ScanResultKeys.RAW_TEXT]
        val attachment: ByteArray? = handle[ScanResultKeys.ATTACHMENT]
        if (parsedJson == null && rawText == null && attachment == null) return@LaunchedEffect
        val parsed = parsedJson?.let { FieldsCodec.decode(it) }.orEmpty()
        if (parsed.isNotEmpty()) {
            parsed.forEach { (key, value) ->
                if (value.isBlank()) return@forEach
                val isExpiry = template == Template.PAYMENT_CARD && isExpiryField(key)
                val sanitizedValue = if (isExpiry) value.filter { it.isDigit() }.take(4) else value

                val idx = fields.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                if (idx >= 0) fields[idx] = fields[idx].first to sanitizedValue
                else fields.add(key to sanitizedValue)
            }
        } else if (!rawText.isNullOrBlank()) {
            val sharedEntry = runCatching {
                val json = JSONObject(rawText)
                val isSharedPayload = json.optInt("kryptos") == 1 || json.optString("type") == "kryptos_entry"
                if (!isSharedPayload) return@runCatching null
                val sharedTemplate = templateFromShareId(json.optString("template")) ?: return@runCatching null
                val sharedFields = json.optJSONObject("fields") ?: return@runCatching null
                val map = mutableListOf<Pair<String, String>>()
                val keys = sharedFields.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map.add(key to sharedFields.get(key).toString())
                }
                Triple(sharedTemplate, json.optString("title"), map)
            }.getOrNull()

            val qrParsed = if (sharedEntry == null) {
                runCatching {
                    val json = JSONObject(rawText)
                    val map = mutableListOf<Pair<String, String>>()
                    val keys = json.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        map.add(key to json.get(key).toString())
                    }
                    map
                }.getOrNull()
            } else {
                null
            }

            if (sharedEntry != null) {
                val (sharedTemplate, sharedTitle, sharedFields) = sharedEntry
                template = sharedTemplate
                if (sharedTitle.isNotBlank()) title = sharedTitle
                fields.clear()
                defaultFieldsFor(sharedTemplate).forEach { fields.add(it to "") }
                sharedFields.forEach { (key, value) ->
                    val isExpiry = sharedTemplate == Template.PAYMENT_CARD && isExpiryField(key)
                    val sanitizedValue = if (isExpiry) value.filter { it.isDigit() }.take(4) else value

                    val idx = fields.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                    if (idx >= 0) fields[idx] = fields[idx].first to sanitizedValue
                    else fields.add(key to sanitizedValue)
                }
            } else if (qrParsed != null) {
                qrParsed.forEach { (key, value) ->
                    val idx = fields.indexOfFirst { it.first.equals(key, ignoreCase = true) }
                    if (idx >= 0) fields[idx] = fields[idx].first to value
                    else fields.add(key to value)
                }
            } else {
                val targetField = if (template == Template.QR_CODE) "Data" else "Scanned text"
                val idx = fields.indexOfFirst { it.first.equals(targetField, ignoreCase = true) }
                if (idx >= 0) fields[idx] = fields[idx].first to rawText.trim()
                else fields.add(targetField to rawText.trim())
            }
        }
        if (attachment != null) existingAttachment = attachment
        handle.remove<String>(ScanResultKeys.PARSED_FIELDS_JSON)
        handle.remove<String>(ScanResultKeys.RAW_TEXT)
        handle.remove<ByteArray>(ScanResultKeys.ATTACHMENT)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = if (id == 0L) "New Entry" else "Edit Entry",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Button(
                            onClick = { doSave() },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .height(36.dp),
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (!loaded) return@Scaffold

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                },
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 48.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0. Live Wallet Card Preview
            item(key = "live_preview") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Surface(
                        shape = AppShapeCard,
                        shadowElevation = if (tokens.isDark) 4.dp else 8.dp,
                    ) {
                        CompactHeroCard(
                            template = template,
                            title = title.ifBlank { prettyTemplate(template) },
                            fields = fields.toList(),
                            attachment = existingAttachment,
                        )
                    }
                }
            }

            // 1. Compact Horizontal Template Picker
            item(key = "template_picker") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 22.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(Template.entries, key = { it.name }) { t ->
                            val selected = template == t
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else tokens.cardSurface,
                                label = "TplBg",
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                label = "TplFg",
                            )
                            Surface(
                                onClick = {
                                    template = t
                                    if (id == 0L && fields.all { it.second.isBlank() }) {
                                        fields.clear()
                                        defaultFieldsFor(t).forEach { fields.add(it to "") }
                                    }
                                },
                                shape = AppShapeChip,
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = templateIcon(t),
                                        contentDescription = null,
                                        tint = if (selected) fg else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = prettyTemplate(t),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Smart Quick-Import Action Strip
            if (supportsImportPanel(template)) {
                item(key = "quick_import") {
                    QuickImportStrip(
                        template = template,
                        onScan = { onScan(template) },
                        onNfcScan = { onNfcScan(template, FieldsCodec.encode(fields.toList())) },
                        onQrScan = onQrScan,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // 3. QR Content Type Picker (only for QR_CODE)
            if (template == Template.QR_CODE) {
                item(key = "qr_type_panel") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        QrTypePanel(
                            selected = QrPayloads.selectedType(fields.toList()),
                            onSelect = { type ->
                                fields.clear()
                                fields.addAll(QrPayloads.defaultFields(type))
                                if (title.isBlank()) title = type.defaultQrTitle()
                            },
                        )
                    }
                }
            }

            // 4. Grouped Form Surface (Title + All Fields)
            item(key = "form_card") {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = tokens.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                )
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "DETAILS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Surface(
                        shape = AppShapeContainer,
                        color = tokens.cardSurface,
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    if (it.isNotBlank()) titleError = false
                                },
                                label = { Text(stringResource(R.string.title)) },
                                placeholder = { Text("e.g. Personal ${prettyTemplate(template)}") },
                                isError = titleError,
                                supportingText = if (titleError) {
                                    { Text(stringResource(R.string.title_is_required)) }
                                } else null,
                                shape = AppShapeInput,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(titleFocusRequester),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                ),
                            )

                            fields.forEachIndexed { i, (name, value) ->
                                val isDefault = defaultFieldsFor(template).any { it.equals(name, ignoreCase = true) }
                                EditableFieldRow(
                                    name = name,
                                    value = value,
                                    template = template,
                                    isDefault = isDefault,
                                    isLast = i == fields.lastIndex,
                                    onNameChange = { fields[i] = it to fields[i].second },
                                    onValueChange = { input ->
                                        val currentName = fields[i].first
                                        val isExpiry = template == Template.PAYMENT_CARD && isExpiryField(currentName)
                                        val filtered = if (isNumericField(currentName, template) || isExpiry) {
                                            input.filter { it.isDigit() }.let { if (isExpiry) it.take(4) else it }
                                        } else {
                                            input
                                        }
                                        fields[i] = currentName to filtered
                                    },
                                    onRemove = { fields.removeAt(i) },
                                    onPickDate = { datePickerTargetIndex = i },
                                )
                            }

                            OutlinedButton(
                                onClick = { fields.add("Field" to "") },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.add_field),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            if (!adsRemoved) {
                item(key = "native_ad") {
                    NativeAdCard(
                        adUnitId = "ca-app-pub-1016705366714872/4650414807",
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }

        duplicateToConfirm?.let { dup ->
            AlertDialog(
                onDismissRequest = { duplicateToConfirm = null },
                title = { Text(stringResource(R.string.potential_duplicate)) },
                text = { Text(stringResource(R.string.duplicate_entry_warning, dup.title)) },
                confirmButton = {
                    TextButton(onClick = {
                        duplicateToConfirm = null
                        doSave(force = true)
                    }) { Text(stringResource(R.string.save_anyway)) }
                },
                dismissButton = {
                    TextButton(onClick = { duplicateToConfirm = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }

        datePickerTargetIndex?.let { index ->
            val datePickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { datePickerTargetIndex = null },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            val formatted = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                            fields[index] = fields[index].first to formatted
                        }
                        datePickerTargetIndex = null
                    }) { Text(stringResource(R.string.ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { datePickerTargetIndex = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }
}

@Composable
private fun QuickImportStrip(
    template: Template,
    onScan: () -> Unit,
    onNfcScan: () -> Unit,
    onQrScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = KryptosThemeTokens.colors
    val hint = when (template) {
        Template.PASSPORT -> "Auto-fill from photo page camera scan or ePassport NFC chip."
        Template.PAYMENT_CARD -> "Tap card via NFC for flat cards, or scan embossed cards with camera."
        Template.QR_CODE -> "Scan an existing QR code to import and duplicate it."
        else -> "Auto-fill faster by scanning a document or shared Kryptos QR."
    }
    Surface(
        shape = AppShapeContainer,
        color = tokens.cardSurface,
        border = BorderStroke(1.dp, tokens.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Quick Import",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (supportsCameraScan(template)) {
                    ImportActionButton(
                        icon = Icons.Default.DocumentScanner,
                        label = "Camera",
                        primary = true,
                        onClick = onScan,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (supportsNfcScan(template)) {
                    ImportActionButton(
                        icon = Icons.Default.Nfc,
                        label = "NFC Chip",
                        primary = template == Template.PAYMENT_CARD,
                        onClick = onNfcScan,
                        modifier = Modifier.weight(1f),
                    )
                }
                ImportActionButton(
                    icon = Icons.Default.QrCodeScanner,
                    label = if (template == Template.QR_CODE) "Scan QR" else "Import QR",
                    primary = !supportsCameraScan(template) && !supportsNfcScan(template),
                    onClick = onQrScan,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ImportActionButton(
    icon: ImageVector,
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (primary) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val fg = if (primary) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
