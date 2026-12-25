package com.tracker.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tracker.app.ui.theme.tabular
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * The parts every screen is built from: a large title that shrinks while scrolling, and plain
 * groups of rows on a quiet page.
 */

/** Text after an icon or a circle starts here, and so do the lines between such rows. */
val TextStart = 56.dp

/** Wide screens keep a comfortable line length. */
private val MaxWidth = 640.dp

private val BarHeight = 48.dp

/**
 * A scrolling screen with a large title. [onBack] adds a back button, [trailing] sits next to the
 * title, and [dock] stays at the bottom, in reach of the thumb. Messages in [snackbar] show above it.
 */
@Composable
fun ListScreen(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    dock: (@Composable RowScope.() -> Unit)? = null,
    snackbar: SnackbarHostState? = null,
    content: LazyListScope.() -> Unit
) {
    val list = rememberLazyListState()
    // The small title takes over once the large one has scrolled away.
    val titleHeight = with(LocalDensity.current) { BarHeight.toPx() }
    val collapsed by remember(titleHeight) {
        derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > titleHeight }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = list,
            modifier = Modifier
                .widthIn(max = MaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = if (onBack == null) 16.dp else BarHeight + 4.dp,
                end = 16.dp,
                bottom = if (dock == null) 24.dp else 112.dp
            )
        ) {
            item(key = "title") { LargeTitle(title, subtitle, trailing) }
            content()
        }

        AnimatedVisibility(visible = collapsed, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxWidth()) { SmallTitle(title) }
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
            }
        }

        if (dock != null) {
            val page = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to page.copy(alpha = 0f), 0.45f to page, 1f to page)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = MaxWidth)
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 28.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) { dock(this) }
            }
        }
        if (snackbar != null) {
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = MaxWidth)
                    .padding(start = 4.dp, end = 4.dp, bottom = if (dock == null) 4.dp else 80.dp)
            ) { Snackbar(it, shape = RoundedCornerShape(14.dp)) }
        }
    }
}

@Composable
private fun LargeTitle(title: String, subtitle: String?, trailing: (@Composable RowScope.() -> Unit)?) {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            trailing?.invoke(this)
        }
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Replaces the large title while scrolling. The large one is already read out, so this one is silent. */
@Composable
private fun SmallTitle(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.heightIn(min = BarHeight), contentAlignment = Alignment.Center) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
        Hairline()
    }
}

/** Offers to take something back for a few seconds. */
class Undo(private val scope: CoroutineScope, val snackbar: SnackbarHostState) {
    fun offer(message: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(message, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo()
        }
    }
}

@Composable
fun rememberUndo(): Undo {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    return remember { Undo(scope, snackbar) }
}

// ---------- Groups ----------

data class RowPosition(val index: Int, val count: Int) {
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
fun GroupTitle(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        trailing?.invoke()
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier = modifier, thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

/** A whole group, or with [position] one of its rows. */
@Composable
fun GroupSurface(
    modifier: Modifier = Modifier,
    position: RowPosition = RowPosition(0, 1),
    lineStart: Dp = TextStart,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(position.shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        content()
        if (!position.isLast) Hairline(Modifier.padding(start = lineStart))
    }
}

/** A short explanation, inside or below a group. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** The number a screen is about, with room for a button below. */
@Composable
fun BigNumber(title: String, value: String, detail: String? = null, content: @Composable ColumnScope.() -> Unit = {}) {
    GroupSurface {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineLarge.tabular(), modifier = Modifier.padding(top = 2.dp))
            if (detail != null) Note(detail, Modifier.padding(top = 2.dp))
            content()
        }
    }
}

/** A name on the left, a value on the right. With [onClick] it has an arrow and can be tapped. */
@Composable
fun ValueRow(
    title: String,
    value: String? = null,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(start = if (icon == null) 16.dp else 0.dp, top = 10.dp, end = if (onClick == null) 16.dp else 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) RowIcon(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (detail != null) Note(detail)
        }
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .widthIn(max = 220.dp)
            )
        }
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun RowIcon(icon: ImageVector) {
    Box(modifier = Modifier.width(TextStart), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun SwitchLine(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Note(detail)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

// ---------- Controls ----------

/** A light tap you can feel, if the phone has it switched on. */
fun View.tick(on: Boolean = true) {
    val kind = if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
    performHapticFeedback(kind)
}

/** Two answers as one control with two halves, so the current one is visible at a glance. */
@Composable
fun EitherOr(yes: String, no: String, isYes: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, fillWidth: Boolean = false) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = (if (fillWidth) modifier.fillMaxWidth() else modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.outlineVariant)
            .padding(2.dp)
            .selectableGroup()
    ) {
        listOf(yes to true, no to false).forEach { (label, answer) ->
            val selected = answer == isYes
            Box(
                modifier = Modifier
                    .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.primary else Color.Transparent)
                    .selectable(selected = selected, role = Role.RadioButton) {
                        if (!selected) {
                            view.tick()
                            onChange(answer)
                        }
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = if (selected) colors.onPrimary else colors.onSurface, maxLines = 1)
            }
        }
    }
}

/** A question with [EitherOr] next to it, or below it when the text is large. */
@Composable
fun EitherOrRow(title: String, yes: String, no: String, isYes: Boolean, onChange: (Boolean) -> Unit, icon: ImageVector? = null) {
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            EitherOr(yes, no, isYes, onChange, fillWidth = true)
        }
    } else {
        Row(
            modifier = Modifier.padding(start = if (icon == null) 16.dp else 0.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) RowIcon(icon)
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            EitherOr(yes, no, isYes, onChange, Modifier.padding(start = 8.dp))
        }
    }
}

/** Text that grows with the phone's text size only up to [max], for places that can't get wider. */
@Composable
fun CappedText(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, max)), content = content)
}

/** The round button at the bottom of a screen. */
@Composable
fun RoundAdd(description: String, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        Icon(Icons.Rounded.Add, contentDescription = description)
    }
}

/** Two arrows to go through the months. */
@Composable
fun MonthArrows(onPrevious: () -> Unit, onNext: () -> Unit, nextEnabled: Boolean = true) {
    IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month") }
    IconButton(onClick = onNext, enabled = nextEnabled) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month") }
}

/** How much of a whole: the budget, or a category next to the largest one. */
@Composable
fun ThinBar(share: Double, modifier: Modifier = Modifier, over: Boolean = false) {
    LinearProgressIndicator(
        progress = { share.coerceIn(0.0, 1.0).toFloat() },
        color = if (over) readable(UnpaidRed) else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 6.dp, max = 6.dp)
            .clip(CircleShape)
    )
}

/** A text field that looks like the groups around it. */
@Composable
fun QuietField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    isError: Boolean = false,
    placeholder: String? = null,
    supporting: String? = null,
    secret: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supporting?.let { { Text(it) } },
        singleLine = singleLine,
        isError = isError,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            errorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    )
}
