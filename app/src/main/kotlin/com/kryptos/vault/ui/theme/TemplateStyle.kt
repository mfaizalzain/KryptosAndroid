package com.kryptos.vault.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kryptos.vault.data.Template
import com.kryptos.vault.data.VaultEntry
import com.kryptos.vault.notif.ExpiryScheduler
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Unified presentation metadata for each [Template].
 *
 * Single source of truth for names, icons, luxury card finishes, and expiry
 * classification across VaultListScreen, EntryDetailScreen, EntryEditScreen,
 * and Hero/Compact cards.
 */
data class TemplateVisuals(
    val singularLabel: String,
    val pluralLabel: String,
    val badgeLabel: String,
    val icon: ImageVector,
    val cardGradientStart: Color,
    val cardGradientMid: Color,
    val cardGradientEnd: Color,
    val accentColor: Color,
    val contentColor: Color = Color.White,
) {
    fun cardBrush(): Brush = Brush.linearGradient(
        0.0f to cardGradientStart,
        0.52f to cardGradientMid,
        1.0f to cardGradientEnd,
    )
}

fun Template.visuals(): TemplateVisuals = when (this) {
    Template.ID_CARD -> TemplateVisuals(
        singularLabel = "ID Card",
        pluralLabel = "ID Cards",
        badgeLabel = "IDENTITY",
        icon = Icons.Filled.Badge,
        cardGradientStart = Color(0xFF132447),
        cardGradientMid = Color(0xFF1C3566),
        cardGradientEnd = Color(0xFF0E1B36),
        accentColor = Color(0xFF7CA7FF),
    )
    Template.PASSPORT -> TemplateVisuals(
        singularLabel = "Passport",
        pluralLabel = "Passports",
        badgeLabel = "PASSPORT",
        icon = Icons.Filled.Public,
        cardGradientStart = Color(0xFF1A162B),
        cardGradientMid = Color(0xFF282040),
        cardGradientEnd = Color(0xFF120F1F),
        accentColor = Color(0xFFE5C469),
    )
    Template.DRIVERS_LICENSE -> TemplateVisuals(
        singularLabel = "Driver's License",
        pluralLabel = "Licenses",
        badgeLabel = "LICENSE",
        icon = Icons.Filled.DirectionsCar,
        cardGradientStart = Color(0xFF0E323D),
        cardGradientMid = Color(0xFF154A59),
        cardGradientEnd = Color(0xFF09232B),
        accentColor = Color(0xFF6CD4E8),
    )
    Template.BIRTH_CERTIFICATE -> TemplateVisuals(
        singularLabel = "Birth Certificate",
        pluralLabel = "Certificates",
        badgeLabel = "CERTIFICATE",
        icon = Icons.Filled.VerifiedUser,
        cardGradientStart = Color(0xFF12362B),
        cardGradientMid = Color(0xFF1B4F40),
        cardGradientEnd = Color(0xFF0C251E),
        accentColor = Color(0xFF7ADBB8),
    )
    Template.PAYMENT_CARD -> TemplateVisuals(
        singularLabel = "Payment Card",
        pluralLabel = "Payment Cards",
        badgeLabel = "CARD",
        icon = Icons.Filled.CreditCard,
        cardGradientStart = Color(0xFF181A22),
        cardGradientMid = Color(0xFF252A38),
        cardGradientEnd = Color(0xFF111319),
        accentColor = Color(0xFFE5C469),
    )
    Template.BANK_ACCOUNT -> TemplateVisuals(
        singularLabel = "Bank Account",
        pluralLabel = "Bank Accounts",
        badgeLabel = "BANKING",
        icon = Icons.Filled.AccountBalance,
        cardGradientStart = Color(0xFF0F2D33),
        cardGradientMid = Color(0xFF19464E),
        cardGradientEnd = Color(0xFF0B2024),
        accentColor = Color(0xFF72D6C9),
    )
    Template.TAX_NUMBER -> TemplateVisuals(
        singularLabel = "Tax Number",
        pluralLabel = "Tax Numbers",
        badgeLabel = "TAX ID",
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        cardGradientStart = Color(0xFF3A2116),
        cardGradientMid = Color(0xFF543020),
        cardGradientEnd = Color(0xFF29160E),
        accentColor = Color(0xFFF3B486),
    )
    Template.API_KEY -> TemplateVisuals(
        singularLabel = "API Key",
        pluralLabel = "API Keys",
        badgeLabel = "SECRET KEY",
        icon = Icons.Filled.Key,
        cardGradientStart = Color(0xFF151921),
        cardGradientMid = Color(0xFF202735),
        cardGradientEnd = Color(0xFF0F1218),
        accentColor = Color(0xFFA7B7D6),
    )
    Template.NOTE -> TemplateVisuals(
        singularLabel = "Secure Note",
        pluralLabel = "Notes",
        badgeLabel = "SECURE NOTE",
        icon = Icons.AutoMirrored.Filled.StickyNote2,
        cardGradientStart = Color(0xFFF5E6BE),
        cardGradientMid = Color(0xFFEBDAAB),
        cardGradientEnd = Color(0xFFDFC78B),
        accentColor = Color(0xFF6B5013),
        contentColor = Color(0xFF231A07),
    )
    Template.QR_CODE -> TemplateVisuals(
        singularLabel = "QR Code",
        pluralLabel = "QR Codes",
        badgeLabel = "QR PASS",
        icon = Icons.Filled.QrCode2,
        cardGradientStart = Color(0xFF102A3E),
        cardGradientMid = Color(0xFF184261),
        cardGradientEnd = Color(0xFF0B1E2D),
        accentColor = Color(0xFF7BC8FF),
    )
}

enum class ExpiryState {
    NONE,
    EXPIRED,
    EXPIRING_SOON,
}

data class ExpiryInfo(
    val state: ExpiryState,
    val label: String?,
    val daysRemaining: Long?,
)

/**
 * Computes consistent expiry status for home badges, card pills, and filters,
 * sharing the exact date parser used by [ExpiryScheduler].
 */
fun VaultEntry.expiryInfo(today: LocalDate = LocalDate.now()): ExpiryInfo {
    val expiryDate = ExpiryScheduler.extractExpiry(this)
        ?: return ExpiryInfo(ExpiryState.NONE, null, null)
    val days = ChronoUnit.DAYS.between(today, expiryDate)
    return when {
        days < 0 -> ExpiryInfo(ExpiryState.EXPIRED, "Expired", days)
        days <= 30 -> ExpiryInfo(ExpiryState.EXPIRING_SOON, if (days == 0L) "Expires today" else "${days}d left", days)
        days <= 180 -> {
            val months = ((days + 15) / 30).coerceAtLeast(1)
            ExpiryInfo(ExpiryState.EXPIRING_SOON, "${months}mo left", days)
        }
        else -> ExpiryInfo(ExpiryState.NONE, null, days)
    }
}
