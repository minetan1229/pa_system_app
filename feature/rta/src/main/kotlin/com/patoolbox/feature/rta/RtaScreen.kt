package com.patoolbox.feature.rta

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patoolbox.core.designsystem.component.BigReadout
import com.patoolbox.core.designsystem.component.PaFilterChip
import com.patoolbox.core.designsystem.component.PaNotice
import com.patoolbox.core.designsystem.component.PaPanel
import com.patoolbox.core.designsystem.component.PaPill
import com.patoolbox.core.designsystem.component.PaTone
import com.patoolbox.core.designsystem.component.PaUnderlineTabs
import com.patoolbox.core.designsystem.component.content
import com.patoolbox.core.designsystem.theme.LocalPaDimens
import com.patoolbox.core.designsystem.theme.PaDimens
import com.patoolbox.core.dsp.BandResolution
import com.patoolbox.core.dsp.FeedbackSensitivity
import com.patoolbox.core.dsp.FeedbackTracker
import com.patoolbox.core.dsp.FrequencyWeighting
import com.patoolbox.core.model.ToolId
import com.patoolbox.core.reference.BandDictionary
import com.patoolbox.core.ui.component.CalibrationBadge
import com.patoolbox.core.ui.component.ChartLegend
import com.patoolbox.core.ui.component.FullscreenLandscapeEffect
import com.patoolbox.core.ui.component.KeepScreenOn
import com.patoolbox.core.ui.component.MicPermissionGate
import com.patoolbox.core.ui.component.PaToolScaffold
import com.patoolbox.core.ui.component.SpectrumChart
import com.patoolbox.core.ui.component.SpectrumMarker
import com.patoolbox.core.ui.component.SpectrumRange
import com.patoolbox.core.ui.component.formatHz
import com.patoolbox.core.ui.identityColor
import com.patoolbox.core.ui.R as CoreUiR

/**
 * RTA（帯域バー）とハウリング検出を1つにまとめた画面。
 *
 * 元は別画面だったが、どちらも「いまマイクで何が起きているか」を見る道具という点は
 * 同じなので、[PaUnderlineTabs] で見せ方を切り替える形に統合してある。
 * どちらから来ても計測は自動では始まらず、必ずこの画面のボタンを押してから始まる。
 *
 * @param initialMode どちらの道具として開かれたか（ホーム/道具一覧のどちらのカードから来たか）
 */
