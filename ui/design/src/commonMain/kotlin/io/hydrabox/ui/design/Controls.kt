package io.hydrabox.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/** The action a screen wants pressed. One per screen region, never two side by side. */
@Composable
fun PrimaryAction(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.tvFocusOutline()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryAction(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = modifier.tvFocusOutline()) { Text(label) }
}

@Composable
fun TonalAction(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier.tvFocusOutline()) { Text(label) }
}

/**
 * A row of actions that runs out of width instead of clipping.
 *
 * Three buttons with Russian labels do not fit one line on a phone, and a plain `Row`
 * answers that by squeezing the last one off the screen: the reported "broken actions" in
 * the import row were buttons the person could see the left edge of and not press. Wrapping
 * is the only behaviour that keeps every action reachable at every width and font scale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing),
    verticalArrangement = Arrangement.spacedBy(UiTokens.spacing / 2),
    modifier = modifier.fillMaxWidth(),
) { content() }

/** Tonal Material 3 Expressive segmented pill choice. */
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        Layout(
            modifier = Modifier.fillMaxWidth().selectableGroup().padding(3.dp),
            content = {
                options.forEach { (value, label) ->
                    val chosen = selected == value
                    Surface(
                        shape = CircleShape,
                        color = if (chosen) scheme.secondaryContainer else Color.Transparent,
                        contentColor = if (chosen) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .selectable(selected = chosen, role = Role.Tab, onClick = { onSelect(value) })
                            .tvFocusOutline(),
                    ) {
                        Box(
                            modifier = Modifier.heightIn(min = 34.dp).padding(horizontal = 6.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (chosen) {
                                    Icon(HydraIcons.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val count = measurables.size
            val gapPx = 3.dp.roundToPx()
            val minHeightPx = 34.dp.roundToPx()
            val intrinsicWidths = IntArray(count) { i -> measurables[i].maxIntrinsicWidth(Constraints.Infinity) }
            val widths =
                if (!constraints.hasBoundedWidth) {
                    intrinsicWidths
                } else {
                    val available = (constraints.maxWidth - gapPx * (count - 1)).coerceAtLeast(0)
                    allocateSegmentWidths(intrinsicWidths, available)
                }
            val totalWidth =
                if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    (widths.sum() + gapPx * (count - 1)).coerceAtLeast(constraints.minWidth)
                }
            val rowHeight = maxOf(minHeightPx, measurables.indices.maxOf { i -> measurables[i].maxIntrinsicHeight(widths[i]) })
            val clampedHeight =
                if (constraints.hasBoundedHeight) {
                    rowHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
                } else {
                    rowHeight.coerceAtLeast(constraints.minHeight)
                }
            val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints.fixed(widths[i], clampedHeight)) }
            layout(totalWidth, clampedHeight) {
                var x = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(x, 0)
                    x += placeable.width + gapPx
                }
            }
        }
    }
}

private fun allocateSegmentWidths(
    intrinsicWidths: IntArray,
    available: Int,
): IntArray {
    val count = intrinsicWidths.size
    if (count == 0) return IntArray(0)
    val equalShare = available / count
    if (intrinsicWidths.max() <= equalShare) {
        val rem = available % count
        return IntArray(count) { i -> equalShare + if (i < rem) 1 else 0 }
    }
    val totalIntrinsic = intrinsicWidths.sum()
    if (totalIntrinsic <= available) {
        val extra = available - totalIntrinsic
        val baseExtra = extra / count
        val rem = extra % count
        return IntArray(count) { i -> intrinsicWidths[i] + baseExtra + if (i < rem) 1 else 0 }
    }
    val widths = IntArray(count)
    val settled = BooleanArray(count)
    var remainingWidth = available
    var remainingCount = count
    while (remainingCount > 0) {
        val share = remainingWidth / remainingCount
        var changed = false
        for (i in 0 until count) {
            if (!settled[i] && intrinsicWidths[i] <= share) {
                widths[i] = intrinsicWidths[i]
                settled[i] = true
                remainingWidth -= intrinsicWidths[i]
                remainingCount--
                changed = true
            }
        }
        if (!changed) {
            val finalShare = remainingWidth / remainingCount
            var rem = remainingWidth % remainingCount
            for (i in 0 until count) {
                if (!settled[i]) {
                    widths[i] = finalShare + if (rem-- > 0) 1 else 0
                }
            }
            break
        }
    }
    return widths
}

/** A single-line or multi-line input. Labels say what goes in, not which format parses. */
@Composable
fun HydraField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) = OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    supportingText = supporting?.let { { Text(it) } },
    isError = isError,
    singleLine = singleLine,
    minLines = minLines,
    keyboardOptions = keyboardOptions,
    visualTransformation = visualTransformation,
    trailingIcon = trailingIcon,
    shape = MaterialTheme.shapes.medium,
    modifier = modifier.fillMaxWidth().tvFocusOutline(),
)

