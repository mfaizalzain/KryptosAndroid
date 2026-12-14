package com.kryptos.vault.ui.nfc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kryptos.vault.data.FieldsCodec
import com.kryptos.vault.nfc.PassportScan
import com.kryptos.vault.ui.theme.ErrorDark

@Composable
fun NoticeChip(text: String, onClick: (() -> Unit)? = null) {
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = CircleShape,
        color = ErrorDark.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ErrorDark.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = ErrorDark,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ErrorDark,
            )
        }
    }
}

/** Best-effort conversion of common date formats to MRZ YYMMDD. */
fun mrzDate(input: String): String {
    val digits = input.filter(Char::isDigit)
    return when (digits.length) {
        6 -> digits                                       // already YYMMDD
        8 -> digits.substring(2, 8)                       // YYYYMMDD → YYMMDD
        else -> ""
    }
}

fun encodeScanResult(scan: PassportScan): Pair<String, ByteArray?> {
    val fields = mutableListOf<Pair<String, String>>()
    fun add(name: String, value: String) {
        if (value.isNotBlank()) fields += name to value
    }
    add("Surname", scan.surname)
    add("Given names", scan.givenNames)
    add("Passport number", scan.documentNumber)
    add("Nationality", scan.nationality)
    add("Date of birth", formatMrzDate(scan.dateOfBirth))
    add("Sex", scan.sex)
    add("Expiry", formatMrzDate(scan.expiry))
    val photo = scan.photoBytes?.takeIf { it.isNotEmpty() && scan.photoMimeType?.contains("jpeg") == true }
    return FieldsCodec.encode(fields) to photo
}

fun formatMrzDate(yymmdd: String): String {
    if (yymmdd.length != 6 || !yymmdd.all(Char::isDigit)) return yymmdd
    val yy = yymmdd.substring(0, 2).toInt()
    // ICAO 9303 has no century — treat <=70 as 20yy, else 19yy. Good enough for DOB/expiry.
    val century = if (yy <= 70) 2000 else 1900
    val year = century + yy
    val month = yymmdd.substring(2, 4)
    val day = yymmdd.substring(4, 6)
    return "$year-$month-$day"
}
