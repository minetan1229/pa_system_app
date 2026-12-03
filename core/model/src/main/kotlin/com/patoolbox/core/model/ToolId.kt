package com.patoolbox.core.model

/**
 * アプリに入っている全ツールのカタログ。
 *
 * 画面を追加するときは
 * 1. ここに enum を足す（または [implemented] を true にする）
 * 2. core:ui の strings.xml に表示名を足す
 * 3. app の PaNavHost の ToolDestination に画面を繋ぐ
 * の3ステップで済むようにしている。
 *
 * @param category 分類。ホームの入口と道具一覧のグループ分けに使う
 * @param badge カードに出す2〜4文字のラベル。アイコンではなく文字にしているのは、
 *   暗いFOHでも屋外でも識別できて、かつ material-icons-extended（約30MB）を
 *   抱えなくて済むため。
 * @param level 使うのに要る前提知識の量。[ExperienceLevel] に応じた並べ方に使う
 * @param implemented 実画面が繋がっているか
 */
enum class ToolId(
    val category: ToolCategory,
    val badge: String,
    val level: ToolLevel,
    val implemented: Boolean = false,
) {
    // --- A. 計測 ---
    SPL_METER(ToolCategory.MEASURE, "SPL", level = ToolLevel.BASIC, implemented = true),
    SPL_LOGGER(ToolCategory.MEASURE, "LOG", level = ToolLevel.INTERMEDIATE, implemented = true),
    RTA(ToolCategory.MEASURE, "RTA", level = ToolLevel.INTERMEDIATE, implemented = true),
    FFT(ToolCategory.MEASURE, "FFT", level = ToolLevel.ADVANCED, implemented = true),
    SPECTROGRAM(ToolCategory.MEASURE, "SPEC", level = ToolLevel.ADVANCED, implemented = true),
    SIGNAL_GENERATOR(ToolCategory.MEASURE, "GEN", level = ToolLevel.INTERMEDIATE, implemented = true),
    FEEDBACK_FINDER(ToolCategory.MEASURE, "FB", level = ToolLevel.INTERMEDIATE, implemented = true),
    DELAY_FINDER(ToolCategory.MEASURE, "DLY", level = ToolLevel.ADVANCED, implemented = true),
    POLARITY_CHECK(ToolCategory.MEASURE, "POL", level = ToolLevel.ADVANCED, implemented = true),
    ROOM_MEASURE(ToolCategory.MEASURE, "IR", level = ToolLevel.ADVANCED, implemented = true),
    TUNER(ToolCategory.MEASURE, "TUN", level = ToolLevel.BASIC, implemented = true),
    METRONOME(ToolCategory.MEASURE, "CLK", level = ToolLevel.BASIC, implemented = true),
    RECORDER(ToolCategory.MEASURE, "REC", level = ToolLevel.BASIC, implemented = true),

    // --- B. 計算・リファレンス ---
    DELAY_CALC(ToolCategory.CALC, "ms", level = ToolLevel.BASIC, implemented = true),
    BPM_CALC(ToolCategory.CALC, "BPM", level = ToolLevel.BASIC, implemented = true),
    DB_CALC(ToolCategory.CALC, "dB", level = ToolLevel.BASIC, implemented = true),
    IMPEDANCE_CALC(ToolCategory.CALC, "Ω", level = ToolLevel.INTERMEDIATE, implemented = true),
    POWER_CALC(ToolCategory.CALC, "kW", level = ToolLevel.INTERMEDIATE, implemented = true),
    COVERAGE_CALC(ToolCategory.CALC, "COV", level = ToolLevel.INTERMEDIATE, implemented = true),
    CONNECTOR_REF(ToolCategory.CALC, "PIN", level = ToolLevel.BASIC, implemented = true),
    FREQ_CHART(ToolCategory.CALC, "EQ", level = ToolLevel.BASIC, implemented = true),
    SIGNAL_QUALITY(ToolCategory.CALC, "劣化", level = ToolLevel.BASIC, implemented = true),
    TROUBLESHOOT(ToolCategory.CALC, "FIX", level = ToolLevel.BASIC, implemented = true),
    GLOSSARY(ToolCategory.CALC, "用語", level = ToolLevel.BASIC, implemented = true),
    TEST_SIGNALS(ToolCategory.CALC, "信号", level = ToolLevel.BASIC, implemented = true),
    WIRELESS_COORD(ToolCategory.CALC, "MHz", level = ToolLevel.ADVANCED, implemented = true),

    // --- C. 現場ドキュメント ---
    PATCH_SHEET(ToolCategory.DOCUMENT, "CH", level = ToolLevel.BASIC, implemented = true),
    STAGE_PLOT(ToolCategory.DOCUMENT, "図", level = ToolLevel.BASIC, implemented = true),
    PDF_EXPORT(ToolCategory.DOCUMENT, "PDF", level = ToolLevel.BASIC, implemented = true),
    RUN_SHEET(ToolCategory.DOCUMENT, "進行", level = ToolLevel.BASIC, implemented = true),
    SHOW_TIMER(ToolCategory.DOCUMENT, "TMR", level = ToolLevel.BASIC, implemented = true),
    SHOW_RUNNER(ToolCategory.DOCUMENT, "本番", level = ToolLevel.BASIC, implemented = true),
    SFX_PADS(ToolCategory.DOCUMENT, "SE", level = ToolLevel.BASIC, implemented = true),
    JOB_MANAGER(ToolCategory.DOCUMENT, "案件", level = ToolLevel.BASIC, implemented = true),
    SNAPSHOT(ToolCategory.DOCUMENT, "再現", level = ToolLevel.INTERMEDIATE, implemented = true),
    GEAR_INVENTORY(ToolCategory.DOCUMENT, "台帳", level = ToolLevel.BASIC, implemented = true),

    // --- D. ビジネス ---
    INVOICE(ToolCategory.BUSINESS, "見積", level = ToolLevel.BASIC, implemented = true),
    WORK_LOG(ToolCategory.BUSINESS, "稼働", level = ToolLevel.BASIC, implemented = true),
    CLOUD_BACKUP(ToolCategory.BUSINESS, "同期", level = ToolLevel.BASIC, implemented = true),
    ;

    companion object {
        fun fromIdOrNull(id: String): ToolId? = entries.firstOrNull { it.name == id }
    }
}

/** 道具の分類。ホームの入口と一覧の見出しに使う。 */
enum class ToolCategory {
    /** A. マイク/スピーカーを使う計測 */
    MEASURE,

    /** B. 計算機とリファレンス */
    CALC,

    /** C. 現場ドキュメント・運営 */
    DOCUMENT,

    /** D. 見積・稼働管理 */
    BUSINESS,
}

/**
 * 使うのに要る前提知識の量。
 *
 * **この区分で道具を隠さない。** 隠すと「入っていない」と思われる。
 * 変えるのは並べる順と、注意の札を出すかどうかだけ。
 */
enum class ToolLevel {
    /** 前提知識がほとんど要らない。手順どおりに押せば使える */
    BASIC,

    /** 現場の用語と手順を知っている前提 */
    INTERMEDIATE,

    /** 測定の理屈が分かっていないと数字を誤読する */
    ADVANCED,
}
