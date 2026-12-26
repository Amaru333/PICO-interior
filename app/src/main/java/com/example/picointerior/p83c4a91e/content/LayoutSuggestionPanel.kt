package com.example.picointerior.p83c4a91e.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.picointerior.p83c4a91e.R
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField

@Composable
internal fun LayoutSuggestionPanel(
    brief: String,
    area: FloorRect,
    hasDoorway: Boolean,
    generating: Boolean,
    message: Int?,
    suggestions: LayoutSuggestions?,
    previewIndex: Int,
    onBriefChanged: (String) -> Unit,
    onGenerate: () -> Unit,
    onPreview: (Int) -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(R.string.layout_suggestions), style = PicoTheme.typography.titleLarge)
        FurnitureButton(R.string.back_to_furniture, onBack)
    }
    val fieldLabel = stringResource(R.string.design_brief)
    TextField(
        value = brief,
        onValueChange = onBriefChanged,
        enabled = !generating,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldLabel },
        placeholder = { Text(stringResource(R.string.layout_brief_example)) },
        maxLines = 3,
    )
    Text(stringResource(R.string.layout_area_size, area.width, area.depth), style = PicoTheme.typography.bodyMedium)
    if (!hasDoorway) {
        Text(stringResource(R.string.layout_no_doorways), style = PicoTheme.typography.bodyMedium)
    }
    Button(enabled = !generating && brief.isNotBlank(), onClick = onGenerate) {
        Text(stringResource(if (generating) R.string.generating_layouts else R.string.generate_layouts))
    }
    if (message != null) Text(stringResource(message), style = PicoTheme.typography.bodyMedium)
    if (suggestions != null) {
        val source = if (suggestions.source == LayoutSource.LOCAL_AI) R.string.local_ai else R.string.offline_layout
        Text(stringResource(source), style = PicoTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = previewIndex != 0, onClick = { onPreview(0) }) {
                Text(stringResource(R.string.layout_a))
            }
            Button(enabled = previewIndex != 1, onClick = { onPreview(1) }) {
                Text(stringResource(R.string.layout_b))
            }
        }
        val items = suggestions.options[previewIndex].map { it.item }
        val list = items.groupingBy { it.label }.eachCount().entries.joinToString(" · ") { (label, count) ->
            if (count == 1) label else "$count × $label"
        }
        Text(list, style = PicoTheme.typography.bodyMedium)
        FurnitureButton(R.string.apply_layout, onApply)
    }
}