@Composable
fun RtaScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMode: RtaMode = RtaMode.BAND,
    viewModel: RtaViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.setMode(initialMode)
    }

    RtaScreen(
        uiState = uiState,
        onSelectMode = viewModel::setMode,
        onStart = viewModel::start,
        onStop = viewModel::stop,
        onResolution = viewModel::setResolution,
        onWeighting = viewModel::setWeighting,
        onAveraging = viewModel::setAveraging,
        onTogglePeakHold = viewModel::togglePeakHold,
        onPeakHoldDuration = viewModel::setPeakHoldDuration,
        onClearPeaks = viewModel::clearPeaks,
        onSetSensitivity = viewModel::setSensitivity,
        onSetFeedbackSort = viewModel::setFeedbackSort,
        onClearFeedbackHistory = viewModel::clearFeedbackHistory,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RtaScreen(
    uiState: RtaUiState,
    onSelectMode: (RtaMode) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onResolution: (BandResolution) -> Unit,
    onWeighting: (FrequencyWeighting) -> Unit,
    onAveraging: (RtaAveraging) -> Unit,
    onTogglePeakHold: () -> Unit,
    onPeakHoldDuration: (RtaPeakHoldDuration) -> Unit,
    onClearPeaks: () -> Unit,
    onSetSensitivity: (FeedbackSensitivity) -> Unit,
    onSetFeedbackSort: (FeedbackTracker.Sort) -> Unit,
    onClearFeedbackHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalPaDimens.current
    val tool = if (uiState.mode == RtaMode.FEEDBACK) ToolId.FEEDBACK_FINDER else ToolId.RTA

    PaToolScaffold(
        tool = tool,
        onBack = onBack,
        modifier = modifier,
        title = stringResource(
            if (uiState.mode == RtaMode.FEEDBACK) R.string.feedback_title else R.string.rta_title,
        ),
    ) { innerPadding ->
        MicPermissionGate(modifier = Modifier.padding(innerPadding)) {
            KeepScreenOn(enabled = uiState.isMeasuring)

            var fullscreenLandscape by rememberSaveable { mutableStateOf(false) }
            FullscreenLandscapeEffect(active = fullscreenLandscape && uiState.mode == RtaMode.BAND)

            if (fullscreenLandscape && uiState.mode == RtaMode.BAND) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    RtaChart(
                        bands = uiState.bands,
                        showPeaks = uiState.peakHold,
                        height = maxHeight,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = { fullscreenLandscape = false },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Text(stringResource(CoreUiR.string.landscape_fullscreen_exit))
                    }
                }
                return@MicPermissionGate
            }

            Column(modifier = Modifier.fillMaxSize()) {
                PaUnderlineTabs(
                    titles = listOf(
                        stringResource(R.string.rta_tab_band),
                        stringResource(R.string.rta_tab_feedback),
                    ),
                    selectedIndex = if (uiState.mode == RtaMode.BAND) 0 else 1,
                    onSelect = { index ->
                        onSelectMode(if (index == 0) RtaMode.BAND else RtaMode.FEEDBACK)
                    },
                    accent = tool.identityColor(),
                    modifier = Modifier.padding(horizontal = dimens.gutter),
                )

                if (uiState.mode == RtaMode.FEEDBACK && !uiState.proStatus.isPro) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(dimens.gutter),
                        verticalArrangement = Arrangement.spacedBy(dimens.spaceSm),
                    ) {
                        Text(
                            text = stringResource(R.string.feedback_pro),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.feedback_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (uiState.mode == RtaMode.BAND) {
                    BandContent(
                        uiState = uiState,
                        dimens = dimens,
                        onResolution = onResolution,
                        onWeighting = onWeighting,
                        onAveraging = onAveraging,
                        onTogglePeakHold = onTogglePeakHold,
                        onPeakHoldDuration = onPeakHoldDuration,
                        onEnterFullscreen = { fullscreenLandscape = true },
                    )
                } else {
                    FeedbackContent(
                        uiState = uiState,
                        onSetSensitivity = onSetSensitivity,
                        onSetSort = onSetFeedbackSort,
                    )
                }

                if (!(uiState.mode == RtaMode.FEEDBACK && !uiState.proStatus.isPro)) {
                    BottomButtons(
                        isMeasuring = uiState.isMeasuring,
                        onStart = onStart,
                        onStop = onStop,
                        onClear = if (uiState.mode == RtaMode.FEEDBACK) onClearFeedbackHistory else null,
                        clearEnabled = uiState.feedbackTracks.isNotEmpty(),
                    )
                }
            }
        }
    }
}

// ─── RTA（帯域バー） ──────────────────────────────────────────────────────────

