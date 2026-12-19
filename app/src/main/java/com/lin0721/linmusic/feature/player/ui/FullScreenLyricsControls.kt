package com.lin0721.linmusic.feature.player.ui

import com.lin0721.linmusic.core.ui.theme.melodiaNumberStyle

import com.lin0721.linmusic.core.ui.components.MelodiaSwitch
import com.lin0721.linmusic.core.ui.components.PlayPauseIcon
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SheetValue
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import com.lin0721.linmusic.core.i18n.S
import com.lin0721.linmusic.core.ui.components.MelodiaDragHandle
import com.lin0721.linmusic.core.ui.components.MelodiaIconButton
import com.lin0721.linmusic.core.player.PlayMode
import com.lin0721.linmusic.core.ui.interaction.pressable
import com.lin0721.linmusic.core.ui.theme.BottomSheetShape
import com.lin0721.linmusic.core.ui.theme.LocalMelodiaWindowSizeClass
import com.lin0721.linmusic.core.ui.theme.LocalUiMotion
import com.lin0721.linmusic.core.ui.theme.MelodiaColors
import com.lin0721.linmusic.core.ui.theme.MelodiaPress
import com.lin0721.linmusic.core.ui.theme.MelodiaSpacing
import com.lin0721.linmusic.core.ui.theme.MelodiaWindowSizeClass
import kotlin.math.abs
import kotlin.math.roundToInt
import com.lin0721.linmusic.core.plugin.CONTROL_BUTTONS
import com.lin0721.linmusic.core.preferences.PlayerButtonLayout
import com.lin0721.linmusic.core.preferences.PlayerButtonLayoutConfig
import com.lin0721.linmusic.core.ui.icons.MelodiaIcons
import com.lin0721.linmusic.core.ui.icons.Check
import com.lin0721.linmusic.core.ui.icons.Repeat
import com.lin0721.linmusic.core.ui.icons.RepeatOne
import com.lin0721.linmusic.core.ui.icons.Shuffle
import com.lin0721.linmusic.core.ui.icons.SkipNext
import com.lin0721.linmusic.core.ui.icons.SkipPrevious
import com.lin0721.linmusic.core.ui.icons.Delete
import com.lin0721.linmusic.core.ui.icons.MoreVert
import com.lin0721.linmusic.core.ui.icons.Share
import com.lin0721.linmusic.feature.player.presentation.LYRIC_SECONDARY_MODE_JYUTPING
import com.lin0721.linmusic.feature.player.presentation.LYRIC_SECONDARY_MODE_NONE
import com.lin0721.linmusic.feature.player.presentation.LYRIC_SECONDARY_MODE_ROMA
import com.lin0721.linmusic.feature.player.presentation.LYRIC_SECONDARY_MODE_TRANSLATION

private val PopupEnterEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

