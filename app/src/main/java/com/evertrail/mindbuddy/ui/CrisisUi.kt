package com.evertrail.mindbuddy.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.CrisisContact
import com.evertrail.mindbuddy.data.CrisisContactKind
import com.evertrail.mindbuddy.data.CrisisCountry
import com.evertrail.mindbuddy.data.CrisisData
import com.evertrail.mindbuddy.ui.theme.MindElevation
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme

/**
 * Crisis help card (UI3 Lane D): locale-picked emergency/helpline numbers
 * as large tap-to-call / tap-to-text rows, with a country picker for
 * travellers and wrong-region devices. Used in the Mindy crisis flow and
 * Profile → Support and safety, so both surfaces show identical numbers.
 *
 * Country resolution: saved override (SharedPreferences, this device
 * only) → device locale country → language hint → International.
 * Dialling uses ACTION_DIAL (never ACTION_CALL): the user always sees
 * the number in their dialler and confirms — no CALL_PHONE permission,
 * no surprise calls from a distressed tap.
 */

private const val PREFS = "crisis_help"
private const val KEY_COUNTRY = "country_override"

fun crisisCountryFor(context: Context): CrisisCountry {
    val override = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_COUNTRY, null)
    return if (override.isNullOrBlank()) CrisisData.forLocale()
    else CrisisData.forCountry(override)
}

private fun saveCrisisCountry(context: Context, code: String?) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
        if (code == null) remove(KEY_COUNTRY) else putString(KEY_COUNTRY, code)
        apply()
    }
}

/** Open the dialler / SMS composer / browser for one contact. */
fun openCrisisContact(context: Context, contact: CrisisContact) {
    val intent = when (contact.kind) {
        CrisisContactKind.CALL ->
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.dial}"))
        CrisisContactKind.SMS ->
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.dial}")).apply {
                if (!contact.smsBody.isNullOrBlank()) {
                    putExtra("sms_body", contact.smsBody)
                }
            }
        CrisisContactKind.WEB ->
            Intent(Intent.ACTION_VIEW, Uri.parse(contact.url ?: "https://findahelpline.org"))
    }
    runCatching { context.startActivity(intent) }
}

@Composable
fun CrisisHelpCard(
    modifier: Modifier = Modifier,
    /** Compact = inside a Mindy crisis bubble; full = Profile help card. */
    compact: Boolean = false,
) {
    val context = LocalContext.current
    var country by remember { mutableStateOf(crisisCountryFor(context)) }
    var pickerOpen by remember { mutableStateOf(false) }
    val localeCountry = remember { CrisisData.forLocale() }

    Surface(
        shape = RoundedCornerShape(MindRadius.card),
        color = MindTheme.colors.sageTint,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shadowElevation = MindElevation.flat,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(MindSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconChip(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(MindSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (compact) "Tap a number to call" else "Help and crisis support",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "Numbers for ${country.name}" +
                            if (country.code == localeCountry.code) " (from your device region)"
                            else " (chosen by you)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.sm))
            country.contacts.forEach { contact ->
                CrisisContactRow(contact) { openCrisisContact(context, contact) }
                Spacer(Modifier.height(MindSpacing.xs))
            }
            if (!compact) {
                Text(
                    "If you might act on thoughts of harming yourself, call your " +
                        "local emergency number first. MindBuddy is not a therapist " +
                        "and cannot keep you safe — a person on one of these lines can.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(MindSpacing.xs))
            }
            // Country picker: one quiet row that expands to the full table.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MindSpacing.touchTarget)
                    .clip(RoundedCornerShape(MindRadius.inner))
                    .clickable(role = Role.Button) { pickerOpen = !pickerOpen }
                    .semantics {
                        contentDescription =
                            if (pickerOpen) "Hide country list"
                            else "Wrong country? Choose another country"
                    }
                    .padding(horizontal = MindSpacing.xs),
            ) {
                Text(
                    if (pickerOpen) "Hide countries" else "Wrong country? Choose another",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(MindIconSize.standard),
                )
            }
            if (pickerOpen) {
                CrisisData.ALL.forEach { option ->
                    val selected = option.code == country.code
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MindSpacing.touchTarget)
                            .clip(RoundedCornerShape(MindRadius.inner))
                            .then(
                                if (selected) Modifier.background(
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                ) else Modifier,
                            )
                            .clickable(role = Role.Button) {
                                country = option
                                pickerOpen = false
                                // Picking the device-region country clears
                                // the override so travel keeps working.
                                saveCrisisCountry(
                                    context,
                                    if (option.code == localeCountry.code) null
                                    else option.code,
                                )
                            }
                            .padding(horizontal = MindSpacing.sm),
                    ) {
                        Text(
                            option.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(
                                "Shown",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    "Numbers are stored in the app and work offline. " +
                        "If a number does not connect, call your local emergency number.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CrisisContactRow(contact: CrisisContact, onClick: () -> Unit) {
    val actionWord = when (contact.kind) {
        CrisisContactKind.CALL -> "Call"
        CrisisContactKind.SMS -> "Text"
        CrisisContactKind.WEB -> "Open"
    }
    Surface(
        shape = RoundedCornerShape(MindRadius.inner),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = MindElevation.flat,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.inner))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription =
                    "$actionWord ${contact.name}, ${contact.display}, ${contact.available}"
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = MindSpacing.md, vertical = MindSpacing.sm),
        ) {
            Icon(
                when (contact.kind) {
                    CrisisContactKind.CALL -> Icons.Filled.Call
                    CrisisContactKind.SMS -> Icons.Filled.Email
                    CrisisContactKind.WEB -> Icons.Filled.Info
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(MindIconSize.standard),
            )
            Column(Modifier.weight(1f)) {
                Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    contact.available,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textSecondary,
                )
            }
            Text(
                contact.display,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