@Composable
private fun ColumnScope.BandContent(
    uiState: RtaUiState,
    dimens: PaDimens,
    onResolution: (BandResolution) -> Unit,
    onWeighting: (FrequencyWeighting) -> Unit,
    onAveraging: (RtaAveraging) -> Unit,
    onTogglePeakHold: () -> Unit,
    onPeakHoldDuration: (RtaPeakHoldDuration) -> Unit,
    onEnterFullscreen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = dimens.gutter),
        verticalArrangement = Arrangement.spacedBy(dimens.gutterSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalibrationBadge(profile = uiState.calibration)
            Text(
                text = if (uiState.hasReading) {
                    stringResource(R.string.rta_total, "%.1f".format(uiState.totalDb))
                } else {
                    stringResource(R.string.rta_waiting)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        RtaChart(
            bands = uiState.bands,
            showPeaks = uiState.peakHold,
        )

        uiState.error?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Text(
            text = stringResource(R.string.rta_resolution),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BandResolution.entries.forEach { resolution ->
                val locked = resolution.requiresPro && !uiState.proStatus.isPro
                ToggleButton(
                    text = resolution.displayName,
                    selected = resolution == uiState.resolution,
                    enabled = !locked,
                    onClick = { onResolution(resolution) },
                    minTouch = dimens.minTouch,
                )
            }
        }
        if (!uiState.proStatus.isPro) {
            Text(
                text = stringResource(R.string.rta_pro_required),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = stringResource(R.string.rta_weighting),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrequencyWeighting.entries.forEach { weighting ->
                ToggleButton(
                    text = weighting.displayName,
                    selected = weighting == uiState.weighting,
                    onClick = { onWeighting(weighting) },
                    minTouch = dimens.minTouch,
                )
            }
        }

        Text(
            text = stringResource(R.string.rta_averaging),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RtaAveraging.entries.forEach { averaging ->
                ToggleButton(
                    text = stringResource(averaging.labelRes()),
                    selected = averaging == uiState.averaging,
                    onClick = { onAveraging(averaging) },
                    minTouch = dimens.minTouch,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.rta_peak_hold),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = uiState.peakHold,
                onCheckedChange = { onTogglePeakHold() },
            )
        }
        // 保持時間は「保持している間だけ」意味を持つので、切ってあるときは隠す
        if (uiState.peakHold) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RtaPeakHoldDuration.entries.forEach { duration ->
                    ToggleButton(
                        text = stringResource(duration.labelRes()),
                        selected = duration == uiState.peakHoldDuration,
                        onClick = { onPeakHoldDuration(duration) },
                        minTouch = dimens.minTouch,
                    )
                }
            }
        }

        // 卓の脇に立てかけて図だけ見る使い方を想定した、横画面の全画面表示
        OutlinedButton(
            onClick = onEnterFullscreen,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dimens.minTouch)
                .padding(bottom = dimens.gutterSmall),
        ) {
            Text(stringResource(CoreUiR.string.landscape_fullscreen_enter))
        }
    }
}

@Composable
private fun ToggleButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    minTouch: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = minTouch),
        ) { Text(text) }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = minTouch),
        ) { Text(text) }
    }
}

private fun RtaAveraging.labelRes(): Int = when (this) {
    RtaAveraging.FAST -> R.string.rta_avg_fast
    RtaAveraging.NORMAL -> R.string.rta_avg_normal
    RtaAveraging.SLOW -> R.string.rta_avg_slow
}

private fun RtaPeakHoldDuration.labelRes(): Int = when (this) {
    RtaPeakHoldDuration.SHORT -> R.string.rta_peak_hold_short
    RtaPeakHoldDuration.LONG -> R.string.rta_peak_hold_long
}

// ─── ハウリング検出 ────────────────────────────────────────────────────────────

/**
 * 画面を3段に分けている。
 * 　上＝いちばん長く鳴っている1本（本番中はここしか見ない）
 * 　中＝スペクトラム図。いま鳴っている場所に印を立て、止まったものは点線で残す
 * 　下＝履歴の一覧。累計時間・最長連続・回数で「居座っているもの」を選ぶ
 *
 * 一覧を「いま鳴っている順」ではなく **累計時間順** を既定にしているのがこの画面の要点。
 * 現場で潰したいのは一瞬の派手な発振ではなく、鳴り続けて本番を壊す方だから。
 */
