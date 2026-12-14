package com.kryptos.vault.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.fmz.kryptos.R
import com.kryptos.vault.data.Template
import com.kryptos.vault.security.PasswordGenerator
import com.kryptos.vault.ui.theme.AppShapeInput
import com.kryptos.vault.ui.theme.KryptosThemeTokens

/**
 * Single editable field row inside the grouped form card:
 * supports default & custom fields, multi-line notes, expiry formatting,
 * date picker affordance, and one-tap secure value generation.
 */
@Composable
internal fun EditableFieldRow(
    name: String,
    value: String,
    template: Template,
    isDefault: Boolean,
    isLast: Boolean,
    onNameChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit,
    onPickDate: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val tokens = KryptosThemeTokens.colors
    val isNoteBody = template == Template.NOTE && name.equals("Content", ignoreCase = true)
    val isPaymentExpiry = template == Template.PAYMENT_CARD && isExpiryField(name)
    val isDate = isDateField(name, template)
    val showExpiryReminderHint = isExpiryField(name) && value.isNotBlank()
    val generate: String? = generateFor(name, template)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = tokens.cardBorder,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isDefault) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Custom Field",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove field",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.field_name)) },
                shape = AppShapeInput,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
            )
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    if (isDefault) name else stringResource(R.string.value),
                )
            },
            placeholder = if (isPaymentExpiry) {
                { Text("MM/YY") }
            } else if (isNoteBody) {
                { Text("Write your encrypted note here…") }
            } else null,
            shape = AppShapeInput,
            colors = fieldColors,
            singleLine = !isNoteBody,
            minLines = if (isNoteBody) 4 else 1,
            maxLines = if (isNoteBody) 8 else 1,
            trailingIcon = when {
                isDate -> {
                    {
                        IconButton(onClick = onPickDate) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Pick date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                generate != null -> {
                    {
                        Surface(
                            onClick = { onValueChange(generate) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Casino,
                                    contentDescription = "Generate secure value",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Gen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
                else -> null
            },
            visualTransformation = if (isPaymentExpiry) {
                ExpiryVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isNumericField(name, template) || isPaymentExpiry) {
                    KeyboardType.Number
                } else {
                    KeyboardType.Text
                },
                imeAction = when {
                    isNoteBody -> ImeAction.Default
                    isLast -> ImeAction.Done
                    else -> ImeAction.Next
                },
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = { focusManager.clearFocus() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (it.isFocused && isDate) {
                        onPickDate()
                        focusManager.clearFocus()
                    }
                },
            readOnly = isDate,
        )

        if (showExpiryReminderHint) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Kryptos will remind you before this expires.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun generateFor(name: String, template: Template): String? {
    val n = name.lowercase()
    return when {
        n.contains("pin") -> PasswordGenerator.pin()
        template == Template.API_KEY && (n == "key" || n.contains("secret")) -> PasswordGenerator.apiKey()
        listOf("password", "secret", "token", "passphrase", "passcode", "key", "code").any { n.contains(it) } ->
            PasswordGenerator.password()
        else -> null
    }
}
