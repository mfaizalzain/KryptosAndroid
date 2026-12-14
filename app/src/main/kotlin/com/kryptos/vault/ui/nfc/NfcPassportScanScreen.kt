package com.kryptos.vault.ui.nfc

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fmz.kryptos.R
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.nfc.PassportNfcReader
import com.kryptos.vault.ui.findActivity
import com.kryptos.vault.ui.theme.AppShapeContainer
import com.kryptos.vault.ui.theme.AppShapeInput
import com.kryptos.vault.ui.theme.BrandGold
import com.kryptos.vault.ui.theme.ErrorDark
import com.kryptos.vault.ui.theme.Obsidian800
import com.kryptos.vault.ui.theme.Obsidian850
import com.kryptos.vault.ui.theme.Obsidian950
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcPassportScanScreen(
    prefillFieldsJson: String?,
    onCancel: () -> Unit,
    onApply: (parsedFieldsJson: String, attachment: ByteArray?) -> Unit,
) {
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.findActivity() }
    val currentOnApply by rememberUpdatedState(onApply)
    val scope = rememberCoroutineScope()

    var docNumber by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var prefilled by remember { mutableStateOf(false) }

    LaunchedEffect(prefillFieldsJson) {
        if (prefilled || prefillFieldsJson.isNullOrBlank()) return@LaunchedEffect
        val fields = FieldsCodec.decode(prefillFieldsJson).associate { it.first.lowercase() to it.second }
        docNumber = fields["passport number"].orEmpty().uppercase().filter { it.isLetterOrDigit() }
        dob = mrzDate(fields["date of birth"].orEmpty())
        expiry = mrzDate(fields["expiry"].orEmpty())
        prefilled = true
    }

    val nfcAdapter = remember { NfcAdapter.getDefaultAdapter(ctx) }
    val readyToScan = docNumber.length in 6..14 &&
        dob.length == 6 && dob.all { it.isDigit() } &&
        expiry.length == 6 && expiry.all { it.isDigit() }

    val callback = remember {
        NfcAdapter.ReaderCallback { tag ->
            val isoDep = IsoDep.get(tag) ?: return@ReaderCallback
            isoDep.timeout = 20_000
            scope.launch {
                val localDocNumber = docNumber
                val localDob = dob
                val localExpiry = expiry
                val isReady = localDocNumber.length in 6..14 &&
                    localDob.length == 6 && localDob.all { it.isDigit() } &&
                    localExpiry.length == 6 && localExpiry.all { it.isDigit() }

                if (!isReady) {
                    status = "Please complete passport details before scanning."
                    return@launch
                }

                working = true
                status = "Reading ePassport chip…"
                try {
                    val result = withContext(Dispatchers.IO) {
                        PassportNfcReader.read(isoDep, localDocNumber, localDob, localExpiry)
                    }
                    val (json, attachment) = encodeScanResult(result)
                    status = "Done."
                    currentOnApply(json, attachment)
                } catch (t: Throwable) {
                    status = "Read failed: ${t.message ?: t.javaClass.simpleName}. Re-check details and hold steady."
                } finally {
                    working = false
                }
            }
        }
    }

    DisposableEffect(callback, activity) {
        if (activity != null && nfcAdapter != null && nfcAdapter.isEnabled) {
            val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
            val opts = Bundle().apply {
                putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 1500)
            }
            nfcAdapter.enableReaderMode(activity, callback, flags, opts)
        }
        onDispose {
            if (activity != null) {
                nfcAdapter?.disableReaderMode(activity)
            }
        }
    }

    val backgroundBrush = Brush.verticalGradient(colors = listOf(Obsidian950, Obsidian850))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Scan ePassport Chip",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "ICAO 9303 biometric reader",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.58f),
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onCancel) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = "Enter the 3 unlock fields from your passport photo page, then rest your phone flat against the passport cover.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.68f),
                )

                when {
                    nfcAdapter == null -> NoticeChip("This device lacks NFC hardware")
                    !nfcAdapter.isEnabled -> NoticeChip(
                        text = "NFC is turned off · Tap to open Settings",
                        onClick = {
                            runCatching { ctx.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
                        },
                    )
                }

                // Grouped MRZ Unlock Fields
                val textFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandGold,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedLabelColor = BrandGold,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.56f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = BrandGold,
                    focusedContainerColor = Color.White.copy(alpha = 0.04f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                )

                Surface(
                    shape = AppShapeContainer,
                    color = Color.White.copy(alpha = 0.04f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = docNumber,
                            onValueChange = { docNumber = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                            label = { Text(stringResource(R.string.passport_number)) },
                            supportingText = {
                                Text(
                                    stringResource(R.string.as_printed_on_the_passport_photo_page),
                                    color = Color.White.copy(alpha = 0.45f),
                                )
                            },
                            shape = AppShapeInput,
                            modifier = Modifier.fillMaxWidth(),
                            colors = textFieldColors,
                            singleLine = true,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it.filter(Char::isDigit).take(6) },
                                label = { Text(stringResource(R.string.dob_yymmdd)) },
                                shape = AppShapeInput,
                                modifier = Modifier.weight(1f),
                                colors = textFieldColors,
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = expiry,
                                onValueChange = { expiry = it.filter(Char::isDigit).take(6) },
                                label = { Text(stringResource(R.string.expiry_yymmdd)) },
                                shape = AppShapeInput,
                                modifier = Modifier.weight(1f),
                                colors = textFieldColors,
                                singleLine = true,
                            )
                        }
                    }
                }

                // Passport NFC Radar Animation
                Box(
                    modifier = Modifier
                        .height(188.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "PassportRadar")
                    val wave1 by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 2.1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Wave1",
                    )
                    val alpha1 by infiniteTransition.animateFloat(
                        initialValue = 0.36f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Alpha1",
                    )
                    val wave2 by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 2.1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, delayMillis = 1300, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Wave2",
                    )
                    val alpha2 by infiniteTransition.animateFloat(
                        initialValue = 0.36f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, delayMillis = 1300, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Alpha2",
                    )
                    val sweepPosition by infiniteTransition.animateFloat(
                        initialValue = 0.08f,
                        targetValue = 0.92f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "Sweep",
                    )

                    val radarColor = when {
                        !readyToScan -> Color.White.copy(alpha = 0.14f)
                        working -> BrandGold
                        else -> BrandGold.copy(alpha = 0.65f)
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseRadius = 56.dp.toPx()
                        if (readyToScan) {
                            drawCircle(radarColor, baseRadius * wave1, alpha = alpha1, style = Stroke(1.5.dp.toPx()))
                            drawCircle(radarColor, baseRadius * wave2, alpha = alpha2, style = Stroke(1.5.dp.toPx()))
                        } else {
                            drawCircle(radarColor, baseRadius, style = Stroke(1.dp.toPx()))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (readyToScan) Obsidian800 else Color.White.copy(alpha = 0.05f),
                        modifier = Modifier
                            .size(width = 96.dp, height = 132.dp)
                            .border(
                                BorderStroke(
                                    1.25.dp,
                                    if (readyToScan) BrandGold.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f),
                                ),
                                RoundedCornerShape(14.dp),
                            ),
                        shadowElevation = 8.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(34.dp),
                                    tint = if (readyToScan) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                                Icon(
                                    Icons.Filled.Nfc,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                    tint = if (readyToScan) BrandGold else Color.White.copy(alpha = 0.25f),
                                )
                            }
                            if (working) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val y = size.height * sweepPosition
                                    drawLine(
                                        brush = Brush.horizontalGradient(
                                            listOf(Color.Transparent, BrandGold, Color.Transparent),
                                        ),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 2.5.dp.toPx(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Friendly Status Pill
                val isFailed = status?.contains("failed", ignoreCase = true) == true
                val statusLabel = when {
                    !readyToScan -> "Complete the 3 fields above to enable chip scan"
                    working -> "Reading ePassport chip — hold steady…"
                    isFailed -> "Read failed — adjust position and try again"
                    else -> "Ready — hold passport against back of phone"
                }
                val statusColor = when {
                    !readyToScan -> Color.White.copy(alpha = 0.55f)
                    working -> BrandGold
                    isFailed -> ErrorDark
                    else -> Color.White.copy(alpha = 0.88f)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = statusColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.26f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (working) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = statusColor,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (isFailed && status != null) {
                    Text(
                        text = status!!,
                        color = ErrorDark,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Cancel",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