@Composable
private fun ColumnScope.FeedbackContent(
    uiState: RtaUiState,
    onSetSensitivity: (FeedbackSensitivity) -> Unit,
    onSetSort: (FeedbackTracker.Sort) -> Unit,
) {
    val dimens = LocalPaDimens.current

    LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(horizontal = dimens.gutter),
        verticalArrangement = Arrangement.spacedBy(dimens.spaceSm),
    ) {
        item(key = "readout") { FeedbackWorstReadout(uiState) }
        item(key = "chart") { FeedbackChart(uiState) }
        item(key = "sensitivity") { SensitivityRow(uiState, onSetSensitivity) }
        item(key = "sort") { FeedbackSortRow(uiState, onSetSort) }

        if (uiState.feedbackTracks.isEmpty()) {
            item(key = "empty") { FeedbackEmptyNotice(uiState) }
        }

        items(uiState.feedbackTracks, key = { it.frequencyHz.toInt() }) { track ->
            TrackPanel(track = track, elapsedMs = uiState.feedbackElapsedMs)
        }

        item(key = "note") {
            PaNotice(
                title = stringResource(R.string.feedback_note_title),
                body = stringResource(R.string.feedback_note),
                tone = PaTone.WARNING,
                modifier = Modifier.padding(top = dimens.spaceSm),
            )
        }
    }
}

/**
 * いちばん潰すべき1本。
 *
 * 出すのは周波数だけでなく **累計で何秒鳴ったか** まで。
 * 「630Hz」だけでは、それが本番を壊しているのか一瞬の芽なのか判断できない。
 */
@Composable
private fun FeedbackWorstReadout(state: RtaUiState) {
    val dimens = LocalPaDimens.current
    val worst = state.worstFeedback

    BigReadout(
        value = worst?.let { "%.0f".format(it.frequencyHz) } ?: "----",
        unit = if (worst != null) "Hz" else null,
        label = worst?.let { "${it.noteName} / ${it.bandLabel} Hz 帯" },
        caption = when {
            worst == null && !state.isMeasuring -> stringResource(R.string.feedback_waiting)
            worst == null -> stringResource(R.string.feedback_none)
            else -> stringResource(
                R.string.feedback_worst_caption,
                formatDuration(worst.totalRingingMs),
                worst.episodes,
                formatDuration(worst.longestRunMs),
            )
        },
        valueColor = when {
            worst == null -> MaterialTheme.colorScheme.onSurfaceVariant
            worst.isActive -> MaterialTheme.colorScheme.error
            // 止まっているものは色を落とす。いま鳴っているかは一目で分かる必要がある
            else -> MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier.padding(vertical = dimens.spaceSm),
    )

    state.error?.let { error ->
        Text(
            text = error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * スペクトラム図。
 *
 * ハウリングは「周りより突出した1本の細い山」なので、
 * ならしを掛けずに出し、検出した位置に印を立てる。
 * ピーク保持の線を常に出しているのは、
 * その線の凸凹がそのまま「この会場で溜まりやすい帯域」になるため。
 */
@Composable
private fun FeedbackChart(state: RtaUiState) {
    val dimens = LocalPaDimens.current

    val markers = state.feedbackTracks
        // 印は多くても6本。それ以上は図が線だらけになって波形が読めない
        .sortedByDescending { it.totalRingingMs }
        .take(MAX_MARKERS)
        .map { track ->
            SpectrumMarker(
                frequencyHz = track.frequencyHz,
                label = formatHz(track.frequencyHz),
                active = track.isActive,
                // 長く鳴っているものほど太い線にする
                weight = (track.totalRingingMs / MARKER_FULL_WEIGHT_MS.toFloat()).coerceIn(0f, 1f),
            )
        }

    Column(verticalArrangement = Arrangement.spacedBy(dimens.spaceXs)) {
        SpectrumChart(
            columnsDb = state.feedbackColumnsDb,
            frequencies = state.feedbackFrequencies,
            range = SpectrumRange.auto(state.feedbackColumnsDb, SPAN_DB),
            peakHoldDb = state.feedbackPeakHoldDb,
            markers = markers,
            height = CHART_HEIGHT,
        )
        ChartLegend(
            entries = listOf(
                stringResource(R.string.feedback_legend_now) to MaterialTheme.colorScheme.error,
                stringResource(R.string.feedback_legend_past) to
                    MaterialTheme.colorScheme.onSurfaceVariant,
                stringResource(R.string.feedback_legend_peak) to
                    MaterialTheme.colorScheme.tertiary,
            ),
        )
    }
}

/** 感度。測定中に触るのはこれだけなので、単独の行にしてある */
@Composable
private fun SensitivityRow(state: RtaUiState, onSetSensitivity: (FeedbackSensitivity) -> Unit) {
    val dimens = LocalPaDimens.current

    Column(verticalArrangement = Arrangement.spacedBy(dimens.spaceXs)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
        ) {
            Text(
                text = stringResource(R.string.feedback_sensitivity),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = dimens.spaceSm),
            )
            FeedbackSensitivity.entries.forEach { entry ->
                PaFilterChip(
                    text = entry.label,
                    selected = state.sensitivity == entry,
                    onClick = { onSetSensitivity(entry) },
                    accent = ToolId.FEEDBACK_FINDER.identityColor(),
                )
            }
        }
        Text(
            text = state.sensitivity.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm)) {
            PaPill(
                text = stringResource(
                    R.string.feedback_elapsed,
                    formatDuration(state.feedbackElapsedMs),
                ),
                tone = PaTone.NEUTRAL,
            )
            PaPill(
                text = stringResource(R.string.feedback_track_count, state.establishedFeedbackCount),
                tone = if (state.establishedFeedbackCount > 0) PaTone.DANGER else PaTone.NEUTRAL,
            )
            if (state.activeFeedbackTracks.isNotEmpty()) {
                PaPill(
                    text = stringResource(
                        R.string.feedback_active_count,
                        state.activeFeedbackTracks.size,
                    ),
                    tone = PaTone.DANGER,
                )
            }
        }
    }
}

/** 並べ替え。既定は「長い順」 */
@Composable
private fun FeedbackSortRow(state: RtaUiState, onSetSort: (FeedbackTracker.Sort) -> Unit) {
    val dimens = LocalPaDimens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
    ) {
        Text(
            text = stringResource(R.string.feedback_sort),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = dimens.spaceSm),
        )
        FeedbackTracker.Sort.entries.forEach { sort ->
            PaFilterChip(
                text = sort.label,
                selected = state.feedbackSort == sort,
                onClick = { onSetSort(sort) },
                accent = ToolId.FEEDBACK_FINDER.identityColor(),
            )
        }
    }
}