// ────────────────────────────────────────────────────────────────────────────
// 注音/翻译切换按钮与向上弹出的紧凑菜单（竖屏全屏歌词与平板横屏共用）
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun SecondaryLyricModeButton(
    secondaryMode: String,
    hasTranslation: Boolean,
    hasRoma: Boolean,
    hasJyutping: Boolean,
    jyutpingShowTone: Boolean,
    jyutpingTailHighlight: Boolean,
    onSelectSecondaryMode: (String) -> Unit,
    onJyutpingShowToneChange: (Boolean) -> Unit,
    onJyutpingTailHighlightChange: (Boolean) -> Unit,
    onMenuExpandedChange: (Boolean) -> Unit = {},
    badgeAlignment: Alignment = Alignment.CenterStart,
    popupAlignment: Alignment = Alignment.BottomStart,
    activeBadgeTint: Color = MelodiaColors.TextPrimary,
    inactiveBadgeTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    primaryFontSizeSp: Float = 16f,
    secondaryFontSizeSp: Float = 11f,
    modifier: Modifier = Modifier
) {
    val lyricsStrings = S.player.lyrics
    val motion = LocalUiMotion.current
    val density = LocalDensity.current
    var menuExpanded by remember { mutableStateOf(false) }
    var popupMounted by remember { mutableStateOf(false) }
    val popupProgress = remember { Animatable(0f) }

    val setExpanded: (Boolean) -> Unit = { open ->
        menuExpanded = open
        onMenuExpandedChange(open)
    }

    LaunchedEffect(menuExpanded, motion.enabled) {
        if (menuExpanded) {
            popupMounted = true
            if (motion.enabled) {
                popupProgress.animateTo(1f, androidx.compose.animation.core.tween(210, easing = PopupEnterEasing))
            } else {
                popupProgress.snapTo(1f)
            }
        } else if (popupMounted) {
            if (motion.enabled) {
                popupProgress.animateTo(0f, androidx.compose.animation.core.tween(150, easing = FastOutSlowInEasing))
            } else {
                popupProgress.snapTo(0f)
            }
            popupMounted = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { onMenuExpandedChange(false) }
    }

    val hasAnyOption = hasTranslation || hasRoma || hasJyutping
    val isCurrentAvailable = when (secondaryMode) {
        LYRIC_SECONDARY_MODE_TRANSLATION -> hasTranslation
        LYRIC_SECONDARY_MODE_ROMA -> hasRoma
        LYRIC_SECONDARY_MODE_JYUTPING -> hasJyutping
        else -> false
    }
    val (badgeText, badgeSub) = when {
        secondaryMode == LYRIC_SECONDARY_MODE_JYUTPING && hasJyutping ->
            lyricsStrings.badgeJyutpingPrimary to lyricsStrings.badgeSecondaryChar
        secondaryMode == LYRIC_SECONDARY_MODE_ROMA && hasRoma ->
            lyricsStrings.badgeRomaPrimary to lyricsStrings.badgeSecondaryChar
        else -> lyricsStrings.badgeTranslationPrimary to lyricsStrings.badgeSecondaryChar
    }
    val badgeTint = when {
        !hasAnyOption -> inactiveBadgeTint.copy(alpha = 0.35f)
        secondaryMode == LYRIC_SECONDARY_MODE_NONE || !isCurrentAvailable -> inactiveBadgeTint.copy(alpha = 0.65f)
        else -> activeBadgeTint
    }
    val canOpenMenu = hasAnyOption || secondaryMode != LYRIC_SECONDARY_MODE_NONE

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .pressable(if (canOpenMenu) MelodiaPress.Icon else MelodiaPress.None) {
                    if (canOpenMenu) setExpanded(!menuExpanded)
                },
            contentAlignment = badgeAlignment
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = badgeText,
                    color = badgeTint,
                    fontSize = primaryFontSizeSp.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = badgeSub,
                    color = badgeTint,
                    fontSize = secondaryFontSizeSp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 1.dp, bottom = 1.dp)
                )
            }
        }

        if (popupMounted) {
            val offsetYPx = -with(density) { 46.dp.roundToPx() }
            val slidePx = with(density) { 6.dp.toPx() }
            val originX = if (popupAlignment == Alignment.BottomEnd) 1f else 0f
            Popup(
                alignment = popupAlignment,
                offset = IntOffset(0, offsetYPx),
                onDismissRequest = { setExpanded(false) },
                properties = PopupProperties(focusable = true)
            ) {
                val p = popupProgress.value
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(0.5.dp, MelodiaColors.Overlay.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .widthIn(min = 216.dp, max = 256.dp)
                        .graphicsLayer {
                            alpha = p
                            val s = 0.95f + 0.05f * p
                            scaleX = s
                            scaleY = s
                            translationY = (1f - p) * slidePx
                            transformOrigin = TransformOrigin(originX, 1f)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SecondaryModeMenuItem(
                            label = lyricsStrings.secondaryNoneMenuLabel,
                            selected = secondaryMode == LYRIC_SECONDARY_MODE_NONE,
                            enabled = true,
                            onClick = {
                                onSelectSecondaryMode(LYRIC_SECONDARY_MODE_NONE)
                                setExpanded(false)
                            }
                        )
                        if (hasTranslation) {
                            SecondaryModeMenuItem(
                                label = lyricsStrings.secondaryTranslationMenuLabel,
                                selected = secondaryMode == LYRIC_SECONDARY_MODE_TRANSLATION,
                                enabled = true,
                                onClick = {
                                    onSelectSecondaryMode(LYRIC_SECONDARY_MODE_TRANSLATION)
                                    setExpanded(false)
                                }
                            )
                        }
                        if (hasRoma) {
                            SecondaryModeMenuItem(
                                label = lyricsStrings.secondaryRomaMenuLabel,
                                selected = secondaryMode == LYRIC_SECONDARY_MODE_ROMA,
                                enabled = true,
                                onClick = {
                                    onSelectSecondaryMode(LYRIC_SECONDARY_MODE_ROMA)
                                    setExpanded(false)
                                }
                            )
                        }
                        if (hasJyutping) {
                            SecondaryModeMenuItem(
                                label = lyricsStrings.secondaryJyutping,
                                selected = secondaryMode == LYRIC_SECONDARY_MODE_JYUTPING,
                                enabled = true,
                                onClick = {
                                    if (secondaryMode == LYRIC_SECONDARY_MODE_JYUTPING) {
                                        setExpanded(false)
                                    } else {
                                        onSelectSecondaryMode(LYRIC_SECONDARY_MODE_JYUTPING)
                                    }
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = secondaryMode == LYRIC_SECONDARY_MODE_JYUTPING && hasJyutping,
                            enter = fadeIn(motion.tween(180)) + expandVertically(motion.tween(200, easing = PopupEnterEasing)),
                            exit = fadeOut(motion.tween(120)) + shrinkVertically(motion.tween(150))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                HorizontalDivider(
                                    color = MelodiaColors.Overlay.copy(alpha = 0.12f),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                SecondaryMenuToggleRow(
                                    label = lyricsStrings.jyutpingShowToneTitle,
                                    checked = jyutpingShowTone,
                                    onCheckedChange = onJyutpingShowToneChange
                                )
                                SecondaryMenuToggleRow(
                                    label = lyricsStrings.jyutpingTailHighlightTitle,
                                    checked = jyutpingTailHighlight,
                                    onCheckedChange = onJyutpingTailHighlightChange
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryModeMenuItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
        if (selected) {
            Icon(
                imageVector = MelodiaIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SecondaryMenuToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        )
        MelodiaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.graphicsLayer(scaleX = 0.76f, scaleY = 0.76f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 全屏歌词操作工具栏（翻译/罗马音/粤拼切换、分享、快捷歌词设置）
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun FullScreenLyricsToolbar(
    secondaryMode: String,
    hasTranslation: Boolean,
    hasRoma: Boolean,
    hasJyutping: Boolean,
    jyutpingShowTone: Boolean,
    jyutpingTailHighlight: Boolean,
    onSelectSecondaryMode: (String) -> Unit,
    onJyutpingShowToneChange: (Boolean) -> Unit,
    onJyutpingTailHighlightChange: (Boolean) -> Unit,
    onMenuExpandedChange: (Boolean) -> Unit = {},
    playbackSpeed: Float = 1.0f,
    onSpeedClick: (() -> Unit)? = null,
    onShareClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsStrings = S.player.lyrics
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧：翻译/罗马音/标准粤拼紧凑菜单按钮（文A / 音A / 粤A）+ 播放倍速胶囊
        Row(
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryLyricModeButton(
                secondaryMode = secondaryMode,
                hasTranslation = hasTranslation,
                hasRoma = hasRoma,
                hasJyutping = hasJyutping,
                jyutpingShowTone = jyutpingShowTone,
                jyutpingTailHighlight = jyutpingTailHighlight,
                onSelectSecondaryMode = onSelectSecondaryMode,
                onJyutpingShowToneChange = onJyutpingShowToneChange,
                onJyutpingTailHighlightChange = onJyutpingTailHighlightChange,
                onMenuExpandedChange = onMenuExpandedChange
            )

            if (onSpeedClick != null) {
                PodcastSpeedChipButton(
                    speed = playbackSpeed,
                    onClick = onSpeedClick
                )
            }
        }

        Row(
            modifier = Modifier.offset(x = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(MelodiaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MelodiaIconButton(onClick = onShareClick) {
                Icon(
                    imageVector = MelodiaIcons.Share,
                    contentDescription = lyricsStrings.shareLyricsDesc,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }

            MelodiaIconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = MelodiaIcons.MoreVert,
                    contentDescription = lyricsStrings.lyricSettingsDesc,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// iOS 胶囊风格歌词字号滑块组件（平滑填充、触感良好、无生硬 steps 点）
// ────────────────────────────────────────────────────────────────────────────
@Composable
fun LyricCapsuleSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 16f..32f,
    modifier: Modifier = Modifier,
    startLabel: String = "A",
    endLabel: String = "A",
    onValueChangeFinished: (() -> Unit)? = null
) {
    var componentWidthPx by remember { mutableFloatStateOf(1f) }
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val progressFraction = remember(value, valueRange) {
        ((value.toFloat() - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    }

    val updateValueFromPosition = rememberUpdatedState { xPx: Float ->
        if (componentWidthPx > 0) {
            val fraction = (xPx / componentWidthPx).coerceIn(0f, 1f)
            val rawValue = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
            onValueChange(rawValue.roundToInt())
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .onSizeChanged { componentWidthPx = it.width.toFloat() }
            .clip(CircleShape)
            .background(MelodiaColors.Selected)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val downY = down.position.y
                    val touchSlop = viewConfiguration.touchSlop
                    var isHorizontalDrag = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pointerChange = event.changes.firstOrNull { it.id == down.id } ?: break

                        if (!pointerChange.pressed) {
                            if (!isHorizontalDrag && !pointerChange.isConsumed) {
                                updateValueFromPosition.value(pointerChange.position.x)
                            }
                            break
                        }

                        if (!isHorizontalDrag && pointerChange.isConsumed) {
                            break
                        }

                        val dx = pointerChange.position.x - downX
                        val dy = pointerChange.position.y - downY

                        if (!isHorizontalDrag) {
                            if (abs(dy) > touchSlop && abs(dy) > abs(dx)) {
                                break
                            }
                            if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                                isHorizontalDrag = true
                                pointerChange.consume()
                                updateValueFromPosition.value(pointerChange.position.x)
                            }
                        } else {
                            pointerChange.consume()
                            updateValueFromPosition.value(pointerChange.position.x)
                        }
                    }
                    currentOnValueChangeFinished?.invoke()
                }
            }
    ) {
        // 激活填充进度
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progressFraction)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )

        // 胶囊两端视觉指示符
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = startLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MelodiaColors.OnAccent.copy(alpha = 0.85f)
            )
            Text(
                text = endLabel,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MelodiaColors.OnAccent.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun LyricSliderSetting(
    label: String,
    valueText: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    startLabel: String = "A",
    endLabel: String = "A"
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(
                text = valueText,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LyricCapsuleSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            startLabel = startLabel,
            endLabel = endLabel
        )
    }
}

@Composable
private fun LyricCompactSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
        MelodiaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.graphicsLayer(scaleX = 0.85f, scaleY = 0.85f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 全屏歌词快捷设置弹窗（字号、行间距、对齐方式、副文本展示）
// ────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenLyricsSettingsSheet(
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    lineSpacing: Int,
    onLineSpacingChange: (Int) -> Unit,
    secondarySpacing: Int,
    onSecondarySpacingChange: (Int) -> Unit,
    alignment: String,
    onAlignmentChange: (String) -> Unit,
    secondaryMode: String,
    onSecondaryModeChange: (String) -> Unit,
    hasTranslation: Boolean,
    hasRoma: Boolean,
    hasJyutping: Boolean = false,
    jyutpingShowTone: Boolean = false,
    onJyutpingShowToneChange: (Boolean) -> Unit = {},
    jyutpingTailHighlight: Boolean = false,
    onJyutpingTailHighlightChange: (Boolean) -> Unit = {},
    advancedKaraokeEffect: Boolean = true,
    onAdvancedKaraokeEffectChange: (Boolean) -> Unit = {},
    springScroll: Boolean = false,
    onSpringScrollChange: (Boolean) -> Unit = {},
    neteaseLyricsEnabled: Boolean = true,
    onNeteaseLyricsEnabledChange: (Boolean) -> Unit = {},
    qqLyricsEnabled: Boolean = true,
    onQqLyricsEnabledChange: (Boolean) -> Unit = {},
    amllLyricsEnabled: Boolean = true,
    onAmllLyricsEnabledChange: (Boolean) -> Unit = {},
    autoHideControls: Boolean = false,
    onAutoHideControlsChange: (Boolean) -> Unit = {},
    centerFirstLine: Boolean = false,
    onCenterFirstLineChange: (Boolean) -> Unit = {},
    keepScreenOn: Boolean = false,
    onKeepScreenOnChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val motion = LocalUiMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = BottomSheetShape,
        dragHandle = { MelodiaDragHandle() }
    ) {
        val nestedScrollConnection = remember(sheetState) {
            object : NestedScrollConnection {
                override suspend fun onPreFling(available: Velocity): Velocity {
                    return if (available.y < 0 && sheetState.targetValue == SheetValue.Expanded) {
                        available
                    } else {
                        Velocity.Zero
                    }
                }
            }
        }

        val segmentedColors = SegmentedButtonDefaults.colors(
            activeContainerColor = MaterialTheme.colorScheme.primary,
            activeContentColor = MaterialTheme.colorScheme.onPrimary,
            activeBorderColor = Color.Transparent,
            inactiveContainerColor = MelodiaColors.Overlay.copy(alpha = 0.08f),
            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            inactiveBorderColor = Color.Transparent,
            disabledActiveContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
            disabledActiveContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.38f),
            disabledActiveBorderColor = Color.Transparent,
            disabledInactiveContainerColor = MelodiaColors.Overlay.copy(alpha = 0.04f),
            disabledInactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            disabledInactiveBorderColor = Color.Transparent
        )

        val lyricsStrings = S.player.lyrics
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = MelodiaSpacing.lg)
                .padding(bottom = MelodiaSpacing.md)
        ) {
            Text(
                text = lyricsStrings.fullscreenSettingsTitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            val isExpanded = LocalMelodiaWindowSizeClass.current == MelodiaWindowSizeClass.Expanded
            val fontSizeRange = if (isExpanded) 20f..40f else 16f..32f
            val displayFontSize = fontSize.coerceIn(
                fontSizeRange.start.roundToInt(),
                fontSizeRange.endInclusive.roundToInt()
            )

            LaunchedEffect(fontSizeRange) {
                if (fontSize !in fontSizeRange.start.roundToInt()..fontSizeRange.endInclusive.roundToInt()) {
                    onFontSizeChange(displayFontSize)
                }
            }

            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            val tabTitles = listOf(lyricsStrings.tabLayout, lyricsStrings.tabEffects, lyricsStrings.tabInterface)
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 页签内容横向滑动淡入淡出，弹窗高度随内容平滑伸缩
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (fadeIn(motion.tween(220, delayMillis = 60)) +
                            slideInHorizontally(motion.tween(260, easing = FastOutSlowInEasing)) { it / 6 * direction }) togetherWith
                            (fadeOut(motion.tween(120)) +
                                slideOutHorizontally(motion.tween(260, easing = FastOutSlowInEasing)) { -it / 6 * direction }) using
                            SizeTransform(clip = true) { _, _ ->
                                motion.spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntSize.VisibilityThreshold)
                            }
                    },
                    label = "lyric_settings_tab"
                ) { tab ->
                  Column(modifier = Modifier.fillMaxWidth()) {
                    when (tab) {
                        0 -> {
                        LyricSliderSetting(
                            label = lyricsStrings.fontSizeLabel,
                            valueText = "${displayFontSize} sp",
                            value = displayFontSize,
                            onValueChange = onFontSizeChange,
                            valueRange = fontSizeRange
                        )

                        LyricSliderSetting(
                            label = lyricsStrings.lineSpacingLabel,
                            valueText = "${lineSpacing} dp",
                            value = lineSpacing,
                            onValueChange = onLineSpacingChange,
                            valueRange = 8f..48f,
                            startLabel = lyricsStrings.spacingNarrow,
                            endLabel = lyricsStrings.spacingWide
                        )

                        LyricSliderSetting(
                            label = lyricsStrings.translationSpacingLabel,
                            valueText = "${secondarySpacing} dp",
                            value = secondarySpacing,
                            onValueChange = onSecondarySpacingChange,
                            valueRange = 0f..24f,
                            startLabel = lyricsStrings.spacingNarrow,
                            endLabel = lyricsStrings.spacingWide
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // 歌词对齐方式分段选择器
                        Text(
                            text = lyricsStrings.alignLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                        val alignments = listOf(
                            "left" to lyricsStrings.alignLeft,
                            "center" to lyricsStrings.alignCenter,
                            "right" to lyricsStrings.alignRight
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            alignments.forEachIndexed { index, (key, label) ->
                                val isSelected = alignment == key
                                SegmentedButton(
                                    selected = isSelected,
                                    onClick = { onAlignmentChange(key) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = alignments.size),
                                    colors = segmentedColors,
                                    icon = {}
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // 歌词副文本分段选择器
                        Text(
                            text = lyricsStrings.secondaryTextLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                        val secondaryOptions = buildList {
                            add(LYRIC_SECONDARY_MODE_TRANSLATION to (lyricsStrings.secondaryTranslation to hasTranslation))
                            add(LYRIC_SECONDARY_MODE_ROMA to (lyricsStrings.secondaryRoma to hasRoma))
                            if (hasJyutping) {
                                add(LYRIC_SECONDARY_MODE_JYUTPING to (lyricsStrings.secondaryJyutping to true))
                            }
                            add(LYRIC_SECONDARY_MODE_NONE to (lyricsStrings.secondaryOriginalOnly to true))
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            secondaryOptions.forEachIndexed { index, (key, pair) ->
                                val (label, isAvailable) = pair
                                val isSelected = secondaryMode == key
                                SegmentedButton(
                                    selected = isSelected,
                                    onClick = { if (isAvailable) onSecondaryModeChange(key) },
                                    enabled = isAvailable,
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = secondaryOptions.size),
                                    colors = segmentedColors,
                                    icon = {}
                                ) {
                                    Text(
                                        text = if (isAvailable) label else lyricsStrings.unavailableSuffix(label),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = secondaryMode == LYRIC_SECONDARY_MODE_JYUTPING && hasJyutping,
                            enter = fadeIn(motion.tween(180)) + expandVertically(motion.tween(200, easing = PopupEnterEasing)),
                            exit = fadeOut(motion.tween(120)) + shrinkVertically(motion.tween(150))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                LyricCompactSwitchRow(
                                    title = lyricsStrings.jyutpingShowToneTitle,
                                    checked = jyutpingShowTone,
                                    onCheckedChange = onJyutpingShowToneChange
                                )
                                LyricCompactSwitchRow(
                                    title = lyricsStrings.jyutpingTailHighlightTitle,
                                    subtitle = lyricsStrings.jyutpingTailHighlightSubtitle,
                                    checked = jyutpingTailHighlight,
                                    onCheckedChange = onJyutpingTailHighlightChange
                                )
                            }
                        }
                        }
                        1 -> {
                            LyricCompactSwitchRow(
                                title = lyricsStrings.sourceNeteaseTitle,
                                subtitle = lyricsStrings.sourceNeteaseSubtitle,
                                checked = neteaseLyricsEnabled,
                                onCheckedChange = onNeteaseLyricsEnabledChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.sourceQqTitle,
                                subtitle = lyricsStrings.sourceQqSubtitle,
                                checked = qqLyricsEnabled,
                                onCheckedChange = onQqLyricsEnabledChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.sourceAmllTitle,
                                subtitle = lyricsStrings.sourceAmllSubtitle,
                                checked = amllLyricsEnabled,
                                onCheckedChange = onAmllLyricsEnabledChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.wordGlowTitle,
                                subtitle = lyricsStrings.wordGlowSubtitle,
                                checked = advancedKaraokeEffect,
                                onCheckedChange = onAdvancedKaraokeEffectChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.springLyricsTitle,
                                subtitle = lyricsStrings.springLyricsSubtitle,
                                checked = springScroll,
                                onCheckedChange = onSpringScrollChange
                            )
                        }
                        else -> {
                            LyricCompactSwitchRow(
                                title = lyricsStrings.autoHideTitle,
                                subtitle = lyricsStrings.autoHideSubtitle,
                                checked = autoHideControls,
                                onCheckedChange = onAutoHideControlsChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.firstLineCenterTitle,
                                subtitle = lyricsStrings.firstLineCenterSubtitle,
                                checked = centerFirstLine,
                                onCheckedChange = onCenterFirstLineChange
                            )

                            LyricCompactSwitchRow(
                                title = lyricsStrings.keepScreenOnTitle,
                                subtitle = lyricsStrings.keepScreenOnSubtitle,
                                checked = keepScreenOn,
                                onCheckedChange = onKeepScreenOnChange
                            )

                        }
                    }
                  }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 全屏歌词页的播放控制区（工具栏 + 进度条 + 五键播放控制）
// ────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenControls(
    isPlaying: Boolean,
    currentPositionProvider: () -> Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    playMode: PlayMode,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    secondaryMode: String,
    hasTranslation: Boolean,
    hasRoma: Boolean,
    hasJyutping: Boolean = false,
    jyutpingShowTone: Boolean = false,
    jyutpingTailHighlight: Boolean = false,
    onSelectSecondaryMode: (String) -> Unit,
    onJyutpingShowToneChange: (Boolean) -> Unit = {},
    onJyutpingTailHighlightChange: (Boolean) -> Unit = {},
    onMenuExpandedChange: (Boolean) -> Unit = {},
    playbackSpeed: Float = 1.0f,
    onSpeedClick: (() -> Unit)? = null,
    onShareLyrics: () -> Unit,
    onLyricsSettingsClick: () -> Unit,
    isPersonalFm: Boolean = false,
    onTrashFm: () -> Unit = {},
    playerButtonLayout: PlayerButtonLayoutConfig = PlayerButtonLayout.DEFAULT,
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    isIntelligencePreferred: Boolean = false,
    isHeartModeAvailable: Boolean = true,
    onToggleIntelligence: () -> Unit = {},
    sleepTimerActive: Boolean = false,
    onSleepTimerClick: () -> Unit = {},
    onDislikeNotSupported: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val motion = LocalUiMotion.current
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }
    val currentOnSeek by rememberUpdatedState(onSeek)

    val currentPosition = currentPositionProvider()
    val progress = if (duration > 0) {
        if (isSeeking) seekPosition else currentPosition.toFloat() / duration
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = MelodiaSpacing.lg)
            .padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
        ) {
            // 1. 顶部插入操作工具栏（翻译/罗马音/标准粤拼菜单切换、分享、歌词设置）
        FullScreenLyricsToolbar(
            secondaryMode = secondaryMode,
            hasTranslation = hasTranslation,
            hasRoma = hasRoma,
            hasJyutping = hasJyutping,
            jyutpingShowTone = jyutpingShowTone,
            jyutpingTailHighlight = jyutpingTailHighlight,
            onSelectSecondaryMode = onSelectSecondaryMode,
            onJyutpingShowToneChange = onJyutpingShowToneChange,
            onJyutpingTailHighlightChange = onJyutpingTailHighlightChange,
            onMenuExpandedChange = onMenuExpandedChange,
            playbackSpeed = playbackSpeed,
            onSpeedClick = onSpeedClick,
            onShareClick = onShareLyrics,
            onSettingsClick = onLyricsSettingsClick
        )

        Spacer(modifier = Modifier.height(MelodiaSpacing.xs))

        // 2. 进度条
        var trackWidthPx by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(duration) {
                    // 点按与拖动合成一套手势并消费全部事件，避免外层滚动中途接手
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (trackWidthPx <= 0f || duration <= 0L) return@awaitEachGesture
                        down.consume()
                        isSeeking = true
                        seekPosition = (down.position.x / trackWidthPx).coerceIn(0f, 1f)
                        var released = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    released = true
                                    break
                                }
                                if (change.positionChanged()) {
                                    seekPosition = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                    change.consume()
                                }
                            }
                        } finally {
                            isSeeking = false
                            if (released) currentOnSeek((seekPosition * duration).toLong())
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // 背景底轨
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(MelodiaColors.Overlay.copy(alpha = 0.2f))
            )
            // 播放高亮条
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(MelodiaColors.TextPrimary)
            )
            // 进度滑块 Thumb
            val thumbSize = if (isSeeking) 14.dp else 8.dp
            val thumbRadiusPx = with(density) { (thumbSize / 2).toPx() }
            val thumbOffsetPx = (progress.coerceIn(0f, 1f) * trackWidthPx - thumbRadiusPx)
                .coerceIn(0f, (trackWidthPx - thumbRadiusPx * 2).coerceAtLeast(0f))
            val thumbOffsetDp = with(density) { thumbOffsetPx.toDp() }
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetDp)
                    .size(thumbSize)
                    .background(MelodiaColors.TextPrimary, CircleShape)
            )
        }

        // 3. 当前播放时间与总时长（两端完全对齐进度条轨道与工具栏两端）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val displayPosition = if (isSeeking) (seekPosition * duration).toLong() else currentPosition
            Text(formatTime(displayPosition), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, style = melodiaNumberStyle())
            Text(formatTime(duration), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, style = melodiaNumberStyle())
        }

        Spacer(modifier = Modifier.height(MelodiaSpacing.sm))

        // 4. 底部播放控制五键（两端严格对齐）
        val resolvedButtons = remember(playerButtonLayout, isPersonalFm) {
            PlayerButtonLayout.resolveControlButtons(
                buttons = CONTROL_BUTTONS,
                config = playerButtonLayout,
                isPersonalFm = isPersonalFm,
                isPodcast = false
            )
        }
        val prevIdx = resolvedButtons.indexOf("previous")
        val nextIdx = resolvedButtons.indexOf("next")
        val leftKey = if (prevIdx > 0) resolvedButtons[0] else null
        val rightKey = if (nextIdx >= 0 && nextIdx < resolvedButtons.lastIndex) resolvedButtons[nextIdx + 1] else null

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = MelodiaSpacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leftKey != null) {
                PlayerSlotButton(
                    buttonKey = leftKey,
                    playMode = playMode,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    isPersonalFm = isPersonalFm,
                    onTrashFm = onTrashFm,
                    isLiked = isLiked,
                    onToggleLike = onToggleLike,
                    isHeartModeActive = isIntelligencePreferred,
                    isHeartModeAvailable = isHeartModeAvailable,
                    onToggleIntelligence = onToggleIntelligence,
                    onSeekBack = { onSeek((currentPositionProvider() - 15_000L).coerceAtLeast(0L)) },
                    onSeekForward = { onSeek((currentPositionProvider() + 15_000L).coerceAtMost(duration.coerceAtLeast(0L))) },
                    sleepTimerActive = sleepTimerActive,
                    onSleepTimerClick = onSleepTimerClick,
                    onDislikeNotSupported = onDislikeNotSupported,
                    iconSize = 26.dp,
                    activeTint = MaterialTheme.colorScheme.onSurface,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MelodiaIconButton(
                    onClick = onPlayPrevious,
                    enabled = !isPersonalFm,
                    style = MelodiaPress.Transport
                ) {
                    Icon(
                        imageVector = MelodiaIcons.SkipPrevious,
                        contentDescription = null,
                        tint = if (isPersonalFm) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(46.dp)
                    )
                }

                val playInteraction = remember { MutableInteractionSource() }
                val isPressed by playInteraction.collectIsPressedAsState()
                val buttonAlpha = remember { Animatable(1f) }
                var clickTrigger by remember { mutableIntStateOf(0) }

                LaunchedEffect(isPressed) {
                    if (isPressed) {
                        buttonAlpha.animateTo(0.70f, motion.tween(durationMillis = 80))
                    } else if (clickTrigger == 0) {
                        buttonAlpha.animateTo(1f, motion.tween(durationMillis = 200, easing = FastOutSlowInEasing))
                    }
                }

                LaunchedEffect(clickTrigger) {
                    if (clickTrigger > 0) {
                        buttonAlpha.snapTo(0.70f)
                        buttonAlpha.animateTo(1f, motion.tween(durationMillis = 220, easing = FastOutSlowInEasing))
                    }
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            alpha = buttonAlpha.value
                        }
                        .background(MelodiaColors.TextPrimary, CircleShape)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = {
                                clickTrigger++
                                onTogglePlay()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PlayPauseIcon(isPlaying, MelodiaColors.InverseText, size = 42.dp)
                }

                MelodiaIconButton(onClick = onPlayNext, style = MelodiaPress.Transport) {
                    Icon(
                        imageVector = MelodiaIcons.SkipNext,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            if (rightKey != null) {
                PlayerSlotButton(
                    buttonKey = rightKey,
                    playMode = playMode,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat,
                    isPersonalFm = isPersonalFm,
                    onTrashFm = onTrashFm,
                    isLiked = isLiked,
                    onToggleLike = onToggleLike,
                    isHeartModeActive = isIntelligencePreferred,
                    isHeartModeAvailable = isHeartModeAvailable,
                    onToggleIntelligence = onToggleIntelligence,
                    onSeekBack = { onSeek((currentPositionProvider() - 15_000L).coerceAtLeast(0L)) },
                    onSeekForward = { onSeek((currentPositionProvider() + 15_000L).coerceAtMost(duration.coerceAtLeast(0L))) },
                    sleepTimerActive = sleepTimerActive,
                    onSleepTimerClick = onSleepTimerClick,
                    onDislikeNotSupported = onDislikeNotSupported,
                    iconSize = 26.dp,
                    activeTint = MaterialTheme.colorScheme.onSurface,
                    inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }
        }
    }
}
}

