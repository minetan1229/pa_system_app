package com.patoolbox.feature.rta

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patoolbox.core.audio.AudioCaptureEngine
import com.patoolbox.core.audio.AudioInputDevice
import com.patoolbox.core.billing.ProGate
import com.patoolbox.core.data.CalibrationRepository
import com.patoolbox.core.dsp.BandAnalyzer
import com.patoolbox.core.dsp.BandResolution
import com.patoolbox.core.dsp.FeedbackDetector
import com.patoolbox.core.dsp.FeedbackSensitivity
import com.patoolbox.core.dsp.FeedbackTracker
import com.patoolbox.core.dsp.FrameAccumulator
import com.patoolbox.core.dsp.FrequencyWeighting
import com.patoolbox.core.dsp.OctaveBands
import com.patoolbox.core.dsp.OctaveSmoothing
import com.patoolbox.core.dsp.SpectrumAnalyzer
import com.patoolbox.core.dsp.SpectrumPipeline
import com.patoolbox.core.dsp.WeightingFilter
import com.patoolbox.core.dsp.energySumDb
import com.patoolbox.core.dsp.powerToDb
import com.patoolbox.core.model.AudioInputType
import com.patoolbox.core.model.CalibrationProfile
import com.patoolbox.core.model.ProStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * この画面が扱う2つの見せ方。
 *
 * どちらも同じマイク入力を解析するが、目的が違う——[BAND] は全体のバランスを
 * 帯域ごとに見る、[FEEDBACK] は1本の突出した山（ハウリング）を追う。
 * 見せ方が違うのでチャートも別だが、道具としては「いまマイクで何が起きているか」を
 * 見るという同じ役割なので、1画面・1つの計測ボタンにまとめてある。
 */
enum class RtaMode {
    BAND,
    FEEDBACK,
}

/** 平均化の強さ。現場では「速い」で追い、詰めるときは「遅い」で見る。 */
enum class RtaAveraging(val coefficient: Double) {
    FAST(0.5),
    NORMAL(0.2),
    SLOW(0.07),
}

/**
 * ピークホールドの保持秒数。
 *
 * 無期限（ずっと最大値のまま）にしないのは、リハと本番の間に空くと
 * 数十分前の一発が残ったままになり、いまの音量と見分けが付かなくなるため。
 * 短すぎると目で追えないので、下限は5秒にしてある。
 */
enum class RtaPeakHoldDuration(val seconds: Double) {
    SHORT(5.0),
    LONG(10.0),
}

data class RtaBand(
    val label: String,
    val levelDb: Double,
    val peakDb: Double,
)

data class RtaUiState(
    val mode: RtaMode = RtaMode.BAND,
    val isMeasuring: Boolean = false,

    // --- RTA（帯域バー） ---
    val hasReading: Boolean = false,
    val bands: List<RtaBand> = emptyList(),
    val totalDb: Double = 0.0,
    val resolution: BandResolution = BandResolution.THIRD,
    val weighting: FrequencyWeighting = FrequencyWeighting.Z,
    val averaging: RtaAveraging = RtaAveraging.NORMAL,
    val peakHold: Boolean = true,
    val peakHoldDuration: RtaPeakHoldDuration = RtaPeakHoldDuration.LONG,
    val calibration: CalibrationProfile = CalibrationProfile.uncalibrated(
        AudioInputDevice.BUILTIN_KEY,
        AudioInputType.BUILTIN_MIC,
    ),

    // --- ハウリング検出 ---
    /** 更新のたびに増える。配列の中身が同じでも描き直したいので入れている */
    val feedbackFrame: Long = 0,
    /** いまこの瞬間に発振している成分 */
    val feedbackCandidates: List<FeedbackDetector.Candidate> = emptyList(),
    /** 記録開始からの履歴。[feedbackSort] の順に並んでいる */
    val feedbackTracks: List<FeedbackTracker.Track> = emptyList(),
    val feedbackColumnsDb: FloatArray = FloatArray(0),
    val feedbackPeakHoldDb: FloatArray = FloatArray(0),
    val feedbackFrequencies: DoubleArray = DoubleArray(0),
    val feedbackElapsedMs: Long = 0,
    val feedbackSort: FeedbackTracker.Sort = FeedbackTracker.Sort.TOTAL_TIME,
    val sensitivity: FeedbackSensitivity = FeedbackSensitivity.NORMAL,

    val proStatus: ProStatus = ProStatus.Free,
    val error: String? = null,
) {
    /** いま鳴っているもの。図の印と大表示に使う */
    val activeFeedbackTracks: List<FeedbackTracker.Track> get() = feedbackTracks.filter { it.isActive }

    /**
     * いちばん潰すべきハウリング1本。
     *
     * 「いま出ている中で一番大きいもの」ではなく **累計で一番長く鳴っているもの** を出す。
     * 一瞬の派手な発振より、鳴り続けている方が本番を壊す。
     */
    val worstFeedback: FeedbackTracker.Track?
        get() = feedbackTracks.maxWithOrNull(
            compareBy<FeedbackTracker.Track> { it.totalRingingMs }.thenBy { it.longestRunMs },
        )

    /** 累計で1秒以上鳴ったものの数。「何本相手にしているか」の目安 */
    val establishedFeedbackCount: Int
        get() = feedbackTracks.count { it.totalRingingMs >= ESTABLISHED_MS }

    private companion object {
        const val ESTABLISHED_MS = 1_000L
    }
}

