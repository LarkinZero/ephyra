package dev.jdtech.jellyfin.presentation.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.jdtech.jellyfin.core.R as CoreR
import dev.jdtech.jellyfin.core.presentation.ephyra.EphyraMotion
import dev.jdtech.jellyfin.player.local.R
import dev.jdtech.jellyfin.player.local.domain.NowPlaying
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** A choice the player options sheet lists, and whether it is the one playing. */
data class PlayerOption(val label: String, val selected: Boolean)

/**
 * One foldable part of the options sheet. Its header always shows [summary], the choice that plays
 * today, so the sheet reads at a glance with every part folded.
 */
sealed interface PlayerOptionSection {
    val title: String
    val summary: String
}

/**
 * A part listing [options] one under the other, with an optional action row below them (a way into
 * another screen, such as subtitle sync). [onOptionClick] gets the position in [options].
 */
data class PlayerOptionChoices(
    override val title: String,
    override val summary: String,
    val options: List<PlayerOption>,
    val onOptionClick: (Int) -> Unit,
    val action: String? = null,
    val onActionClick: (() -> Unit)? = null,
) : PlayerOptionSection

/**
 * A part for a ladder of a few evenly spaced values, shown as a segmented slider: [labels] names
 * each stop, [selectedIndex] the one playing. [onIndexSelected] gets a stop's position.
 */
data class PlayerOptionSlider(
    override val title: String,
    override val summary: String,
    val labels: List<String>,
    val selectedIndex: Int,
    val onIndexSelected: (Int) -> Unit,
) : PlayerOptionSection

/**
 * CE: the player's options in a side sheet over the right of the window, as the episode sheet (R10,
 * design §9) does it: video quality, playback speed, audio track and subtitle track in one place
 * instead of one dialog each. Each part folds away under a header that names the playing choice, so
 * the sheet stays short; [PlayerOptionSlider] parts open as a segmented slider instead of a list. A
 * tap anywhere outside the sheet calls [onDismiss]; [onClosed] runs once the sheet has gone, so the
 * host can hide its view.
 *
 * Stateless apart from which part is unfolded: the host passes what each part lists, with the
 * playing choice marked, and hears the picks by position.
 */
@Composable
fun PlayerOptionsSheet(
    visibleState: MutableTransitionState<Boolean>,
    title: String,
    nowPlaying: () -> NowPlaying?,
    sections: List<PlayerOptionSection>,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val currentOnClosed by rememberUpdatedState(onClosed)
    LaunchedEffect(visibleState) {
        snapshotFlow { visibleState.isIdle && !visibleState.currentState }
            .collect { closed -> if (closed) currentOnClosed() }
    }

    // One part open at a time, so the sheet never grows past the window; each opening starts
    // folded.
    var unfolded by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(visibleState.targetState) { if (!visibleState.targetState) unfolded = null }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sheetWidth = (maxWidth * 0.3f).coerceIn(320.dp, 420.dp)

        if (visibleState.targetState) {
            Box(
                modifier =
                    Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
        }

        AnimatedVisibility(
            visibleState = visibleState,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter =
                slideInHorizontally(
                    tween(EphyraMotion.DURATION_MEDIUM, easing = EphyraMotion.EasingEnter)
                ) {
                    it
                },
            exit = fadeOut(tween(EphyraMotion.DURATION_SHORT, easing = EphyraMotion.EasingExit)),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                modifier = Modifier.width(sheetWidth).fillMaxHeight(),
            ) {
                OptionsSheetContent(
                    title = title,
                    nowPlaying = nowPlaying,
                    sections = sections,
                    unfolded = unfolded,
                    onUnfold = { title -> unfolded = if (unfolded == title) null else title },
                )
            }
        }
    }
}

