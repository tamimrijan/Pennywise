package com.tamimrijan.pennywise.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath

val MaxContentWidth = 720.dp
val ScreenPadding = 20.dp
val FloatingNavSpace = 118.dp

/**
 * Custom Compose Shape wrapping androidx.graphics.shapes.Morph for expressive hero morphs.
 */
class MorphShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = morph.toPath(progress = progress.coerceIn(0f, 1f)).asComposePath()
        matrix.reset()
        matrix.scale(size.width, size.height)
        path.transform(matrix)
        return Outline.Generic(path)
    }
}

fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer, topEnd = outer,
            bottomStart = inner, bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner, topEnd = inner,
            bottomStart = outer, bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun SegmentedGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        content = content
    )
}

@Composable
fun SegmentedRowCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = segmentShape(index, count)
    val animationsEnabled = rememberAnimationsEnabled()
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed && animationsEnabled) 0.985f else 1f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "rowPressScale"
        )
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .scale(pressScale)
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
            shape = shape,
            color = containerColor,
            interactionSource = interactionSource,
            onClick = onClick,
            content = content
        )
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
            shape = shape,
            color = containerColor,
            content = content
        )
    }
}

enum class ExpressiveIconMotion {
    NONE,
    LIFT,
    DROP,
    ROTATE,
    PULSE
}

@Composable
fun ExpressiveActionIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    pressed: Boolean,
    motion: ExpressiveIconMotion = ExpressiveIconMotion.PULSE,
    modifier: Modifier = Modifier,
    tint: Color = androidx.compose.material3.LocalContentColor.current
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val active = pressed && animationsEnabled
    val scale by animateFloatAsState(
        targetValue = if (active && motion == ExpressiveIconMotion.PULSE) 1.14f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionIconScale"
    )
    val offsetY by animateDpAsState(
        targetValue = when {
            !active -> 0.dp
            motion == ExpressiveIconMotion.LIFT -> (-2.5).dp
            motion == ExpressiveIconMotion.DROP -> 2.5.dp
            else -> 0.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionIconOffsetY"
    )
    val rotation by animateFloatAsState(
        targetValue = if (active && motion == ExpressiveIconMotion.ROTATE) 24f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "actionIconRotation"
    )
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .offset(y = offsetY)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
    )
}

@Composable
fun IconShape(
    polygon: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(polygon.toShape())
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun ListRow(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null
) {
    SegmentedRowCard(
        index = index,
        count = count,
        modifier = modifier,
        containerColor = containerColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
    }
}

@Composable
fun PageTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            action()
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    fadeIn(fastEffects) togetherWith fadeOut(fastEffects)
                },
                label = "statTileValue"
            ) { displayValue ->
                Text(
                    text = displayValue,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!sublabel.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed && animationsEnabled) 0.97f else 1f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "statTilePress"
        )
        Surface(
            modifier = modifier.scale(pressScale),
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            interactionSource = interactionSource,
            onClick = onClick,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            content = content
        )
    }
}

@Composable
fun Pill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun NoticeCard(
    title: String,
    body: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.88f)
                )
            }
            if (action != null) {
                Spacer(Modifier.width(8.dp))
                action()
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    polygon: RoundedPolygon,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val isResumed = rememberIsLifecycleResumed()
    val badgeRotation = if (animationsEnabled && isResumed) {
        val infinite = rememberInfiniteTransition(label = "emptyStatePolygonRotation")
        val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "emptyBadgeAngle"
        )
        angle
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer { rotationZ = badgeRotation }
                    .clip(polygon.toShape())
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (body.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun PillTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (tabs.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val animationsEnabled = rememberAnimationsEnabled()
    val pillHeight = if (compact) 38.dp else 44.dp
    val outerPad = if (compact) 4.dp else 5.dp

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(outerPad)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * clampedIndex,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "pillTabIndicatorOffset"
            )

            // Fluid sliding active indicator pill
            Box(
                modifier = Modifier
                    .offset(x = if (animationsEnabled) indicatorOffset else tabWidth * clampedIndex)
                    .width(tabWidth)
                    .height(pillHeight)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = idx == clampedIndex
                    val fg by animateColorAsState(
                        targetValue = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "pillTabFg"
                    )
                    val labelScale by animateFloatAsState(
                        targetValue = if (active && animationsEnabled) 1.04f else 1f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "pillTabLabelScale"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .height(pillHeight)
                            .clip(CircleShape)
                            .semantics { this.selected = active }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) { onSelect(idx) }
                            .padding(horizontal = if (tabs.size >= 4 || compact) 6.dp else 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = (if (tabs.size >= 4 || compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall).copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.scale(labelScale)
                        )
                    }
                }
            }
        }
    }
}

data class FloatingNavItem<T>(
    val id: T,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

@Composable
fun <T> FloatingNav(
    items: List<FloatingNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 10.dp,
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selected
                    val weight by animateFloatAsState(
                        targetValue = if (isSelected) 1.85f else 1f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "navWeight"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "navBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "navFg"
                    )
                    NavPillButton(
                        item = item,
                        isSelected = isSelected,
                        weight = weight,
                        bgColor = bgColor,
                        contentColor = contentColor,
                        onClick = { onSelect(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> RowScope.NavPillButton(
    item: FloatingNavItem<T>,
    isSelected: Boolean,
    weight: Float,
    bgColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animationsEnabled = rememberAnimationsEnabled()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "navPressScale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.12f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "navIconScale"
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled && item.label.equals("Settings", ignoreCase = true)) 28f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "navIconRotation"
    )
    Box(
        modifier = Modifier
            .weight(weight)
            .height(54.dp)
            .scale(pressScale)
            .clip(CircleShape)
            .background(bgColor)
            .semantics { this.selected = isSelected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            AnimatedContent(
                targetState = isSelected,
                transitionSpec = {
                    if (animationsEnabled) {
                        (fadeIn(fastEffects) + scaleIn(initialScale = 0.84f, animationSpec = fastSpatial)) togetherWith
                            (fadeOut(fastEffects) + scaleOut(targetScale = 0.84f, animationSpec = fastSpatial))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                label = "navIconMorph"
            ) { active ->
                Icon(
                    imageVector = if (active) item.selectedIcon else item.icon,
                    contentDescription = item.label,
                    tint = contentColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                            rotationZ = iconRotation
                        }
                )
            }
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                    shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec())
            ) {
                Row {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
