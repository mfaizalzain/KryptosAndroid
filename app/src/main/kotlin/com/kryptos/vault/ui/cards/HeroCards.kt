package com.kryptos.vault.ui.cards

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kryptos.vault.data.Template
import com.kryptos.vault.ui.scan.QrGenerator
import com.kryptos.vault.ui.theme.AppShapeCard
import com.kryptos.vault.ui.theme.ExpiryInfo
import com.kryptos.vault.ui.theme.visuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Set of field keys (lowercased) the hero already renders for [template].
 */
fun heroFieldKeys(template: Template): Set<String> = when (template) {
    Template.ID_CARD -> setOf("full name", "id number", "date of birth", "nationality")
    Template.PASSPORT -> setOf("surname", "given names", "passport number", "nationality", "date of birth", "sex", "expiry")
    Template.DRIVERS_LICENSE -> setOf("full name", "license number", "class", "date of birth", "expiry", "country/state")
    Template.BIRTH_CERTIFICATE -> setOf("full name", "date of birth", "place of birth", "father's name", "mother's name", "registration number", "date of issue")
    Template.PAYMENT_CARD -> setOf(
        "cardholder", "number", "card number", "card no", "card no.",
        "expiry", "cvv", "cvc", "security code", "issuer",
    )
    Template.BANK_ACCOUNT -> setOf("bank", "account holder", "account number", "iban", "swift/bic", "pin")
    Template.TAX_NUMBER -> setOf("full name", "tax number", "country")
    Template.API_KEY -> setOf("service", "key", "secret", "environment")
    Template.NOTE -> setOf("content")
    Template.QR_CODE -> setOf("content", "data")
}

@Composable
fun HeroCard(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    onCopy: (label: String, value: String) -> Unit,
    onShare: ((data: String, title: String) -> Unit)? = null,
    interactive: Boolean = true,
    expiryInfo: ExpiryInfo? = null,
) {
    if (interactive) {
        FullHeroCard(
            template = template,
            title = title,
            fields = fields,
            attachment = attachment,
            expiryInfo = expiryInfo,
            onCopy = onCopy,
        )
    } else {
        CompactHeroCard(
            template = template,
            title = title,
            fields = fields,
            attachment = attachment,
            expiryInfo = expiryInfo,
        )
    }
}

@Composable
fun CompactHeroCard(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    modifier: Modifier = Modifier,
    expiryInfo: ExpiryInfo? = null,
) {
    val visuals = template.visuals()
    val shape = heroShape(template)
    val rimColor = if (visuals.contentColor == Color.White) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
            .clip(shape)
            .background(visuals.cardBrush())
            .border(1.dp, rimColor, shape),
    ) {
        CardMetallicSheen(accentColor = visuals.accentColor, isLightCard = visuals.contentColor != Color.White)

        when (template) {
            Template.PAYMENT_CARD -> CompactPaymentCard(title, fields, expiryInfo)
            Template.API_KEY -> CompactSecretCard(
                template = Template.API_KEY,
                title = fields.value("Service").ifBlank { title.ifBlank { "API Key" } },
                primaryValue = maskSecret(fields.firstNonBlank("Key", "Secret")),
                secondaryValue = fields.value("Environment"),
            )
            Template.NOTE -> CompactNoteCard(title, fields)
            Template.QR_CODE -> CompactQrCard(title, fields)
            Template.ID_CARD,
            Template.PASSPORT,
            Template.DRIVERS_LICENSE -> CompactIdentityCard(template, title, fields, attachment, expiryInfo)
            else -> CompactDocumentCard(template, title, fields, attachment, expiryInfo)
        }
    }
}

