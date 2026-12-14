package com.kryptos.vault.ui.cards

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PermIdentity
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kryptos.vault.ui.theme.ExpiryInfo
import com.kryptos.vault.ui.theme.ExpiryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun PhotoSlot(bytes: ByteArray?, modifier: Modifier) {
    var bmp by remember(bytes) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(bytes) {
        if (bytes != null) {
            val decoded = withContext(Dispatchers.Default) {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            bmp = decoded
        } else {
            bmp = null
        }
    }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center,
    ) {
        val currentBmp = bmp
        if (currentBmp != null) {
            Image(
                bitmap = currentBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PermIdentity,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
internal fun CardCategoryBadge(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDarkText = contentColor != Color.White
    val bg = if (isDarkText) contentColor.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f)
    val border = if (isDarkText) contentColor.copy(alpha = 0.18f) else accentColor.copy(alpha = 0.35f)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, border, CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDarkText) accentColor else accentColor,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = contentColor.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
    }
}

@Composable
internal fun CardExpiryPill(
    expiryInfo: ExpiryInfo?,
    modifier: Modifier = Modifier,
) {
    val info = expiryInfo ?: return
    if (info.state == ExpiryState.NONE || info.label == null) return
    val isExpired = info.state == ExpiryState.EXPIRED
    val bg = if (isExpired) Color(0xFFD93025).copy(alpha = 0.90f) else Color(0xFFF5A623).copy(alpha = 0.92f)
    val fg = if (isExpired) Color.White else Color(0xFF1A1200)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = info.label.uppercase(),
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
        )
    }
}

/** Realistic brushed metallic gold EMV chip drawn cleanly with Compose Canvas. */
@Composable
internal fun EmvChipGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(width = 38.dp, height = 28.dp)) {
        val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFFF6DF97),
                    Color(0xFFD6AE52),
                    Color(0xFFEBD07C),
                ),
            ),
            cornerRadius = radius,
        )
        val lineColor = Color(0xFF7B5B18).copy(alpha = 0.55f)
        val stroke = 1.dp.toPx()
        // Outer rim
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            cornerRadius = radius,
            style = Stroke(width = 0.8.dp.toPx()),
        )
        // EMV circuit geometry
        val w = size.width
        val h = size.height
        drawLine(lineColor, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = stroke)
        drawLine(lineColor, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = stroke)
        drawLine(lineColor, Offset(0f, h * 0.35f), Offset(w * 0.34f, h * 0.35f), strokeWidth = stroke)
        drawLine(lineColor, Offset(0f, h * 0.65f), Offset(w * 0.34f, h * 0.65f), strokeWidth = stroke)
        drawLine(lineColor, Offset(w * 0.66f, h * 0.35f), Offset(w, h * 0.35f), strokeWidth = stroke)
        drawLine(lineColor, Offset(w * 0.66f, h * 0.65f), Offset(w, h * 0.65f), strokeWidth = stroke)
        drawLine(lineColor, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), strokeWidth = stroke)
    }
}

@Composable
internal fun LabelValue(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    valueSp: Int = 14,
    mono: Boolean = false,
    onCopy: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.then(if (onCopy != null) Modifier.clickable(onClick = onCopy) else Modifier),
    ) {
        Text(
            text = label.uppercase(),
            color = labelColor,
            fontSize = 9.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value.ifBlank { "\u2014" },
            color = valueColor,
            style = TextStyle(
                fontSize = valueSp.sp,
                fontFamily = if (mono) Mono else FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = if (mono) "tnum" else null,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun maskCardNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val last4 = digits.takeLast(4).padStart(4, '\u2022')
    return "\u2022\u2022\u2022\u2022 \u2022\u2022\u2022\u2022 \u2022\u2022\u2022\u2022 " + last4
}