@Composable
private fun FeedbackEmptyNotice(state: RtaUiState) {
    PaNotice(
        title = stringResource(
            if (state.isMeasuring) R.string.feedback_none else R.string.feedback_waiting,
        ),
        body = stringResource(R.string.feedback_empty_body),
        tone = PaTone.INFO,
    )
}

/**
 * 履歴1本。
 *
 * 数字を4つ（累計・最長連続・回数・突出量）並べるのは多いが、
 * この4つが揃わないと「定在波なのか、演者が動いただけなのか」を切り分けられない。
 * 累計時間だけは棒でも出す。並べたときに桁を読み比べなくて済むようにするため。
 */
@Composable
private fun TrackPanel(track: FeedbackTracker.Track, elapsedMs: Long) {
    val dimens = LocalPaDimens.current
    val tone = if (track.isActive) PaTone.DANGER else PaTone.NEUTRAL
    val band = BandDictionary.at(track.frequencyHz)

    PaPanel(
        title = stringResource(
            R.string.feedback_track_title,
            "%.0f".format(track.frequencyHz),
            track.noteName,
        ),
        subtitle = band?.let { "${it.label}：${it.oneLiner}" }
            ?: stringResource(R.string.feedback_band, track.bandLabel),
        rail = tone.content(),
        trailing = {
            PaPill(
                text = stringResource(
                    if (track.isActive) R.string.feedback_state_now else R.string.feedback_state_past,
                ),
                tone = tone,
            )
        },
    ) {
        RingingBar(
            totalMs = track.totalRingingMs,
            elapsedMs = elapsedMs,
            accent = tone.content(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(dimens.spaceMd)) {
            StatColumn(
                label = stringResource(R.string.feedback_stat_total),
                value = formatDuration(track.totalRingingMs),
            )
            StatColumn(
                label = stringResource(R.string.feedback_stat_longest),
                value = formatDuration(track.longestRunMs),
            )
            StatColumn(
                label = stringResource(R.string.feedback_stat_episodes),
                value = stringResource(R.string.feedback_stat_times, track.episodes),
            )
            StatColumn(
                label = stringResource(R.string.feedback_stat_prominence),
                value = "%.0f dB".format(track.peakProminenceDb),
            )
        }

        Text(
            text = when {
                track.isSustained -> stringResource(R.string.feedback_verdict_sustained)
                track.isDrifting -> stringResource(
                    R.string.feedback_verdict_drifting,
                    "%.0f".format(track.lowestHz),
                    "%.0f".format(track.highestHz),
                )

                track.episodes >= REPEATING_EPISODES -> stringResource(
                    R.string.feedback_verdict_repeating,
                )

                else -> stringResource(R.string.feedback_verdict_short)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = band?.feedbackNote ?: stringResource(R.string.feedback_action),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 鳴っていた時間の棒。
 *
 * 分母は記録開始からの経過時間。「20分のうち4分」が一目で分かる。
 * 数字も必ず添える（棒だけでは卓に入れる判断ができない）。
 */
@Composable
private fun RingingBar(totalMs: Long, elapsedMs: Long, accent: androidx.compose.ui.graphics.Color) {
    val dimens = LocalPaDimens.current
    val ratio = if (elapsedMs > 0) (totalMs.toFloat() / elapsedMs).coerceIn(0f, 1f) else 0f

    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(BAR_HEIGHT)
                .clip(RoundedCornerShape(dimens.cornerSmall))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(BAR_HEIGHT)
                    .clip(RoundedCornerShape(dimens.cornerSmall))
                    .background(accent),
            )
        }
        Text(
            text = "%.0f%%".format(ratio * 100),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(PERCENT_COLUMN_WIDTH),
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 時間の表示。
 *
 * 秒だけで出すと「184秒」のような読みにくい数字になり、
 * ミリ秒まで出すと本番中に読めない。1分を境に単位を変える。
 */
internal fun formatDuration(ms: Long): String = when {
    ms < 1_000 -> "%d ms".format(ms)
    ms < 60_000 -> "%.1f 秒".format(ms / 1000.0)
    else -> "%d分%02d秒".format(ms / 60_000, (ms % 60_000) / 1000)
}

// ─── 共通の開始/停止ボタン ─────────────────────────────────────────────────────

@Composable
private fun BottomButtons(
    isMeasuring: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: (() -> Unit)?,
    clearEnabled: Boolean,
) {
    val dimens = LocalPaDimens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(dimens.gutter),
        horizontalArrangement = Arrangement.spacedBy(dimens.spaceSm),
    ) {
        Button(
            onClick = if (isMeasuring) onStop else onStart,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = dimens.minTouch),
        ) {
            Text(
                stringResource(
                    if (isMeasuring) CoreUiR.string.measure_stop else CoreUiR.string.measure_start,
                ),
            )
        }
        if (onClear != null) {
            OutlinedButton(
                onClick = onClear,
                enabled = clearEnabled,
                modifier = Modifier.heightIn(min = dimens.minTouch),
            ) {
                Text(stringResource(R.string.feedback_clear))
            }
        }
    }
}

/** 図の縦軸の幅。ハウリングの山は暗騒音から 30dB 以上立つので広めに取る */
private const val SPAN_DB = 70.0

/** 印を立てる本数の上限 */
private const val MAX_MARKERS = 6

/** この時間まで鳴っていたら印の線を最大の太さにする */
private const val MARKER_FULL_WEIGHT_MS = 10_000L

/** 何回に分けて鳴ったら「繰り返している」と言うか */
private const val REPEATING_EPISODES = 3

private val CHART_HEIGHT = 220.dp
private val BAR_HEIGHT = 8.dp
private val PERCENT_COLUMN_WIDTH = 44.dp