@Composable
private fun FullHeroCard(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    expiryInfo: ExpiryInfo?,
    onCopy: (String, String) -> Unit,
) {
    val visuals = template.visuals()
    val shape = heroShape(template)
    val rimColor = if (visuals.contentColor == Color.White) {
        Color.White.copy(alpha = 0.18f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(visuals.cardBrush())
            .border(1.dp, rimColor, shape),
    ) {
        CardMetallicSheen(accentColor = visuals.accentColor, isLightCard = visuals.contentColor != Color.White)

        if (template == Template.PAYMENT_CARD) {
            FullPaymentHeroContent(
                title = title,
                fields = fields,
                expiryInfo = expiryInfo,
                onCopy = onCopy,
            )
        } else {
            FullStandardHeroContent(
                template = template,
                title = title,
                fields = fields,
                attachment = attachment,
                expiryInfo = expiryInfo,
                onCopy = onCopy,
            )
        }
    }
}

@Composable
private fun FullPaymentHeroContent(
    title: String,
    fields: List<Pair<String, String>>,
    expiryInfo: ExpiryInfo?,
    onCopy: (String, String) -> Unit,
) {
    val visuals = Template.PAYMENT_CARD.visuals()
    val issuer = fields.value("Issuer")
    val cardTitle = title.ifBlank { issuer.ifBlank { "Payment Card" } }
    val rawNumber = fields.firstNonBlank("Number", "Card number")
    val holder = fields.value("Cardholder")
    val expiry = formattedExpiry(fields.value("Expiry"))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = cardTitle,
                    color = visuals.contentColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (issuer.isNotBlank() && !issuer.equals(cardTitle, ignoreCase = true)) {
                    Text(
                        text = issuer.uppercase(),
                        color = visuals.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }
            }
            CardExpiryPill(expiryInfo = expiryInfo)
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Nfc,
                contentDescription = null,
                tint = visuals.contentColor.copy(alpha = 0.78f),
                modifier = Modifier.size(24.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EmvChipGraphic()
            Text(
                text = maskCardNumber(rawNumber),
                color = visuals.contentColor,
                style = TextStyle(
                    fontSize = 19.sp,
                    fontFamily = Mono,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = rawNumber.isNotBlank()) { onCopy("Card number", rawNumber) }
                    .padding(vertical = 4.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            FullLabelValue(
                label = "Cardholder",
                value = holder,
                labelColor = visuals.contentColor.copy(alpha = 0.56f),
                valueColor = visuals.contentColor,
                onCopy = if (holder.isNotBlank()) ({ onCopy("Cardholder", holder) }) else null,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(16.dp))
            FullLabelValue(
                label = "Valid Thru",
                value = expiry,
                labelColor = visuals.contentColor.copy(alpha = 0.56f),
                valueColor = visuals.contentColor,
                mono = true,
                onCopy = if (expiry.isNotBlank()) ({ onCopy("Expiry", expiry) }) else null,
            )
        }
    }
}

@Composable
private fun FullStandardHeroContent(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    expiryInfo: ExpiryInfo?,
    onCopy: (String, String) -> Unit,
) {
    val visuals = template.visuals()
    val contentColor = visuals.contentColor
    val labelColor = contentColor.copy(alpha = 0.62f)
    val visibleFields = fields.filter { it.second.isNotBlank() }
    val leadFields = primaryFieldsFor(template)
    val primaryFields = visibleFields
        .filter { field -> leadFields.any { field.first.equals(it, ignoreCase = true) } }
        .ifEmpty { visibleFields.take(3) }
    val additionalFields = visibleFields
        .filterNot { field -> primaryFields.any { it.first.equals(field.first, ignoreCase = true) } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top micro-badge row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CardCategoryBadge(
                label = visuals.badgeLabel,
                icon = visuals.icon,
                accentColor = visuals.accentColor,
                contentColor = contentColor,
            )
            CardExpiryPill(expiryInfo = expiryInfo)
        }

        // Main row
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val showSlot = template == Template.QR_CODE ||
                template == Template.ID_CARD ||
                template == Template.PASSPORT ||
                template == Template.DRIVERS_LICENSE ||
                attachment != null
            if (showSlot) {
                FullHeroSlot(template, attachment, fields)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = title.ifBlank { visuals.singularLabel },
                    color = contentColor,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (primaryFields.isEmpty()) {
                    Text(
                        text = "No details yet",
                        color = contentColor.copy(alpha = 0.68f),
                        fontSize = 14.sp,
                    )
                } else {
                    primaryFields.take(if (template == Template.NOTE) 1 else 3).forEach { (name, value) ->
                        FullLabelValue(
                            label = displayLabelFor(template, name),
                            value = displayValueFor(template, name, value),
                            labelColor = labelColor,
                            valueColor = contentColor,
                            maxLines = if (template == Template.NOTE) 6 else 1,
                            mono = shouldUseMono(name),
                            onCopy = { onCopy(name, value) },
                        )
                    }
                }
            }
        }

        if (additionalFields.isNotEmpty() && template != Template.NOTE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(contentColor.copy(alpha = 0.12f)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                additionalFields.chunked(2).take(3).forEach { rowFields ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        rowFields.forEach { (name, value) ->
                            FullLabelValue(
                                label = displayLabelFor(template, name),
                                value = displayValueFor(template, name, value),
                                labelColor = labelColor,
                                valueColor = contentColor,
                                mono = shouldUseMono(name),
                                onCopy = { onCopy(name, value) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowFields.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Subtle ambient radial highlight + diagonal metallic sheen for physical card depth. */
@Composable
private fun BoxScope.CardMetallicSheen(
    accentColor: Color,
    isLightCard: Boolean,
) {
    Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isLightCard) 0.14f else 0.16f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                radius = size.maxDimension * 0.62f,
            ),
            radius = size.maxDimension * 0.62f,
            center = Offset(size.width * 0.92f, size.height * 0.08f),
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLightCard) 0.22f else 0.09f),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (isLightCard) 0.04f else 0.14f),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
        )
    }
}

// --- Helpers ---------------------------------------------------------------

internal fun List<Pair<String, String>>.value(name: String): String =
    firstOrNull { it.first.equals(name, ignoreCase = true) }?.second.orEmpty()

internal fun List<Pair<String, String>>.firstNonBlank(vararg names: String): String {
    for (n in names) {
        val v = value(n)
        if (v.isNotBlank()) return v
    }
    return ""
}

internal val Mono = FontFamily.Monospace

private fun heroShape(template: Template) =
    if (template == Template.PAYMENT_CARD) RoundedCornerShape(24.dp) else AppShapeCard

@Composable
private fun FullHeroSlot(
    template: Template,
    attachment: ByteArray?,
    fields: List<Pair<String, String>>,
) {
    val visuals = template.visuals()
    if (template == Template.QR_CODE) {
        val data = fields.value("Data").ifBlank { fields.value("Content") }
        var bmp by remember(data) { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(data) {
            if (data.isNotBlank()) {
                val generated = withContext(Dispatchers.Default) {
                    QrGenerator.generate(data)
                }
                bmp = generated
            } else {
                bmp = null
            }
        }
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val currentBmp = bmp
            if (currentBmp != null) {
                Image(
                    bitmap = currentBmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = Color(0xFF102A3E),
                    modifier = Modifier.size(52.dp),
                )
            }
        }
    } else {
        var bmp by remember(attachment) { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(attachment) {
            if (attachment != null) {
                val decoded = withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(attachment, 0, attachment.size)
                }
                bmp = decoded
            } else {
                bmp = null
            }
        }
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(106.dp)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.14f))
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
                    imageVector = visuals.icon,
                    contentDescription = null,
                    tint = visuals.contentColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

@Composable
private fun FullLabelValue(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    mono: Boolean = false,
    onCopy: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onCopy != null) Modifier.clickable(onClick = onCopy) else Modifier),
    ) {
        Text(
            text = label.uppercase(),
            color = labelColor,
            fontSize = 10.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value.ifBlank { "\u2014" },
            color = valueColor,
            style = TextStyle(
                fontSize = 15.sp,
                fontFamily = if (mono) Mono else FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = if (mono) "tnum" else null,
                lineHeight = 20.sp,
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun displayLabelFor(template: Template, name: String): String {
    if (template == Template.PASSPORT && name.equals("Passport number", ignoreCase = true)) return "Passport No."
    if ((template == Template.ID_CARD || template == Template.DRIVERS_LICENSE) &&
        (name.equals("ID number", ignoreCase = true) || name.equals("License number", ignoreCase = true))
    ) return "Number"
    return name
}

internal fun displayValueFor(template: Template, name: String, value: String): String {
    val lower = name.lowercase()
    return when {
        template == Template.PAYMENT_CARD && (lower == "number" || lower.contains("card number")) -> maskCardNumber(value)
        lower == "cvv" || lower == "cvc" || lower.contains("secret") || lower == "key" ||
            lower.contains("password") || lower.contains("pin") ||
            lower.contains("account number") || lower == "account no" || lower == "iban" ||
            lower.contains("tax number") || lower == "tax id" -> maskSecret(value)
        template == Template.PAYMENT_CARD && lower.contains("expiry") -> formattedExpiry(value)
        else -> value
    }
}

internal fun shouldUseMono(name: String): Boolean {
    val lower = name.lowercase()
    return lower.contains("number") ||
        lower.contains("expiry") ||
        lower.contains("cvv") ||
        lower.contains("cvc") ||
        lower == "key" ||
        lower.contains("secret") ||
        lower.contains("pin") ||
        lower.contains("token") ||
        lower.contains("iban")
}

private fun maskSecret(value: String): String =
    if (value.isBlank()) "\u2022\u2022\u2022\u2022 \u2022\u2022\u2022\u2022 \u2022\u2022\u2022\u2022"
    else "\u2022".repeat(value.length.coerceAtMost(16))

internal fun formattedExpiry(value: String): String {
    val digits = value.filter { it.isDigit() }
    return if (digits.length == 4) digits.take(2) + "/" + digits.takeLast(2) else value
}
