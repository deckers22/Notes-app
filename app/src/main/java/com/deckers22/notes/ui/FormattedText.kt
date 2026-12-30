package com.deckers22.notes.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.deckers22.notes.data.Formatting
import com.deckers22.notes.data.TextStyleFlag

/** [text] with [formatting] applied for display. */
fun styledText(text: String, formatting: Formatting): AnnotatedString {
    val spans = formatting.runs.mapNotNull { run ->
        val end = minOf(run.end, text.length)
        if (run.start >= end) null else AnnotatedString.Range(spanStyle(run.flags), run.start, end)
    }
    return AnnotatedString(text, spans)
}

private fun spanStyle(flags: Int) = SpanStyle(
    fontWeight = if (flags and TextStyleFlag.BOLD.bit != 0) FontWeight.Bold else null,
    fontStyle = if (flags and TextStyleFlag.ITALIC.bit != 0) FontStyle.Italic else null,
    textDecoration = if (flags and TextStyleFlag.UNDERLINE.bit != 0) TextDecoration.Underline else null,
)

/**
 * Shows the formatting in a text field. The keyboard only ever sees plain text (and would drop
 * styles that are part of the field's value), so they are laid over it here.
 */
data class FormattingTransformation(private val formatting: Formatting) : VisualTransformation {
    override fun filter(text: AnnotatedString) =
        TransformedText(styledText(text.text, formatting), OffsetMapping.Identity)
}

/** Bold / italic / underline buttons; [active] holds the styles at the cursor or selection. */
@Composable
fun FormattingToolbar(active: Int, onToggle: (TextStyleFlag) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier) {
        for (style in TextStyleFlag.entries) {
            val (icon, label) = when (style) {
                TextStyleFlag.BOLD -> Icons.Filled.FormatBold to "Bold"
                TextStyleFlag.ITALIC -> Icons.Filled.FormatItalic to "Italic"
                TextStyleFlag.UNDERLINE -> Icons.Filled.FormatUnderlined to "Underline"
            }
            IconToggleButton(
                checked = active and style.bit != 0,
                onCheckedChange = { onToggle(style) },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(icon, contentDescription = label)
            }
        }
    }
}
