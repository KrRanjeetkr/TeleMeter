package com.trident.telemetry.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trident.telemetry.domain.model.AppCategory
import com.trident.telemetry.ui.theme.AccentCyan
import com.trident.telemetry.ui.theme.CardElevated2
import com.trident.telemetry.ui.theme.DeepSlate
import com.trident.telemetry.ui.theme.ElevatedCard
import com.trident.telemetry.ui.theme.SubtleBorder
import com.trident.telemetry.ui.theme.TextMuted
import com.trident.telemetry.ui.theme.TextPrimary
import com.trident.telemetry.ui.theme.TextSecondary

/** Standard elevated card surface with subtle border. */
@Composable
fun TelemetryCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column { content() }
    }
}

/** Section header with optional trailing content (e.g. a count or action). */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(text = trailing, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Colored category badge pill. */
@Composable
fun CategoryPill(category: AppCategory, modifier: Modifier = Modifier) {
    val color = Color(category.accentHex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = category.displayName,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

/** Horizontal, single-select filter/sort chips. */
@Composable
fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) AccentCyan else CardElevated2)
                    .let {
                        if (isSelected) it else it.border(1.dp, SubtleBorder, RoundedCornerShape(50))
                    }
                    .clickable { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label(option),
                    color = if (isSelected) DeepSlate else TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Dual-color horizontal progress bar (e.g. Wi-Fi vs mobile). */
@Composable
fun DualProgressBar(
    leftFraction: Float,
    leftColor: Color,
    rightColor: Color,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 8.dp
) {
    val left = leftFraction.coerceIn(0f, 1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(CardElevated2)
    ) {
        if (left > 0f) {
            Box(
                modifier = Modifier
                    .weight(left)
                    .fillMaxWidthHeight(leftColor)
            )
        }
        if (left < 1f) {
            Box(
                modifier = Modifier
                    .weight(1f - left)
                    .fillMaxWidthHeight(rightColor)
            )
        }
    }
}

/** Single-value progress bar. */
@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = CardElevated2,
    height: androidx.compose.ui.unit.Dp = 6.dp
) {
    val f = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(f)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

private fun Modifier.fillMaxWidthHeight(color: Color): Modifier =
    this
        .fillMaxWidth()
        .height(8.dp)
        .background(color)

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(vertical = 20.dp)) {
        Text(
            text = text,
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(androidx.compose.ui.Alignment.Center)
        )
    }
}

/** Rounded search box styled to match the dashboard surfaces. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search apps"
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardElevated2)
            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            cursorBrush = SolidColor(AccentCyan),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                inner()
            }
        )
    }
}

@Composable
fun VSpace(height: Int) = Spacer(Modifier.height(height.dp))

@Composable
fun HSpace(width: Int) = Spacer(Modifier.width(width.dp))
