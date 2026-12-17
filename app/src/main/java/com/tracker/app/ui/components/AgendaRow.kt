package com.tracker.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.timeText
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.Repeat

/** One reminder, event or milk day. Tap to edit; the box marks it as done. */
@Composable
fun AgendaRow(item: AgendaItem, detail: String = timeText(item), late: Boolean = false, onDone: (Boolean) -> Unit, onOpen: () -> Unit) {
    val reminder = item.reminder
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (reminder != null) Modifier.clickable(onClick = onOpen) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (reminder == null) {
                Icon(Icons.Filled.LocalDrink, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp))
            } else {
                Checkbox(
                    checked = item.done,
                    onCheckedChange = onDone,
                    modifier = Modifier.semantics { contentDescription = "Done: ${item.title}" }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
                )
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (late) readable(UnpaidRed) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (reminder != null && reminder.repeat != Repeat.NONE) {
                Icon(Icons.Filled.Repeat, contentDescription = reminder.repeat.label, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
