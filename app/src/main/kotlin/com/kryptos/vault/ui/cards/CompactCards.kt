package com.kryptos.vault.ui.cards

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kryptos.vault.data.Template
import com.kryptos.vault.ui.scan.QrGenerator
import com.kryptos.vault.ui.theme.ExpiryInfo
import com.kryptos.vault.ui.theme.visuals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CompactIdentityCard(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    expiryInfo: ExpiryInfo? = null,
) {
    val visuals = template.visuals()
    val number = fields.firstNonBlank("Passport number", "ID number", "License number")
    val name = fields.firstNonBlank("Full name", "Name")
        .ifBlank {
            listOf(fields.value("Given names"), fields.value("Surname"))
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }
    val subMeta = when (template) {
        Template.PASSPORT -> fields.value("Nationality")
        Template.DRIVERS_LICENSE -> fields.value("Class").takeIf { it.isNotBlank() }?.let { "Class $it" }.orEmpty()
        else -> fields.value("Nationality")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CardCategoryBadge(
                label = visuals.badgeLabel,
                icon = visuals.icon,
                accentColor = visuals.accentColor,
                contentColor = visuals.contentColor,
            )
            CardExpiryPill(expiryInfo = expiryInfo)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PhotoSlot(
                bytes = attachment,
                modifier = Modifier.size(width = 56.dp, height = 70.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = name.ifBlank { title.ifBlank { visuals.singularLabel } },
                    color = visuals.contentColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (title.isNotBlank() && title != name) {
                    Text(
                        text = title,
                        color = visuals.contentColor.copy(alpha = 0.68f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    LabelValue(
                        label = if (template == Template.PASSPORT) "Passport No." else "Number",
                        value = number,
                        labelColor = visuals.contentColor.copy(alpha = 0.56f),
                        valueColor = visuals.contentColor,
                        valueSp = 14,
                        mono = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (subMeta.isNotBlank()) {
                        LabelValue(
                            label = if (template == Template.DRIVERS_LICENSE) "Class" else "Origin",
                            value = subMeta,
                            labelColor = visuals.contentColor.copy(alpha = 0.56f),
                            valueColor = visuals.contentColor,
                            valueSp = 13,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactPaymentCard(
    title: String,
    fields: List<Pair<String, String>>,
    expiryInfo: ExpiryInfo? = null,
) {
    val visuals = Template.PAYMENT_CARD.visuals()
    val issuer = fields.value("Issuer")
    val cardTitle = title.ifBlank { issuer.ifBlank { "Payment Card" } }
    val maskedPan = maskCardNumber(fields.firstNonBlank("Number", "Card number"))
    val holder = fields.value("Cardholder")
    val expiry = formattedExpiry(fields.value("Expiry"))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top row: Card name + contactless / expiry status
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = cardTitle,
                    color = visuals.contentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (issuer.isNotBlank() && !issuer.equals(cardTitle, ignoreCase = true)) {
                    Text(
                        text = issuer.uppercase(),
                        color = visuals.accentColor.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CardExpiryPill(expiryInfo = expiryInfo)
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Nfc,
                contentDescription = null,
                tint = visuals.contentColor.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp),
            )
        }

        // Middle row: EMV Gold Chip + Masked Card Number
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EmvChipGraphic()
            Text(
                text = maskedPan,
                color = visuals.contentColor,
                style = TextStyle(
                    fontSize = 16.sp,
                    fontFamily = Mono,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        // Bottom row: Cardholder + Valid Thru
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            LabelValue(
                label = "Cardholder",
                value = holder,
                labelColor = visuals.contentColor.copy(alpha = 0.54f),
                valueColor = visuals.contentColor,
                valueSp = 13,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            LabelValue(
                label = "Valid Thru",
                value = expiry,
                labelColor = visuals.contentColor.copy(alpha = 0.54f),
                valueColor = visuals.contentColor,
                valueSp = 13,
                mono = true,
            )
        }
    }
}

@Composable
internal fun CompactDocumentCard(
    template: Template,
    title: String,
    fields: List<Pair<String, String>>,
    attachment: ByteArray?,
    expiryInfo: ExpiryInfo? = null,
) {
    val visuals = template.visuals()
    val visibleFields = fields.filter { it.second.isNotBlank() }.take(2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CardCategoryBadge(
                label = visuals.badgeLabel,
                icon = visuals.icon,
                accentColor = visuals.accentColor,
                contentColor = visuals.contentColor,
            )
            CardExpiryPill(expiryInfo = expiryInfo)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (attachment != null) {
                CompactIconSlot(template, attachment)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title.ifBlank { visuals.singularLabel },
                    color = visuals.contentColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (visibleFields.isEmpty()) {
                    Text(
                        text = "No details added yet",
                        color = visuals.contentColor.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        visibleFields.forEach { (label, value) ->
                            val display = displayValueFor(template, label, value)
                            LabelValue(
                                label = label,
                                value = display,
                                labelColor = visuals.contentColor.copy(alpha = 0.56f),
                                valueColor = visuals.contentColor,
                                valueSp = 14,
                                mono = shouldUseMono(label),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactSecretCard(
    template: Template,
    title: String,
    primaryValue: String,
    secondaryValue: String,
) {
    val visuals = template.visuals()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CardCategoryBadge(
                label = visuals.badgeLabel,
                icon = visuals.icon,
                accentColor = visuals.accentColor,
                contentColor = visuals.contentColor,
            )
            if (secondaryValue.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(visuals.accentColor.copy(alpha = 0.16f))
                        .border(0.75.dp, visuals.accentColor.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = secondaryValue.uppercase(),
                        color = visuals.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                color = visuals.contentColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = primaryValue,
                    color = visuals.contentColor.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    fontFamily = Mono,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun CompactNoteCard(
    title: String,
    fields: List<Pair<String, String>>,
) {
    val visuals = Template.NOTE.visuals()
    val content = fields.value("Content")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CardCategoryBadge(
            label = visuals.badgeLabel,
            icon = visuals.icon,
            accentColor = visuals.accentColor,
            contentColor = visuals.contentColor,
        )
        Text(
            text = title.ifBlank { "Secure Note" },
            color = visuals.contentColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = content.ifBlank { "Tap to view or edit note" },
            color = visuals.contentColor.copy(alpha = 0.78f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CompactQrCard(
    title: String,
    fields: List<Pair<String, String>>,
) {
    val visuals = Template.QR_CODE.visuals()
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(6.dp),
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
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CardCategoryBadge(
                label = visuals.badgeLabel,
                icon = visuals.icon,
                accentColor = visuals.accentColor,
                contentColor = visuals.contentColor,
            )
            Text(
                text = title.ifBlank { "QR Code" },
                color = visuals.contentColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = data.ifBlank { "No QR content" },
                color = visuals.contentColor.copy(alpha = 0.72f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CompactIconSlot(template: Template, attachment: ByteArray?) {
    val visuals = template.visuals()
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
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 68.dp)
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
                tint = visuals.contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
