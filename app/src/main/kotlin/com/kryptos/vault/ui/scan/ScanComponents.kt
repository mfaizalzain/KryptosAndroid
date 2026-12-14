package com.kryptos.vault.ui.scan

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kryptos.vault.data.Template
import com.kryptos.vault.ui.theme.AppShapeContainer
import com.kryptos.vault.ui.theme.BrandGold
import com.kryptos.vault.ui.theme.BrandGoldInk
import com.kryptos.vault.ui.theme.Obsidian800

@Composable
internal fun ScannerFrame(bmp: Bitmap?, busy: Boolean, template: Template) {
    val glowTransition = rememberInfiniteTransition(label = "ScannerBeam")
    val laserY by glowTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "LaserY",
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Obsidian800.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (bmp != null) 1.5.dp else 1.dp,
            color = if (bmp != null) BrandGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Scanned document",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            if (busy) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(Color.Black.copy(alpha = 0.45f))
                    val y = size.height * laserY
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, BrandGold, Color.Transparent),
                        ),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 3.dp.toPx(),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = BrandGold,
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp,
                    )
                    Text(
                        text = "Extracting document details…",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
            } else if (bmp == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val length = 22.dp.toPx()
                    val stroke = 3.dp.toPx()
                    val margin = 18.dp.toPx()
                    val c = BrandGold.copy(alpha = 0.7f)

                    drawLine(c, Offset(margin, margin), Offset(margin + length, margin), stroke, StrokeCap.Round)
                    drawLine(c, Offset(margin, margin), Offset(margin, margin + length), stroke, StrokeCap.Round)

                    drawLine(c, Offset(size.width - margin, margin), Offset(size.width - margin - length, margin), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width - margin, margin), Offset(size.width - margin, margin + length), stroke, StrokeCap.Round)

                    drawLine(c, Offset(margin, size.height - margin), Offset(margin + length, size.height - margin), stroke, StrokeCap.Round)
                    drawLine(c, Offset(margin, size.height - margin), Offset(margin, size.height - margin - length), stroke, StrokeCap.Round)

                    drawLine(c, Offset(size.width - margin, size.height - margin), Offset(size.width - margin - length, size.height - margin), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width - margin, size.height - margin), Offset(size.width - margin, size.height - margin - length), stroke, StrokeCap.Round)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DocumentScanner,
                        contentDescription = null,
                        tint = BrandGold,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = if (template == Template.PAYMENT_CARD) {
                            "Place your card on a flat surface. For modern flat cards, NFC chip scanning gives the best results."
                        } else {
                            "Position your document in bright, even lighting. Kryptos automatically crops edges and extracts fields on-device."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AutoFillPreview(parsed: Map<String, String>, capturedBitmap: Bitmap?, rawText: String) {
    if (parsed.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "EXTRACTED FIELDS",
                style = MaterialTheme.typography.labelSmall,
                color = BrandGold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp),
            )
            Surface(
                shape = AppShapeContainer,
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    val entries = parsed.entries.toList()
                    entries.forEachIndexed { index, (k, v) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.padding(end = 12.dp),
                            )
                            Text(
                                text = v,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (index < entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.75.dp,
                                color = Color.White.copy(alpha = 0.08f),
                            )
                        }
                    }
                }
            }
        }
    } else if (capturedBitmap != null && rawText.isNotBlank()) {
        Surface(
            shape = AppShapeContainer,
            color = Color.White.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Recognized Text",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandGold,
                )
                Text(
                    text = rawText.take(280) + if (rawText.length > 280) "\u2026" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
internal fun ScanControls(
    capturedBitmap: Bitmap?,
    hasExtractedFields: Boolean,
    onUse: () -> Unit,
    onRescan: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (capturedBitmap != null) {
            Button(
                onClick = onUse,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGold,
                    contentColor = BrandGoldInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (hasExtractedFields) "Use Extracted Fields" else "Use Scanned Image",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRescan,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rescan", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(alpha = 0.8f)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Discard", fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Button(
                onClick = onRescan,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandGold,
                    contentColor = BrandGoldInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Open Document Scanner",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("Cancel", fontWeight = FontWeight.Medium)
            }
        }
    }
}