/**
 * リアルタイムアナライザ + ハウリング検出。
 *
 * 元は別画面・別 ViewModel だったものを1つにまとめてある。どちらも
 * [AudioCaptureEngine] のセッションを1つしか使わないので、[RtaMode] を切り替える際は
 * 必ず一度止めてから作り直す（両方のパイプラインを同時に走らせない）。
 * モードを切り替えただけでは再開しない——計測の開始は必ず画面のボタンを押した結果にする。
 *
 * RTA（[RtaMode.BAND]）は録音ブロック（1024）を [FrameAccumulator] で FFT フレーム
 * （8192、50%オーバーラップ）に組み直して解析する。48kHz では約85msごと（毎秒約12回）の更新になる。
 * 重み付けフィルタは状態を持つので、フレーム単位ではなく入力ブロックの流れに対して連続して掛ける。
 *
 * ハウリング検出（[RtaMode.FEEDBACK]）は [SpectrumPipeline] + [FeedbackDetector] で
 * 「いま鳴っている成分」を検出し、[FeedbackTracker] で時間方向に束ねて
 * 累計時間・回数で並べ替えられるようにしている。
 */
@HiltViewModel
class RtaViewModel @Inject constructor(
    private val captureEngine: AudioCaptureEngine,
    private val calibrationRepository: CalibrationRepository,
    proGate: ProGate,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RtaUiState())
    val uiState: StateFlow<RtaUiState> = _uiState.asStateFlow()

    private val sampleRate = AudioCaptureEngine.DEFAULT_SAMPLE_RATE

    // --- RTA ---
    private val analyzer = SpectrumAnalyzer(sampleRate, fftSize = FFT_SIZE)
    private var accumulator = FrameAccumulator(FFT_SIZE, hopSize = FFT_SIZE / 2)
    private var bandAnalyzer = createBandAnalyzer(BandResolution.THIRD)
    private var filter = WeightingFilter.create(FrequencyWeighting.Z, sampleRate)
    private var smoothedPowers = DoubleArray(bandAnalyzer.bands.size)
    private var peakPowers = DoubleArray(bandAnalyzer.bands.size)
    /** 各帯域のピークを更新した時刻（[elapsedSeconds] 基準） */
    private var peakSetAtSeconds = DoubleArray(bandAnalyzer.bands.size)
    private var elapsedSeconds = 0.0
    private var framePowers = DoubleArray(bandAnalyzer.bands.size)
    private var weighted = FloatArray(AudioCaptureEngine.DEFAULT_BLOCK_SIZE)
    private var hasFrame = false

    // --- ハウリング検出 ---
    private var feedbackDetector = createFeedbackDetector(FeedbackSensitivity.NORMAL)
    private val feedbackPipeline = SpectrumPipeline(sampleRate, fftSize = FFT_SIZE)

    /** 履歴は測定を止めても消さない。リハで拾った周波数を本番前に見返す、という使い方をする */
    private val feedbackTracker = FeedbackTracker()
    private var feedbackFrameCounter = 0L

    init {
        viewModelScope.launch {
            proGate.proStatus.collect { status ->
                _uiState.update { it.copy(proStatus = status) }
            }
        }
        // 測定前でも軸だけは描いておく。何をする画面か図で分かる方がよい
        _uiState.update { it.copy(feedbackFrequencies = feedbackPipeline.frequencies) }
    }

    /**
     * 見せ方を切り替える。
     *
     * 計測中だった場合は一度止める。両方のパイプラインを同時に走らせないためと、
     * モードを変えたら明示的にもう一度ボタンを押してもらうため（自動では再開しない）。
     */
    fun setMode(mode: RtaMode) {
        if (_uiState.value.mode == mode) return
        if (_uiState.value.isMeasuring) stop()
        _uiState.update { it.copy(mode = mode, error = null) }
    }

    fun start() {
        val state = _uiState.value
        if (state.isMeasuring) return
        if (state.mode == RtaMode.FEEDBACK && !state.proStatus.isPro) return
        if (!captureEngine.hasPermission()) {
            _uiState.update { it.copy(error = "マイクの許可がありません") }
            return
        }

        runCatching {
            when (state.mode) {
                RtaMode.BAND -> {
                    rebuildBand(state.resolution, state.weighting)
                    captureEngine.start { buffer, length -> onBandBlock(buffer, length) }
                }

                RtaMode.FEEDBACK -> {
                    feedbackDetector.reset()
                    feedbackPipeline.reset()
                    captureEngine.start { buffer, length ->
                        feedbackPipeline.accumulator.add(buffer, length) { frame ->
                            onFeedbackFrame(frame)
                        }
                    }
                }
            }
        }.onSuccess { session ->
            _uiState.update { it.copy(isMeasuring = true, error = null) }
            observeCalibration(session.calibrationKey, session.inputType)
        }.onFailure { throwable ->
            _uiState.update { it.copy(isMeasuring = false, error = throwable.message) }
        }
    }

    fun stop() {
        captureEngine.stop()
        when (_uiState.value.mode) {
            RtaMode.BAND -> _uiState.update { it.copy(isMeasuring = false) }

            RtaMode.FEEDBACK -> {
                // 履歴と図は残す。止めた瞬間に画面が空になると、何を見ていたか分からなくなる。
                // ただし一覧は取り直す。最後のフレームの「発振中」が残ったままだと、
                // 止めた後もまだ鳴っているように見える。
                // 途切れの許容時間ぶん先の時刻で締めると、連続時間が確定し、
                // 全部が「停止」として並ぶ（空の更新なので累計時間は増えない）
                val closedAt = now() + feedbackTracker.gapToleranceMs + 1
                feedbackTracker.update(emptyList(), closedAt)
                _uiState.update { current ->
                    current.copy(
                        isMeasuring = false,
                        feedbackCandidates = emptyList(),
                        feedbackTracks = feedbackTracker.snapshot(
                            closedAt,
                            current.feedbackSort,
                            MIN_FEEDBACK_TOTAL_MS,
                        ),
                    )
                }
            }
        }
    }

    // --- RTA 側の設定 ---

    fun setResolution(resolution: BandResolution) {
        if (resolution.requiresPro && !_uiState.value.proStatus.isPro) return
        if (_uiState.value.resolution == resolution) return

        val wasMeasuring = _uiState.value.isMeasuring
        stop()
        _uiState.update { it.copy(resolution = resolution, hasReading = false, bands = emptyList()) }
        if (wasMeasuring) start()
    }

    fun setWeighting(weighting: FrequencyWeighting) {
        if (_uiState.value.weighting == weighting) return
        val wasMeasuring = _uiState.value.isMeasuring
        stop()
        _uiState.update { it.copy(weighting = weighting, hasReading = false) }
        if (wasMeasuring) start()
    }

    fun setAveraging(averaging: RtaAveraging) {
        _uiState.update { it.copy(averaging = averaging) }
    }

    fun togglePeakHold() {
        val enabled = !_uiState.value.peakHold
        if (!enabled) clearPeaks()
        _uiState.update { it.copy(peakHold = enabled) }
    }

    /** ピークホールドの保持秒数。次に更新されるカラムから効く。 */
    fun setPeakHoldDuration(duration: RtaPeakHoldDuration) {
        _uiState.update { it.copy(peakHoldDuration = duration) }
    }

    fun clearPeaks() {
        peakPowers.fill(0.0)
        peakSetAtSeconds.fill(elapsedSeconds)
    }

    // --- ハウリング検出側の設定 ---

    fun setFeedbackSort(sort: FeedbackTracker.Sort) {
        _uiState.update { state ->
            state.copy(
                feedbackSort = sort,
                feedbackTracks = feedbackTracker.snapshot(now(), sort, MIN_FEEDBACK_TOTAL_MS),
            )
        }
    }

    /**
     * 感度の変更。
     *
     * 検出器は作り直すが、履歴は残す。感度を上げ下げしながら同じ現場を見るのが普通で、
     * そのたびに集計が消えると比べられない。
     */
    fun setSensitivity(sensitivity: FeedbackSensitivity) {
        if (_uiState.value.sensitivity == sensitivity) return
        feedbackDetector = createFeedbackDetector(sensitivity)
        _uiState.update { it.copy(sensitivity = sensitivity, feedbackCandidates = emptyList()) }
    }

    /** 履歴を捨てる。転換のあと、次のバンドで取り直すときに使う */
    fun clearFeedbackHistory() {
        feedbackTracker.reset()
        feedbackDetector.reset()
        feedbackPipeline.clearPeakHold()
        _uiState.update {
            it.copy(
                feedbackTracks = emptyList(),
                feedbackCandidates = emptyList(),
                feedbackPeakHoldDb = FloatArray(0),
                feedbackElapsedMs = 0,
            )
        }
    }

    override fun onCleared() {
        captureEngine.stop()
        super.onCleared()
    }

    // --- RTA 側の処理 ---

    private fun onBandBlock(buffer: FloatArray, length: Int) {
        if (weighted.size < length) weighted = FloatArray(length)

        // 重み付けは入力の流れに対して連続に掛ける
        for (i in 0 until length) {
            weighted[i] = filter.process(buffer[i].toDouble()).toFloat()
        }

        accumulator.add(weighted, length) { frame ->
            bandAnalyzer.bandPowers(analyzer.powerSpectrum(frame), framePowers)

            val alpha = _uiState.value.averaging.coefficient
            val holdSeconds = _uiState.value.peakHoldDuration.seconds
            elapsedSeconds += HOP_SECONDS
            for (b in framePowers.indices) {
                smoothedPowers[b] = if (hasFrame) {
                    smoothedPowers[b] + alpha * (framePowers[b] - smoothedPowers[b])
                } else {
                    framePowers[b]
                }
                when {
                    smoothedPowers[b] > peakPowers[b] -> {
                        peakPowers[b] = smoothedPowers[b]
                        peakSetAtSeconds[b] = elapsedSeconds
                    }
                    elapsedSeconds - peakSetAtSeconds[b] >= holdSeconds -> {
                        peakPowers[b] = smoothedPowers[b]
                        peakSetAtSeconds[b] = elapsedSeconds
                    }
                }
            }
            hasFrame = true
            publishBand()
        }
    }

    private fun publishBand() {
        val offset = _uiState.value.calibration.offsetDb
        val bands = bandAnalyzer.bands
        val levels = ArrayList<RtaBand>(bands.size)
        val levelsDb = DoubleArray(bands.size)

        for (b in bands.indices) {
            val levelDb = powerToDb(smoothedPowers[b]) + offset
            levelsDb[b] = levelDb
            levels += RtaBand(
                label = bands[b].label,
                levelDb = levelDb,
                peakDb = powerToDb(peakPowers[b]) + offset,
            )
        }

        _uiState.update {
            it.copy(hasReading = true, bands = levels, totalDb = energySumDb(levelsDb))
        }
    }

    private fun rebuildBand(resolution: BandResolution, weighting: FrequencyWeighting) {
        bandAnalyzer = createBandAnalyzer(resolution)
        filter = WeightingFilter.create(weighting, sampleRate)
        accumulator = FrameAccumulator(FFT_SIZE, hopSize = FFT_SIZE / 2)
        smoothedPowers = DoubleArray(bandAnalyzer.bands.size)
        peakPowers = DoubleArray(bandAnalyzer.bands.size)
        peakSetAtSeconds = DoubleArray(bandAnalyzer.bands.size)
        elapsedSeconds = 0.0
        framePowers = DoubleArray(bandAnalyzer.bands.size)
        hasFrame = false
    }

    private fun createBandAnalyzer(resolution: BandResolution) = BandAnalyzer(
        bands = OctaveBands.bands(resolution),
        binWidthHz = analyzer.binWidthHz,
        binCount = analyzer.binCount,
    )

    // --- ハウリング検出側の処理 ---

    private fun onFeedbackFrame(frame: FloatArray) {
        val state = _uiState.value
        val found = feedbackDetector.process(frame)
        val nowMs = now()

        // 空のフレームも必ず渡す。渡さないと鳴り止んだことが分からず、連続時間が伸び続ける
        feedbackTracker.update(found, nowMs)

        val snapshot = feedbackPipeline.analyze(
            frame = frame,
            // ならしを掛けない。1本の細い山が消えては、この画面の意味が無い
            smoothing = OctaveSmoothing.NONE,
            averagingCoefficient = FEEDBACK_AVERAGING,
            peakHold = true,
        )

        feedbackFrameCounter++
        _uiState.update {
            it.copy(
                feedbackFrame = feedbackFrameCounter,
                feedbackCandidates = found,
                feedbackTracks = feedbackTracker.snapshot(nowMs, state.feedbackSort, MIN_FEEDBACK_TOTAL_MS),
                feedbackColumnsDb = snapshot.columnsDb,
                feedbackPeakHoldDb = snapshot.peakHoldDb,
                feedbackFrequencies = feedbackPipeline.frequencies,
                feedbackElapsedMs = feedbackTracker.elapsedMs(nowMs),
            )
        }
    }

    private fun createFeedbackDetector(sensitivity: FeedbackSensitivity) = FeedbackDetector(
        sampleRate = sampleRate,
        fftSize = FFT_SIZE,
        prominenceThresholdDb = sensitivity.prominenceDb,
        sustainFrames = sensitivity.sustainFrames,
    )

    private fun now(): Long = SystemClock.elapsedRealtime()

    private fun observeCalibration(deviceKey: String, inputType: AudioInputType) {
        viewModelScope.launch {
            calibrationRepository.observe(deviceKey, inputType).collect { profile ->
                _uiState.update { it.copy(calibration = profile) }
            }
        }
    }

    private companion object {
        /** 48kHz でビン幅約5.9Hz。1/3オクターブの最低帯域を拾え、ハウリングの細い山も見える */
        const val FFT_SIZE = 8192

        /** FFT_SIZE/2（50%オーバーラップのホップ幅）÷ サンプルレート */
        const val HOP_SECONDS = (FFT_SIZE / 2).toDouble() / AudioCaptureEngine.DEFAULT_SAMPLE_RATE

        /**
         * ハウリング検出の図のならし。1本の細い山なので、
         * 追従は速く（値を大きく）しておかないと立ち上がりを見逃す
         */
        const val FEEDBACK_AVERAGING = 0.5

        /**
         * ハウリング履歴に残す最低の累計時間。
         * これ未満は拍手や物音で1〜2フレーム立っただけの成分として扱う
         * （いま鳴っているものは時間に関係なく出る）
         */
        const val MIN_FEEDBACK_TOTAL_MS = 200L
    }
}
