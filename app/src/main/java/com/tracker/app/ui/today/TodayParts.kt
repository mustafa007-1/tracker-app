package com.tracker.app.ui.today

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.tracker.app.data.AgendaItem
import com.tracker.app.data.Reminder
import com.tracker.app.data.Repeat
import com.tracker.app.ui.PlanState
import com.tracker.app.ui.components.UnpaidRed
import com.tracker.app.ui.components.money
import com.tracker.app.ui.components.readable
import com.tracker.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDay = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

/** Text in a row starts here, and so do the lines between rows. */
private val TextStart = 56.dp

// ---------- Titles ----------

@Composable
internal fun LargeTitle(today: LocalDate, progress: String?) {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text("Today", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text(
            listOfNotNull(today.format(longDay), progress?.replace(' ', '\u00A0')).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** Replaces the large title while scrolling. The large one is already read out, so this one is silent. */
@Composable
internal fun SmallTitle() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Today", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
        Hairline()
    }
}

@Composable
internal fun GroupTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

// ---------- Rows in a group ----------

internal data class RowPosition(val index: Int, val count: Int) {
    val isLast: Boolean
        get() = index == count - 1

    /** Rows of one group touch each other, so only the outer corners are round. */
    val shape: Shape
        get() {
            val top = if (index == 0) 16.dp else 0.dp
            val bottom = if (isLast) 16.dp else 0.dp
            return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
        }
}

@Composable
private fun Hairline(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier = modifier, thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun GroupSurface(modifier: Modifier = Modifier, position: RowPosition = RowPosition(0, 1), content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(position.shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        content()
        if (!position.isLast) Hairline(Modifier.padding(start = TextStart))
    }
}

/**
 * One reminder. Tap to edit, hold for more. The circle marks it as done; with [showDay] the row
 * starts with its day instead, and "done" moves into the menu. [onDone] = null leaves it out.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlanRow(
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
                    if (showDay) DayBadge(item.day) else DoneCircle(item.done, "Done: ${item.title}") { toggle?.invoke(it) }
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

/** A light tap you can feel, if the phone has it switched on. */
private fun View.tick(on: Boolean) {
    val kind = if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
    performHapticFeedback(kind)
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

@Composable
internal fun NothingPlanned(modifier: Modifier = Modifier) {
    GroupSurface(modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Nothing planned", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Tap + to add a reminder, or type it in your own words.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/** The last row of the plan when two entries overlap. */
@Composable
internal fun ClashNote(text: String, modifier: Modifier = Modifier) {
    GroupSurface(modifier, RowPosition(1, 2)) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = readable(UnpaidRed),
            modifier = Modifier.padding(start = TextStart, top = 12.dp, end = 16.dp, bottom = 12.dp)
        )
    }
}

// ---------- Milk ----------

@Composable
internal fun MilkQuestion(taken: Boolean, onAnswer: (taken: Boolean) -> Unit) {
    val largeText = LocalDensity.current.fontScale > 1.3f
    GroupSurface {
        if (largeText) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Aaj doodh laya?", style = MaterialTheme.typography.bodyLarge)
                MilkAnswer(taken, onAnswer, fillWidth = true)
            }
        } else {
            Row(modifier = Modifier.padding(top = 8.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.widthIn(min = TextStart), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Text("Aaj doodh laya?", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                MilkAnswer(taken, onAnswer)
            }
        }
    }
}

/** Yes or no as one control with two halves, so today's answer is visible at a glance. */
@Composable
private fun MilkAnswer(taken: Boolean, onAnswer: (Boolean) -> Unit, fillWidth: Boolean = false) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.outlineVariant)
            .padding(2.dp)
            .selectableGroup()
    ) {
        listOf("Haan" to true, "Nahi" to false).forEach { (label, answer) ->
            val selected = answer == taken
            Box(
                modifier = Modifier
                    .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.primary else Color.Transparent)
                    .selectable(selected = selected, role = Role.RadioButton) {
                        if (!selected) {
                            view.tick(on = true)
                            onAnswer(answer)
                        }
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = if (selected) colors.onPrimary else colors.onSurface)
            }
        }
    }
}

// ---------- Money ----------

/** Spending first. Bills and rent only show up while something is open. */
@Composable
internal fun MoneyGroup(state: PlanState, onMoney: () -> Unit, onBills: () -> Unit, modifier: Modifier = Modifier) {
    val rent = state.rentees.sumOf { it.totalPending }
    GroupSurface(modifier) {
        Column(modifier = Modifier.clickable(onClickLabel = "Open Money", onClick = onMoney)) {
            MoneyLine("Spent this month", money(state.spentThisMonth), detail = null)
            if (state.budget > 0 || state.budgetNote != null) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.budget > 0) BudgetBar(state.spentThisMonth, state.budget)
                    state.budgetNote?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (state.billsPending > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            MoneyLine("Bills to pay", money(state.billsPending), "Milk and garage", Modifier.clickable(onClickLabel = "Open bills", onClick = onBills))
        }
        if (rent > 0) {
            Hairline(Modifier.padding(start = 16.dp))
            MoneyLine(
                "Rent to collect",
                money(rent),
                "${state.rentees.count { it.totalPending > 0 }} of ${state.rentees.size} rentees",
                Modifier.clickable(onClickLabel = "Open rentees", onClick = onBills)
            )
        }
    }
}

@Composable
private fun MoneyLine(title: String, amount: String, detail: String?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(amount, style = MaterialTheme.typography.titleMedium.tabular(), modifier = Modifier.padding(start = 12.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
fun BudgetBar(spent: Double, budget: Double) {
    LinearProgressIndicator(
        progress = { (spent / budget).coerceIn(0.0, 1.0).toFloat() },
        color = if (spent > budget) readable(UnpaidRed) else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 6.dp, max = 6.dp)
            .clip(CircleShape)
    )
}

// ---------- Adding ----------

/** Always within reach of the thumb: say it in your own words, or fill in a reminder. */
@Composable
internal fun QuickAdd(onAsk: () -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val page = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to page.copy(alpha = 0f), 0.45f to page, 1f to page)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .padding(start = 16.dp, top = 28.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onAsk,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "Ask the assistant" }
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        "“Kal 5 baje dawai yaad dilana”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            FilledIconButton(onClick = onAdd, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
            }
        }
    }
}