/**
 * Anything irreversible asks first, and the question names the consequence rather than
 * repeating the button.
 */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(body) },
    confirmButton = {
        TextButton(
            onClick = onConfirm,
            modifier = Modifier.tvFocusOutline(),
            colors =
                if (destructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                },
        ) { Text(confirmLabel) }
    },
    dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.tvFocusOutline()) { Text(dismissLabel) } },
    shape = MaterialTheme.shapes.extraLarge,
)

/** One choice out of a few, where a switch would not say what the alternatives are. */
@Composable
fun OptionRow(
    title: String,
    supporting: String?,
    selected: Boolean,
    onClick: () -> Unit,
) = HydraRow(
    title = title,
    supporting = supporting,
    leading = null,
    tone = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
    onClick = onClick,
    trailing = {
        RadioButton(selected = selected, onClick = null)
    },
)

/**
 * One choice out of a few, asked in a dialog instead of as a permanent block of rows.
 *
 * A five-way choice that is changed once a year does not deserve five rows on a screen a person
 * scrolls every day; the row shows the current value and this asks for the new one.
 */
@Composable
fun ChoiceDialog(
    title: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        // Six options and a large font scale do not fit a dialog on a short screen, and an
        // AlertDialog does not scroll its own content.
        Column(
            verticalArrangement = Arrangement.spacedBy(UiTokens.groupGap),
            modifier = Modifier.verticalScroll(rememberScrollState()),
            content = content,
        )
    },
    confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.tvFocusOutline()) { Text(dismissLabel) } },
    shape = MaterialTheme.shapes.extraLarge,
)

/** One value to type, one question, one confirmation. Used for renaming, not for forms. */
@Composable
fun InputDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    supporting: String? = null,
    isError: Boolean = false,
    confirmEnabled: Boolean = value.isNotBlank(),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        HydraField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            supporting = supporting,
            isError = isError,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
        )
    },
    confirmButton = {
        TextButton(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.tvFocusOutline()) { Text(confirmLabel) }
    },
    dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.tvFocusOutline()) { Text(dismissLabel) } },
    shape = MaterialTheme.shapes.extraLarge,
)

/**
 * One server in a list: what it is called, what it is and how fast it answered, whether it is
 * the one.
 */
@Composable
fun ServerRow(
    name: String,
    detail: String?,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    measuring: Boolean = false,
    /** The flag the subscription put in front of the name, when it put one there. */
    flag: String? = null,
    latencyBadge: String? = null,
    latencyColor: Color? = null,
) = HydraRow(
    title = name,
    supporting = detail,
    leading = icon,
    leadingFlag = flag,
    tone = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(if (selected) UiTokens.selectedRadius else UiTokens.innerCorner),
    onClick = onClick,
    titleMaxLines = 1,
    trailing = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
            if (measuring) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else if (latencyBadge != null && latencyColor != null) {
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = latencyColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        latencyBadge,
                        style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                        color = latencyColor,
                        modifier = Modifier.padding(horizontal = UiTokens.spacing, vertical = 3.dp),
                    )
                }
            }
            if (selected) {
                Icon(
                    HydraIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    },
)

/**
 * Ask again, and show that the asking is under way.
 *
 * A refresh that only greys its own icon out looks like a button that stopped working. The
 * icon turns for as long as the request is in flight, which is the same fact the row would
 * otherwise need a second line of text to state, and it stops turning when the answer is in.
 */
@Composable
fun RefreshButton(
    busy: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalUiCapabilities.current.reducedMotion
    val angle =
        if (busy && !reduced) {
            rememberInfiniteTransition(label = "refresh")
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing), RepeatMode.Restart),
                    label = "refresh-angle",
                ).value
        } else {
            0f
        }
    IconButton(
        onClick = onClick,
        enabled = !busy,
        // A turning icon that is also greyed out reads as broken rather than busy: the button
        // refuses a second tap, and the colour stays the one that says it is working.
        colors =
            IconButtonDefaults.iconButtonColors(
                disabledContentColor = MaterialTheme.colorScheme.primary,
            ),
        modifier = modifier.tvFocusOutline(),
    ) {
        Icon(
            HydraIcons.Refresh,
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp).rotate(angle),
        )
    }
}
