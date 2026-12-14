package com.kryptos.vault.ui.cards

import androidx.compose.ui.graphics.Color
import com.kryptos.vault.data.Template
import com.kryptos.vault.ui.theme.visuals

internal fun compactFallbackTitle(template: Template): String = template.visuals().singularLabel

internal fun heroContentColor(template: Template): Color = template.visuals().contentColor

internal fun primaryFieldsFor(template: Template): List<String> = when (template) {
    Template.ID_CARD -> listOf("ID number", "Full name", "Date of birth")
    Template.PASSPORT -> listOf("Passport number", "Surname", "Given names")
    Template.DRIVERS_LICENSE -> listOf("License number", "Full name", "Expiry")
    Template.BIRTH_CERTIFICATE -> listOf("Full name", "Date of birth", "Registration number")
    Template.PAYMENT_CARD -> listOf("Number", "Card number", "Cardholder", "Expiry")
    Template.BANK_ACCOUNT -> listOf("Bank", "Account holder", "Account number")
    Template.TAX_NUMBER -> listOf("Tax number", "Full name", "Country")
    Template.API_KEY -> listOf("Service", "Environment", "Key")
    Template.NOTE -> listOf("Content")
    Template.QR_CODE -> listOf("Data", "Content")
}