@Composable
private fun OptionsSheetContent(
    title: String,
    nowPlaying: () -> NowPlaying?,
    sections: List<PlayerOptionSection>,
    unfolded: String?,
    onUnfold: (String) -> Unit,
) {
    val firstHeader = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstHeader.requestFocus() }
    val context = LocalContext.current
    val words =
        remember(context) {
            object : NowPlaying.Words {
                override val original: String
                    get() = context.getString(R.string.ce_now_playing_original)

                override val converted: String
                    get() = context.getString(R.string.ce_now_playing_converted)

                override val download: String
                    get() = context.getString(R.string.ce_now_playing_download)

                override fun upTo(bitrate: String) =
                    context.getString(R.string.ce_now_playing_up_to, bitrate)
            }
        }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // The decoded size can arrive after the picker opens, and playback can advance to another item.
    val playing by
        produceState(nowPlaying(), lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    value = nowPlaying()
                    delay(1_000L)
                }
            }
        }

    Column(
        modifier =
            Modifier.fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.displayCutout.only(
                        WindowInsetsSides.End + WindowInsetsSides.Vertical
                    )
                )
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier.fillMaxWidth()
                    .padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        )
        playing?.text(words)?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 8.dp, end = 8.dp, bottom = 16.dp)
        ) {
            sections.forEachIndexed { index, section ->
                val open = unfolded == section.title
                SectionHeader(
                    modifier = if (index == 0) Modifier.focusRequester(firstHeader) else Modifier,
                    title = section.title,
                    summary = section.summary,
                    expanded = open,
                    onClick = { onUnfold(section.title) },
                )
                AnimatedVisibility(
                    visible = open,
                    enter =
                        expandVertically(
                            tween(EphyraMotion.DURATION_SHORT, easing = EphyraMotion.EasingEnter)
                        ) + fadeIn(tween(EphyraMotion.DURATION_SHORT)),
                    exit =
                        shrinkVertically(
                            tween(EphyraMotion.DURATION_SHORT, easing = EphyraMotion.EasingExit)
                        ) + fadeOut(tween(EphyraMotion.DURATION_SHORT)),
                ) {
                    when (section) {
                        is PlayerOptionChoices -> ChoicesBody(section)
                        is PlayerOptionSlider -> SliderBody(section)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(
    modifier: Modifier,
    title: String,
    summary: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val rotation by
        animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            animationSpec =
                tween(EphyraMotion.DURATION_SHORT, easing = EphyraMotion.EasingStandard),
            label = "section-chevron",
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(CoreR.drawable.ic_chevron_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp).rotate(rotation),
        )
    }
}

@Composable
private fun ChoicesBody(section: PlayerOptionChoices) {
    Column {
        section.options.forEachIndexed { index, option ->
            OptionRow(
                label = option.label,
                selected = option.selected,
                onClick = { section.onOptionClick(index) },
            )
        }
        section.action?.let { action ->
            ActionRow(label = action, onClick = { section.onActionClick?.invoke() })
        }
    }
}

@Composable
private fun SliderBody(section: PlayerOptionSlider) {
    val lastIndex = section.labels.size - 1
    if (lastIndex <= 0) return
    // Follows the finger while dragging and snaps to the stop nearest it; the pick is committed
    // once the finger is lifted, so a speed change does not run through every rung on the way.
    var dragged by
        remember(section.selectedIndex) { mutableFloatStateOf(section.selectedIndex.toFloat()) }
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        Text(
            text = section.labels[dragged.roundToInt().coerceIn(0, lastIndex)],
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Slider(
            value = dragged,
            onValueChange = { dragged = it },
            valueRange = 0f..lastIndex.toFloat(),
            // One tick per stop between the ends: the ladder is segmented, not continuous.
            steps = (lastIndex - 1).coerceAtLeast(0),
            onValueChangeFinished = {
                val index = dragged.roundToInt().coerceIn(0, lastIndex)
                dragged = index.toFloat()
                section.onIndexSelected(index)
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = section.labels.first(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = section.labels.last(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Spacer(modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ActionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(start = 24.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(CoreR.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
