package com.kryptos.vault.ui.scan

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.data.Template
import com.kryptos.vault.ocr.OcrParsers
import com.kryptos.vault.ocr.OcrScanner
import com.kryptos.vault.ui.findActivity
import com.kryptos.vault.ui.theme.ErrorDark
import com.kryptos.vault.ui.theme.Obsidian850
import com.kryptos.vault.ui.theme.Obsidian950
import com.kryptos.vault.ui.theme.visuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    template: Template,
    onCancel: () -> Unit,
    onApply: (parsedFieldsJson: String, rawText: String, attachment: ByteArray) -> Unit,
) {
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.findActivity() }
    val scope = rememberCoroutineScope()

    var capturedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var parsed by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var rawText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var autoLaunched by remember { mutableStateOf(false) }

    val scanner = remember {
        val opts = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(opts)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        if (activityResult.resultCode != Activity.RESULT_OK) {
            return@rememberLauncherForActivityResult
        }
        val data = GmsDocumentScanningResult.fromActivityResultIntent(activityResult.data)
        val pageUri = data?.pages?.firstOrNull()?.imageUri ?: return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            error = null
            try {
                val bmp = withContext(Dispatchers.IO) {
                    val source = ImageDecoder.createSource(ctx.contentResolver, pageUri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = false
                    }
                }
                capturedBitmap = bmp
                capturedBytes = withContext(Dispatchers.Default) {
                    ByteArrayOutputStream().use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        out.toByteArray()
                    }
                }
                val ocr = withContext(Dispatchers.Default) {
                    runCatching { OcrScanner.extractStructured(bmp, 0) }.getOrNull()
                }
                rawText = ocr?.text.orEmpty()
                parsed = if (ocr != null) OcrParsers.parse(template, ocr) else emptyMap()
            } catch (t: Throwable) {
                error = t.localizedMessage ?: t.javaClass.simpleName
            } finally {
                busy = false
            }
        }
    }

    fun startScan() {
        if (activity != null) {
            scanner.getStartScanIntent(activity)
                .addOnSuccessListener { sender ->
                    launcher.launch(IntentSenderRequest.Builder(sender).build())
                }
                .addOnFailureListener {
                    error = it.localizedMessage ?: "Couldn't start scanner. Make sure Google Play Services is up to date."
                }
        } else {
            error = "Unable to find base Activity context."
        }
    }

    LaunchedEffect(Unit) {
        if (!autoLaunched && capturedBitmap == null) {
            autoLaunched = true
            startScan()
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(Obsidian950, Obsidian850),
    )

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
                                text = "Scan ${template.visuals().singularLabel}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "On-device AI text extraction",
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                ScannerFrame(bmp = capturedBitmap, busy = busy, template = template)

                if (parsed.isNotEmpty() || (capturedBitmap != null && rawText.isNotBlank())) {
                    AutoFillPreview(parsed = parsed, capturedBitmap = capturedBitmap, rawText = rawText)
                }

                error?.let {
                    Text(
                        text = it,
                        color = ErrorDark,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                ScanControls(
                    capturedBitmap = capturedBitmap,
                    hasExtractedFields = parsed.isNotEmpty(),
                    onUse = {
                        val bytes = capturedBytes ?: return@ScanControls
                        val parsedJson = FieldsCodec.encode(parsed.toList())
                        onApply(parsedJson, rawText, bytes)
                    },
                    onRescan = ::startScan,
                    onCancel = onCancel,
                )
            }
        }
    }
}
