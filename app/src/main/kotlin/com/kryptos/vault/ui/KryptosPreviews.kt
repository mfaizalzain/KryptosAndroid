package com.kryptos.vault.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.data.Template
import com.kryptos.vault.data.VaultEntry
import com.kryptos.vault.security.AuthManager
import com.kryptos.vault.ui.detail.EntryDetailContent
import com.kryptos.vault.ui.list.VaultListContent
import com.kryptos.vault.ui.lock.LockScreenContent
import com.kryptos.vault.ui.theme.KryptosTheme
import java.time.LocalDate

private fun sampleEntries(): List<VaultEntry> {
    val soonDate = LocalDate.now().plusDays(45).toString()
    val futureDate = LocalDate.now().plusYears(4).toString()
    return listOf(
        VaultEntry(
            id = 1,
            template = Template.PASSPORT,
            title = "Malaysian Passport",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Surname" to "ZAIN",
                    "Given names" to "FAIZAL",
                    "Passport number" to "A54829103",
                    "Nationality" to "MYS",
                    "Date of birth" to "1992-04-18",
                    "Sex" to "M",
                    "Expiry" to soonDate,
                ),
            ),
        ),
        VaultEntry(
            id = 2,
            template = Template.PAYMENT_CARD,
            title = "Platinum Metal",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Issuer" to "Visa Infinite",
                    "Cardholder" to "FAIZAL ZAIN",
                    "Number" to "4532891044214827",
                    "Expiry" to "0929",
                    "CVV" to "842",
                ),
            ),
        ),
        VaultEntry(
            id = 3,
            template = Template.PAYMENT_CARD,
            title = "Travel Debit",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Issuer" to "Mastercard",
                    "Cardholder" to "FAIZAL ZAIN",
                    "Number" to "5241772091823104",
                    "Expiry" to "1128",
                    "CVV" to "119",
                ),
            ),
        ),
        VaultEntry(
            id = 4,
            template = Template.API_KEY,
            title = "Production OpenAI",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Service" to "Cloudflare Workers",
                    "Environment" to "Production",
                    "Key" to "cf_live_98a7sd98f7asd9f87asd",
                    "Secret" to "sk_live_supersecretvalue123",
                ),
            ),
        ),
        VaultEntry(
            id = 5,
            template = Template.NOTE,
            title = "Recovery Codes",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Content" to "Backup seed phrase and safe combination stored offline in home vault.",
                ),
            ),
        ),
        VaultEntry(
            id = 6,
            template = Template.DRIVERS_LICENSE,
            title = "Driver's License",
            fieldsJson = FieldsCodec.encode(
                listOf(
                    "Full name" to "FAIZAL ZAIN",
                    "License number" to "DL-920418-10",
                    "Class" to "D / B2",
                    "Expiry" to futureDate,
                ),
            ),
        ),
    )
}

@Preview(name = "Lock Screen (Signed In)", showSystemUi = true)
@Composable
fun LockScreenSignedInPreview() {
    KryptosTheme(dark = true) {
        LockScreenContent(
            account = AuthManager.Account(
                id = "1",
                email = "faizal@kryptos.app",
                displayName = "Faizal Zain",
                photoUrl = null,
            ),
            attempts = 0,
            signingIn = false,
            signInError = null,
            shakeOffset = 0f,
            onAuthenticate = {},
            onSignIn = {},
        )
    }
}

@Preview(name = "Vault Home - Light", showSystemUi = true)
@Preview(name = "Vault Home - Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun VaultListPreview() {
    KryptosTheme {
        VaultListContent(
            entries = sampleEntries(),
            adsRemoved = true,
            photoUrl = null,
            onOpen = {},
            onAdd = {},
            onQrScan = {},
            onOpenAccount = {},
        )
    }
}

@Preview(name = "Entry Detail - Light", showSystemUi = true)
@Preview(name = "Entry Detail - Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntryDetailPreview() {
    KryptosTheme {
        EntryDetailContent(
            entry = sampleEntries()[1],
            adsRemoved = true,
            onBack = {},
            onEdit = {},
            onDelete = {},
            onCopyValue = { _, _ -> },
        )
    }
}
