package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone

/*
 * Record cards: one card per vehicle, customer or service job, for lists and the top of a detail screen.
 * They take plain values; the screen passes its status badge (from Status.kt) through `status`.
 */

/** Width to height of the vehicle picture area. */
private const val VEHICLE_IMAGE_RATIO = 2.4f

/**
 * A vehicle: picture, model, registration, make year and up to three facts in a row
 * (Last Service, Fuel Type, Mileage). [image] draws the photo; without one the card shows the car glyph.
 */
@Composable
fun GmVehicleCard(
    model: String,
    registration: String,
    modifier: Modifier = Modifier,
    makeYear: String? = null,
    facts: List<Pair<String, String>> = emptyList(),
    status: (@Composable () -> Unit)? = null,
    showImage: Boolean = true,
    image: (@Composable BoxScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    GmCard(modifier, onClick = onClick) {
        if (showImage) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(VEHICLE_IMAGE_RATIO).background(colors.muted, GmRadius.controlShape),
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) image() else Icon(GmIcons.Car, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.xl))
            }
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                CardTitle(model)
                Text(registration, style = GmType.code, color = colors.textLink, maxLines = 1)
                if (makeYear != null) Fact("Make Year", makeYear)
            }
            status?.invoke()
        }
        if (facts.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                facts.forEach { (label, value) ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
                        Text(label, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1)
                        Text(value, style = GmType.body, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * A customer: avatar, name, [tier] badge, vehicle count, last visit, then phone, email and address.
 * Lines whose value is null are left out.
 */
@Composable
fun GmCustomerCard(
    name: String,
    modifier: Modifier = Modifier,
    tier: (@Composable () -> Unit)? = null,
    vehicles: Int? = null,
    lastVisit: String? = null,
    phone: String? = null,
    email: String? = null,
    address: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    GmCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
            GmAvatar(name, size = AvatarSize.Large)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                    CardTitle(name, Modifier.weight(1f, fill = false))
                    tier?.invoke()
                }
                if (vehicles != null || lastVisit != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                        if (vehicles != null) Tag(if (vehicles == 1) "1 Vehicle" else "$vehicles Vehicles")
                        if (lastVisit != null) Fact("Last Visit", lastVisit, small = true)
                    }
                }
            }
        }
        if (phone != null || email != null || address != null) {
            GmDivider()
            phone?.let { ContactLine(GmIcons.Phone, it) }
            email?.let { ContactLine(GmIcons.Mail, it) }
            address?.let { ContactLine(GmIcons.Map, it) }
        }
    }
}

/**
 * A service job: job number, registration, [status], the service, label–value facts two to a row
 * (Owner, Vehicle, Advisor, Technician; null values are left out) and, with [timeValue], the time to completion
 * over a bar at [progress]. [overdue] turns the time and the bar red.
 */
@Composable
fun GmServiceCard(
    jobNumber: String,
    title: String,
    modifier: Modifier = Modifier,
    registration: String? = null,
    status: (@Composable () -> Unit)? = null,
    facts: List<Pair<String, String?>> = emptyList(),
    timeLabel: String = "Approx Completion Time",
    timeValue: String? = null,
    progress: Float? = null,
    overdue: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    GmCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            Text(jobNumber, style = GmType.code, color = colors.textLink, maxLines = 1)
            if (registration != null) Tag(registration, mono = true)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { status?.invoke() }
        }
        CardTitle(title)
        val shown = facts.mapNotNull { (label, value) -> value?.let { label to it } }
        if (shown.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                shown.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                        pair.forEach { (label, value) -> Fact(label, value, Modifier.weight(1f)) }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
        if (timeValue != null) {
            GmDivider()
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(timeLabel, style = GmType.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    Text(timeValue, style = GmType.label, color = if (overdue) colors.errorText else colors.textLink, maxLines = 1)
                }
                if (progress != null) GmProgressBar(progress, "$timeLabel: $timeValue", tone = if (overdue) Tone.Error else null)
            }
        }
    }
}

/**
 * Any console record as a card (a garage, a plan, a subscription, a console user, a master row): the record's [code]
 * in blue mono with its [badges] and [menu] at the end, the [title], an optional [subtitle] line, label–value [facts]
 * two to a row (null values are left out), an optional [footer] line under a hairline, and [content] for anything
 * else (a comparison, buttons). Without a [code] the title takes the top line. Compact padding, so a list of them
 * stays scannable; space cards [GmSpacing.md] apart instead of dividers.
 */
/** One label–value fact on a [GmRecordCard]; a null [value] is left out. [icon] (Lucide, muted) goes before it. [spoken]
 * is what a screen reader says for a [value] that is a symbol. */
data class GmFact(val label: String, val value: String?, val icon: ImageVector? = null, val spoken: String? = null)

@Composable
fun GmRecordCard(
    title: String,
    modifier: Modifier = Modifier,
    code: String? = null,
    badges: (@Composable RowScope.() -> Unit)? = null,
    menu: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    facts: List<GmFact> = emptyList(),
    footer: String? = null,
    onClick: (() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    GmCard(modifier, compact = true, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            if (code != null) {
                Text(code, style = GmType.code, color = colors.textLink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            } else {
                RecordTitle(title, Modifier.weight(1f))
            }
            if (badges != null) Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs), verticalAlignment = Alignment.CenterVertically, content = badges)
            menu?.invoke()
        }
        if (code != null) RecordTitle(title)
        if (subtitle != null) Text(subtitle, style = GmType.body, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val shown = facts.filter { it.value != null }
        if (shown.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                shown.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                        pair.forEach { f ->
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                                if (f.icon != null) Icon(f.icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.sm))
                                Fact(f.label, f.value!!, Modifier.weight(1f).spokenAs(f.spoken?.let { "${f.label}: $it" }), small = true)
                            }
                        }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
        content?.invoke(this)
        if (footer != null) {
            GmDivider()
            Text(footer, style = GmType.bodySmall, color = colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RecordTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = GmType.h4, color = GmTheme.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = GmType.h3, color = GmTheme.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

/** "Owner: Sufiyan Jin", the label muted. */
@Composable
private fun Fact(label: String, value: String, modifier: Modifier = Modifier, small: Boolean = false) {
    val colors = GmTheme.colors
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = colors.textMuted)) { append("$label: ") }
            withStyle(SpanStyle(color = colors.textPrimary)) { append(value) }
        },
        style = if (small) GmType.bodySmall else GmType.body,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** A small blue label: a vehicle count, a registration. */
@Composable
private fun Tag(text: String, mono: Boolean = false) {
    val colors = GmTheme.colors
    Box(Modifier.background(colors.primarySubtle, GmRadius.xsShape).padding(horizontal = GmSpacing.sm, vertical = GmSpacing.xxs)) {
        Text(text, style = if (mono) GmType.code else GmType.labelSmall, color = colors.textLink, maxLines = 1)
    }
}

@Composable
private fun ContactLine(icon: ImageVector, text: String) {
    val colors = GmTheme.colors
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
        Icon(icon, contentDescription = null, tint = colors.textLink, modifier = Modifier.size(GmIconSize.md))
        Text(text, style = GmType.body, color = colors.textPrimary)
    }
}
