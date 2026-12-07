package io.hydrabox.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A group of rows under a name. The name is a label, not a headline. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .semantics { heading() }
                .padding(start = UiTokens.spacing * 1.5f, top = UiTokens.spacing * 2, bottom = UiTokens.spacing / 2),
    )
}

/**
 * One M3 Expressive segmented block for related rows: outer corners clip at 20 dp while each
 * inner row keeps 6 dp corners separated by a crisp 3 dp gap.
 */
@Composable
fun SectionGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        title?.let { SectionHeader(it) }
        Column(
            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large),
            verticalArrangement = Arrangement.spacedBy(UiTokens.groupGap),
            content = content,
        )
    }
}

/**
 * The one row every list is built from. A row is a tonal container, not a card with a
 * shadow: elevation in this app is carried by colour, per the token rules.
 */
@Composable
fun HydraRow(
    title: String,
    supporting: String? = null,
    leading: ImageVector? = null,
    /**
     * A subscription's own mark for the row — a country flag it put in front of the name. It takes
     * the leading slot the generic glyph would have had, because the glyph says which kind of
     * thing this is and the flag says which one.
     */
    leadingFlag: String? = null,
    tone: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: Shape = RoundedCornerShape(UiTokens.innerCorner),
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = 2,
    leadingContent: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = shape,
        color = tone,
        modifier = modifier.fillMaxWidth().tvFocusOutline().semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing * 1.5f),
            modifier =
                Modifier
                    .heightIn(min = if (LocalTvMode.current) 60.dp else 48.dp)
                    .padding(horizontal = UiTokens.spacing * 2, vertical = UiTokens.spacing * 1.25f),
        ) {
            when {
                leadingContent != null -> leadingContent()
                leadingFlag != null -> {
                    Text(
                        leadingFlag,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.width(24.dp),
                        textAlign = TextAlign.Center,
                    )
                }

                leading != null -> {
                    Icon(
                        leading,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                supporting?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/** A setting that is on or off, with the consequence spelled out under its name. */
@Composable
fun ToggleRow(
    title: String,
    supporting: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    titleMaxLines: Int = 2,
    leadingContent: @Composable (() -> Unit)? = null,
) {
    HydraRow(
        title = title,
        supporting = supporting,
        leading = leading,
        titleMaxLines = titleMaxLines,
        leadingContent = leadingContent,
        onClick = if (enabled) ({ onCheckedChange(!checked) }) else null,
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

/** A row that opens something else, showing the value it currently holds. */
@Composable
fun ValueRow(
    title: String,
    value: String?,
    leading: ImageVector? = null,
    onClick: () -> Unit,
) = HydraRow(
    title = title,
    supporting = value,
    leading = leading,
    onClick = onClick,
    trailing = {
        Icon(
            HydraIcons.Chevron,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    },
)

/** One number with its name. Used for traffic, never for runtime internals. */
@Composable
fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(UiTokens.spacing * 2),
            verticalArrangement = Arrangement.spacedBy(UiTokens.spacing * 0.5f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(UiTokens.spacing)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** A reading uses the full width; its quiet label sits above the value. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FactRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    detail: String? = null,
    accent: Color? = null,
    trailingIcon: ImageVector = HydraIcons.Chevron,
    modifier: Modifier = Modifier,
    valueMaxLines: Int = 1,
    detailMaxLines: Int = 1,
    secondaryDetail: String? = null,
    valueDetail: String? = null,
    headerDetail: String? = null,
    headerIcon: ImageVector? = null,
    flag: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth().tvFocusOutline().semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(min = if (LocalTvMode.current) 60.dp else 48.dp).padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    headerDetail?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            headerIcon?.let { icon ->
                                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                it,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (headerIcon != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                // Related values stay together. On narrow screens the extra value moves
                // below as a whole instead of forming a distant second column.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (flag != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Text(flag, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                value,
                                modifier = Modifier.weight(1f),
                                style = UiTokens.figures(MaterialTheme.typography.bodyMedium),
                                color = accent ?: MaterialTheme.colorScheme.onSurface,
                                maxLines = valueMaxLines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            value,
                            modifier = Modifier.alignByBaseline(),
                            style = UiTokens.figures(MaterialTheme.typography.bodyMedium),
                            color = accent ?: MaterialTheme.colorScheme.onSurface,
                            maxLines = valueMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    valueDetail?.let {
                        Text(
                            it,
                            modifier = Modifier.alignByBaseline(),
                            style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (detail != null || secondaryDetail != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        detail?.let {
                            Text(
                                it,
                                style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = detailMaxLines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        secondaryDetail?.let {
                            Text(
                                it,
                                style = UiTokens.figures(MaterialTheme.typography.labelMedium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
