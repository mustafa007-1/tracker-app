package com.tracker.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.tracker.app.assistant.timeText
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.Reminder
import com.tracker.app.data.Repeat
import com.tracker.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

/**
 * One reminder. Tap to edit, hold for more. The circle marks it as done; with [showDay] the row
 * starts with its day instead, and "done" moves into the menu. [onDone] = null leaves it out:
 * finishing a later day of a repeating reminder would also finish every day before it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlanRow(
    item: AgendaItem,
    reminder: Reminder,
    detail: String,
    position: RowPosition,
    onDone: ((Boolean) -> Unit)?,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    late: Boolean = false,
    showDay: Boolean = false
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val titleColor by animateColorAsState(if (item.done) colors.onSurfaceVariant else colors.onSurface, label = "title")
    val toggle = onDone?.let { change ->
        { done: Boolean ->
            view.tick(done)
            change(done)
        }
    }

    GroupSurface(modifier, position) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClickLabel = "Edit",
                        onLongClickLabel = "More",
                        onLongClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            menu = true
                        },
                        onClick = onOpen
                    )
                    .heightIn(min = 60.dp)
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.widthIn(min = TextStart), contentAlignment = Alignment.Center) {
                    when {
                        showDay -> DayBadge(item.day)
                        toggle != null -> DoneCircle(item.done, "Done: ${item.title}", toggle)
                        else -> Icon(Icons.Rounded.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = titleColor,
                        textDecoration = if (item.done) TextDecoration.LineThrough else null,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (late) readable(UnpaidRed) else colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            RowMenu(
                open = menu,
                done = item.done,
                repeats = reminder.repeat != Repeat.NONE,
                onClose = { menu = false },
                onDone = toggle,
                onEdit = onOpen,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun RowMenu(
    open: Boolean,
    done: Boolean,
    repeats: Boolean,
    onClose: () -> Unit,
    onDone: ((Boolean) -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    fun choose(action: () -> Unit) {
        onClose()
        action()
    }
    // The menu takes its colour and corners from the theme only.
    MaterialTheme(
        colorScheme = colors.copy(surface = colors.surfaceContainer),
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(14.dp))
    ) {
        DropdownMenu(expanded = open, onDismissRequest = onClose, offset = DpOffset(TextStart, 0.dp)) {
            if (onDone != null) {
                DropdownMenuItem(
                    text = { Text(if (done) "Mark as not done" else "Mark as done", style = MaterialTheme.typography.bodyLarge) },
                    onClick = { choose { onDone(!done) } }
                )
            }
            DropdownMenuItem(text = { Text("Edit", style = MaterialTheme.typography.bodyLarge) }, onClick = { choose(onEdit) })
            DropdownMenuItem(
                text = { Text(if (repeats) "Delete all repeats" else "Delete", style = MaterialTheme.typography.bodyLarge, color = colors.error) },
                onClick = { choose(onDelete) }
            )
        }
    }
}

@Composable
private fun DoneCircle(done: Boolean, description: String, onChange: (Boolean) -> Unit) {
    val fill by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "done"
    )
    val ring = MaterialTheme.colorScheme.outline
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = done, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            if (fill < 1f) drawCircle(ring, radius = 11.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            if (fill > 0f) drawCircle(accent, radius = 12.dp.toPx() * fill)
        }
        Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    scaleX = fill
                    scaleY = fill
                    alpha = fill.coerceIn(0f, 1f)
                }
        )
    }
}

@Composable
private fun DayBadge(day: LocalDate) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
        Text(day.format(weekday), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text("${day.dayOfMonth}", style = MaterialTheme.typography.titleMedium.tabular())
    }
}

/** What a row says below its title: the time, and how it repeats. */
fun planDetail(item: AgendaItem): String {
    val repeat = item.reminder?.repeat ?: Repeat.NONE
    return if (repeat == Repeat.NONE) timeText(item) else "${timeText(item)} · ${repeat.label}"
}

/** The last row of a day when two entries overlap. */
@Composable
fun ClashNote(first: AgendaItem, second: AgendaItem, modifier: Modifier = Modifier) {
    GroupSurface(modifier, RowPosition(1, 2)) {
        Text(
            "“${first.title}” and “${second.title}” are at the same time.",
            style = MaterialTheme.typography.bodySmall,
            color = readable(UnpaidRed),
            modifier = Modifier.padding(start = TextStart, top = 12.dp, end = 16.dp, bottom = 12.dp)
        )
    }
}
