package com.moth.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moth.app.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal val LocalMothHaptics = compositionLocalOf { false }
internal val LocalMothReducedMotion = compositionLocalOf { false }

@Composable
internal fun mothTouchFeedback(): () -> Unit {
    val feedback = LocalHapticFeedback.current
    val enabled = LocalMothHaptics.current
    return { if (enabled) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
}

@Composable
internal fun MothPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            content = content,
        )
    }
}

@Composable
internal fun PageHeading(title: String, body: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        if (body != null) Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SectionHeading(title: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.semantics { heading() })
}

@Composable
internal fun MothPrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, glyph: Glyph? = null) {
    val touchFeedback = mothTouchFeedback()
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = { touchFeedback(); onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(18.dp), enabled = enabled,
        border = if (enabled) BorderStroke(1.dp, colors.outline) else null,
        colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        if (glyph != null) { MothGlyph(glyph, tint = LocalContentColor.current); Spacer(Modifier.width(8.dp)) }
        Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun MothSecondaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val touchFeedback = mothTouchFeedback()
    OutlinedButton(
        onClick = { touchFeedback(); onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        border = if (enabled) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else ButtonDefaults.outlinedButtonBorder(false),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun MothNotice(
    title: String,
    body: String,
    glyph: Glyph = Glyph.ABOUT,
    emphasized: Boolean = false,
    titleIsHeading: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(if (emphasized) 24.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (emphasized) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { MothGlyph(glyph) }
                }
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { if (titleIsHeading) heading() })
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MothGlyph(glyph)
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f).semantics { if (titleIsHeading) heading() },
                    )
                }
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MothRow(title: String, subtitle: String? = null, glyph: Glyph? = null, onClick: () -> Unit) {
    val touchFeedback = mothTouchFeedback()
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button) {
            touchFeedback()
            onClick()
        }.padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (glyph != null) MothGlyph(glyph)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        MothGlyph(Glyph.NEXT, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun MothSwitch(title: String, detail: String? = null, checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    val touchFeedback = mothTouchFeedback()
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { touchFeedback(); onCheckedChange(it) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun ChoiceRow(label: String, detail: String? = null, selected: Boolean, onClick: () -> Unit) {
    val touchFeedback = mothTouchFeedback()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .selectable(selected, role = Role.RadioButton) { touchFeedback(); onClick() }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected, onClick = null)
        }
    }
}

@Composable
internal fun <T> ChoiceDialog(title: String, choices: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, onDismiss: () -> Unit, description: String? = null) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium)
                choices.forEach { (value, label) -> ChoiceRow(label, selected = value == selected) { onSelect(value); onDismiss() } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close_label)) } },
    )
}

@Composable
internal fun ConfirmDeleteDialog(title: String, body: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) }, text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(body) } },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete_label)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_label)) } },
    )
}

@Composable
internal fun ageLabel(value: AgeBand): String = stringResource(when (value) {
    AgeBand.UNKNOWN -> R.string.age_unknown; AgeBand.UNDER_13 -> R.string.age_under13
    AgeBand.TEEN_13_15 -> R.string.age_13_15; AgeBand.TEEN_16_17 -> R.string.age_16_17
    AgeBand.ADULT_18_24 -> R.string.age_18_24; AgeBand.ADULT_25_PLUS -> R.string.age_25_plus
})

@Composable
internal fun regionLabel(value: ResidenceRegion): String = stringResource(when (value) {
    ResidenceRegion.UNKNOWN -> R.string.region_unknown; ResidenceRegion.INDIA -> R.string.region_india
    ResidenceRegion.EU_EEA -> R.string.region_eu; ResidenceRegion.UK -> R.string.region_uk
    ResidenceRegion.USA -> R.string.region_usa; ResidenceRegion.BRAZIL -> R.string.region_brazil
    ResidenceRegion.AUSTRALIA -> R.string.region_australia; ResidenceRegion.OTHER -> R.string.region_other
})

@Composable
internal fun voiceLabel(value: VoicePack): String = stringResource(when (value) {
    VoicePack.GLOBAL -> R.string.voice_global; VoicePack.HINGLISH -> R.string.voice_hinglish
    VoicePack.PORTUGUESE_BR -> R.string.voice_portuguese; VoicePack.TAGLISH -> R.string.voice_taglish
    VoicePack.ENGLISH_UK -> R.string.voice_uk; VoicePack.SPANISH_MX -> R.string.voice_spanish
})

@Composable
internal fun activityLabel(value: ActivityKind): String = stringResource(when (value) {
    ActivityKind.READ -> R.string.activity_read; ActivityKind.MUSIC -> R.string.activity_music
    ActivityKind.GAME -> R.string.activity_game; ActivityKind.CREATE -> R.string.activity_create
    ActivityKind.LEARN -> R.string.activity_learn; ActivityKind.WALK -> R.string.activity_walk
    ActivityKind.REST -> R.string.activity_rest; ActivityKind.FRIENDS -> R.string.activity_friends
})

@Composable
internal fun cityLabel(value: CityChoice): String = stringResource(when (value) {
    CityChoice.BHUBANESWAR -> R.string.city_bhubaneswar; CityChoice.LONDON -> R.string.city_london
    CityChoice.SAO_PAULO -> R.string.city_sao_paulo; CityChoice.MANILA -> R.string.city_manila
    CityChoice.MEXICO_CITY -> R.string.city_mexico; CityChoice.NEW_YORK -> R.string.city_new_york
})

@Composable
internal fun metricLabel(value: MetricKind): String = stringResource(when (value) {
    MetricKind.MANUAL_TIME -> R.string.metric_manual
    MetricKind.APP_TIME -> R.string.metric_app
    MetricKind.FEED_TIME -> R.string.metric_feed
})

@Composable
internal fun feedLabel(value: FeedKind): String = stringResource(if (value == FeedKind.INSTAGRAM_REELS) R.string.feed_instagram else R.string.feed_x)

@Composable
internal fun measurementLabel(metric: MetricKind, feed: FeedKind?): String {
    if (feed == null) return metricLabel(metric)
    val source = if (metric == MetricKind.APP_TIME && feed == FeedKind.INSTAGRAM_REELS) stringResource(R.string.source_instagram_app) else feedLabel(feed)
    return stringResource(R.string.daily_metric_scope, metricLabel(metric), source)
}

@Composable
internal fun capabilityLabel(value: CapabilityStatus): String = stringResource(when (value) {
    CapabilityStatus.UNVERIFIED -> R.string.feed_unverified; CapabilityStatus.AVAILABLE -> R.string.feed_available
    CapabilityStatus.DISABLED -> R.string.feed_disabled; CapabilityStatus.PERMISSION_REQUIRED -> R.string.feed_permission
    CapabilityStatus.UNSUPPORTED -> R.string.feed_unsupported
})

internal fun clockText(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return if (safe >= 3600) String.format(Locale.getDefault(), "%d:%02d:%02d", safe / 3600, safe / 60 % 60, safe % 60)
    else String.format(Locale.getDefault(), "%d:%02d", safe / 60, safe % 60)
}

@Composable
internal fun durationLabel(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return when {
        safe >= 3600 -> stringResource(R.string.duration_hours_minutes, safe / 3600, safe / 60 % 60)
        safe >= 60 -> pluralStringResource(R.plurals.duration_minutes_seconds, (safe % 60).toInt(), safe / 60, safe % 60)
        else -> pluralStringResource(R.plurals.duration_seconds, safe.toInt(), safe)
    }
}

internal fun dateLabel(epochMillis: Long): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()).format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
internal fun timeLabel(epochMillis: Long): String = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()).format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
