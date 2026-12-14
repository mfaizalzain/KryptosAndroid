package com.kryptos.vault.ui.nfc

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.tech.IsoDep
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.nfc.CardNfcReader
import com.kryptos.vault.ui.cards.EmvChipGraphic
import com.kryptos.vault.ui.findActivity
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
fun NfcCardScanScreen(
    onCancel: () -> Unit,
    onApply: (parsedFieldsJson: String) -> Unit,
) {
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.findActivity() }
    val currentOnApply by rememberUpdatedState(onApply)
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf("Ready — hold card to back of phone") }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val nfcAdapter = remember { NfcAdapter.getDefaultAdapter(ctx) }
    val nfcReady = nfcAdapter != null && nfcAdapter.isEnabled

    val callback = remember {
        NfcAdapter.ReaderCallback { tag ->
            val isoDep = IsoDep.get(tag) ?: return@ReaderCallback
            scope.launch {
                working = true
                error = null
                status = "Reading encrypted chip…"
                try {
                    val result = withContext(Dispatchers.IO) {
                        CardNfcReader.read(isoDep)
                    }
                    val fields = listOf(
                        "Number" to result.pan,
                        "Expiry" to (result.expiry ?: ""),
                        "Issuer" to (result.type ?: ""),
                    )
                    currentOnApply(FieldsCodec.encode(fields))
                } catch (t: Throwable) {
                    error = t.message ?: "Read failed. Reposition card and hold steady."
                    status = "Ready — hold card to back of phone"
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
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
            nfcAdapter.enableReaderMode(activity, callback, flags, null)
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
                        Text(
                            text = "Scan Payment Card",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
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
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "CONTACTLESS EMV READER",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandGold,
                        letterSpacing = 1.6.sp,
                    )
                    Text(
                        text = "Hold your card flat against the back of your phone",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "Reads card number and expiry offline via NFC. Your CVV is never read or transmitted.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.62f),
                    )

                    if (nfcAdapter == null) {
                        Spacer(Modifier.height(4.dp))
                        NoticeChip("This device does not support NFC")
                    } else if (!nfcAdapter.isEnabled) {
                        Spacer(Modifier.height(4.dp))
                        NoticeChip(
                            text = "NFC is turned off · Tap to open Settings",
                            onClick = {
                                runCatching {
                                    ctx.startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
                                }
                            },
                        )
                    }
                }

                // Radar Pulse + Luxury Glass EMV Card
                Box(
                    modifier = Modifier
                        .height(260.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "CardRadar")
                    val wave1 by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 2.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Wave1",
                    )
                    val alpha1 by infiniteTransition.animateFloat(
                        initialValue = 0.38f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Alpha1",
                    )
                    val wave2 by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 2.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2600, delayMillis = 1300, easing = LinearOutSlowInEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "Wave2",
                    )
                    val alpha2 by infiniteTransition.animateFloat(
                        initialValue = 0.38f,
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
                        !nfcReady -> Color.White.copy(alpha = 0.15f)
                        working -> BrandGold
                        else -> BrandGold.copy(alpha = 0.65f)
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseRadius = 74.dp.toPx()
                        if (nfcReady) {
                            drawCircle(radarColor, baseRadius * wave1, alpha = alpha1, style = Stroke(1.5.dp.toPx()))
                            drawCircle(radarColor, baseRadius * wave2, alpha = alpha2, style = Stroke(1.5.dp.toPx()))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Obsidian800,
                        modifier = Modifier
                            .size(width = 204.dp, height = 128.dp)
                            .border(
                                BorderStroke(1.25.dp, BrandGold.copy(alpha = if (nfcReady) 0.5f else 0.18f)),
                                RoundedCornerShape(18.dp),
                            ),
                        shadowElevation = 12.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF23293A), Color(0xFF141824)),
                                    ),
                                ),
                        ) {
                            EmvChipGraphic(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 18.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.Nfc,
                                contentDescription = null,
                                tint = if (working) BrandGold else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(16.dp)
                                    .size(26.dp),
                            )
                            Text(
                                text = "\u2022\u2022\u2022\u2022  \u2022\u2022\u2022\u2022  \u2022\u2022\u2022\u2022",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 13.sp,
                                letterSpacing = 1.sp,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 18.dp, bottom = 14.dp),
                            )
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val statusTint = when {
                        error != null -> ErrorDark
                        working -> BrandGold
                        else -> Color.White.copy(alpha = 0.85f)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = statusTint.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.28f)),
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
                                    color = statusTint,
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = error ?: status,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = statusTint,
                                textAlign = TextAlign.Center,
                            )
                        }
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
}
