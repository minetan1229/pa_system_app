<p align="center">
  <a href="https://github.com/minetan1229/pa_system_app">
    <picture>
      <source height="110" media="(prefers-color-scheme: dark)" srcset=".github/assets/logo-dark.svg">
      <img height="110" alt="PA Toolbox" src=".github/assets/logo.svg">
    </picture>
  </a>
  <br>
  <br>
  <a href="https://github.com/minetan1229/pa_system_app/actions/workflows/ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/minetan1229/pa_system_app/ci.yml?branch=main&label=%F0%9F%A7%AA%20CI&style=flat-square&color=75C46B" alt="CI">
  </a>
  <a href="https://github.com/minetan1229/pa_system_app/releases/latest">
    <img src="https://img.shields.io/github/v/release/minetan1229/pa_system_app?label=%F0%9F%93%A6%20Release&style=flat-square&color=00ACD7" alt="Latest Release">
  </a>
  <a href="https://github.com/minetan1229/pa_system_app/releases/latest">
    <img src="https://img.shields.io/badge/%F0%9F%93%B1%20Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square" alt="Android 8.0+">
  </a>
  <a href="gradle/libs.versions.toml">
    <img src="https://img.shields.io/badge/%F0%9F%94%A5%20Kotlin-2.3.20-7F52FF?style=flat-square" alt="Kotlin 2.3.20">
  </a>
  <a href="#-tool-catalog">
    <img src="https://img.shields.io/badge/%F0%9F%8E%9B%EF%B8%8F%20Tools-39%20All%20Free-00ACD7?style=flat-square" alt="39 Tools All Free">
  </a>
  <a href="#-philosophy">
    <img src="https://img.shields.io/badge/%F0%9F%93%B4%20Offline-100%25%20Local-555555?style=flat-square" alt="100% Offline">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/%E2%9A%96%EF%B8%8F%20License-MIT-75C46B?style=flat-square" alt="MIT License">
  </a>
</p>

<p align="center">
  <b>PA Toolbox</b> は、ライブ・イベント音響（PA）の現場で使う <b>計測・計算・リファレンス・進行管理・帳票作成</b> を Android 1台に集約した <b>オープンソース</b> アプリです。<b>全39ツールを完全無料・機能制限なし</b> で、<b>オフライン完結</b> のまま現場ですぐに使えます。
</p>

## ⚡️ Quickstart

Android 8.0（API 26）以降の端末に APK を入れるだけで、全39ツールをそのまま利用できます。

- 📦 [**最新リリース（APK）をダウンロード（GitHub Releases）**](https://github.com/minetan1229/pa_system_app/releases/latest)

ソースからビルド・検証する場合:

```bash
git clone https://github.com/minetan1229/pa_system_app.git
cd pa_system_app
./gradlew assembleDebug --stacktrace
```

## ⚙️ Installation

### APK からのインストール

1. [GitHub Releases](https://github.com/minetan1229/pa_system_app/releases/latest) の **Assets** から最新の `pa-toolbox-v*.apk` をダウンロードしてタップする
2. 「提供元不明のアプリ」のインストール許可を求められたら許可する
3. インストール後にアプリを起動する

### ビルド＆テスト環境

**JDK 17 以上**（CI は JDK 21）および **Android SDK**（`compileSdk 37` / `build-tools 36.0.0`）が必要です。

```bash
# デバッグ APK ビルド
./gradlew assembleDebug --stacktrace

# 単体テスト（Android + 純 Kotlin コアモジュール）
./gradlew testDebugUnitTest :core:model:test :core:dsp:test :core:calc:test :core:reference:test --stacktrace

# 依存ライブラリのライセンス検査
./gradlew :app:licensee --stacktrace

# Android Lint
./gradlew lintDebug --stacktrace
```

ビルド・テスト・ライセンス検査・Lint・静的チェックを一括で実行する検証ハーネスも用意しています。

```bash
./scripts/verify.sh
```

> リリースビルドで独自の署名鍵を使う場合は、プロジェクトルートに `keystore.properties`（`storeFile`, `storePassword`, `keyAlias`, `keyPassword`）を配置してください。未配置時はデバッグ鍵で署名されます。

### GitHub Releases への自動公開

`v*` 形式のタグ（例: `v1.0.0`）を push するか、GitHub Actions の **Release** ワークフローを手動実行（`Run workflow`）すると、リリース APK と `SHA256SUMS.txt` が自動ビルドされて GitHub Releases に公開されます。

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions 上で本番署名鍵を使う場合は、リポジトリの Secrets に `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` を登録してください（未設定の場合はデバッグ鍵で署名されます）。

## 🎯 Features

- **全39ツール完全無料**: 課金や保存件数制限を一切設けず、すべての機能を標準で開放
- **100% オフライン完結**: 計測・計算・データベース保存・PDF / CSV / WAV 生成まで端末内で完結
- **現場向けの 4 テーマ**: ライト / ダークに加え、FOH の暗順応を守る **暗所（赤）** と直射日光向けの **屋外（高コントラスト）**
- **熟練度と卓に合わせたホーム**: 初心者 / 中級者 / 上級者の表示切替、アナログ / デジタル卓プリセット、お気に入り（★）固定
- **本番万能コントローラー**: 進行表カウントダウン・SE パッド連動・ハウリング監視・スペクトラム表示を 1 画面に統合
- **帳票・音声エクスポート**: パッチ表・進行表・ステージプロット・見積書の PDF 出力、SPL ログの CSV 出力、WAV 録音
- **MIT ライセンス**: 個人・業務を問わず自由に利用・改変・再配布可能（計量法上の制限については後述）

## 💡 Philosophy

PA の現場は **圏外・暗所・時間との勝負** です。通信前提のツールや、小さなアイコンを探し回る UI は本番中に使えません。

**PA Toolbox** は、**「電波が無くても確実に動く」「暗所でも屋外でも一目で読める」「どの校正状態で測っているかを隠さない」** という現場目線の設計を貫いています。外部フォントや外部素材に頼らず、端末標準フォントと文字バッジ・自作ベクターのみで軽量かつ軽快に動作するよう構成しています。

## ⚠️ Limitations & Disclaimers

> [!WARNING]
> **大音量出力に注意してください。** シグナルジェネレータおよびスイープ測定（ディレイ実測・極性チェック・室内特性測定）はスピーカーから大きな音を出力します。PA システムへ接続した状態で試す際は、必ず出力レベルを十分に下げた状態から確認してください。

- **計測精度と計量法上の扱い**: スマートフォン内蔵マイクには AGC・周波数特性の癖・最大 SPL の制約があり、未校正の測定値は数 dB〜十数 dB ずれます。本アプリの測定値は現場調整・社内記録のための **参考値** であり、計量法上の「取引・証明」に用いる測定（騒音規制法の届出等）には使用できません。法定測定には検定を受けた騒音計を使用してください。
- **マイク校正と入力デバイス**: 校正機能は 0 dBFS に対するオフセット補正のみを行い、マイク固有の周波数特性カーブ補正には対応していません。入力デバイスの切替 UI は未実装のため、現在は端末の既定マイク入力を使用します。
- **ディレイ実測の仕様**: 端末ごとの入出力レイテンシ差を相殺するため、単発の絶対値ではなく基準点との **相対時間差** を算出する設計です。
- **ワイヤレス周波数調整の範囲**: 入力された周波数群の 3次・5次相互変調（混変調）干渉のみを計算します。電波法や運用地域ごとの使用可否・免許条件は判定しないため、機材の取扱説明書および免許条件に従って入力してください。
- **バックアップの仕様**: 端末外へデータを送信しない方針のため、自動クラウド同期は実装していません。書き出したデータベースファイルを必要に応じて任意のストレージへ保管してください。

## 🧬 Tool Catalog

### 🎙️ A. 計測（13ツール）

| バッジ | ツール名 | 概要 |
| :--- | :--- | :--- |
| `SPL` | **SPLメーター** | dBA / dBC / dBZ、Leq / Lmax / Lpeak、校正状態の常時表示 |
| `LOG` | **SPLロガー** | 音圧の時系列記録と CSV エクスポート |
| `RTA` | **RTA** | 1/1・1/3・1/6・1/12 オクターブ表示、ピークホールド、横画面全画面 |
| `FB` | **ハウリング周波数検出** | 発振周波数の検出、音名・帯域・推奨 EQ の提示、発生履歴トラッキング |
| `FFT` | **スペクトラムアナライザ** | 高分解能 FFT、窓関数選択、倍音カーソル、基準音比較 |
| `SPEC` | **スペクトログラム** | ウォーターフォール表示による時間変化の確認 |
| `GEN` | **シグナルジェネレータ** | サイン波 / スイープ / ピンクノイズ / ホワイトノイズ / デュアルトーン / 1kHz 基準 |
| `DLY` | **ディレイタイム実測** | スイープ測定によるスピーカー間の相対到達時間差算出（気温補正対応） |
| `POL` | **極性・位相チェック** | スピーカーの極性判定と配線ミス切り分け |
| `IR` | **室内特性測定** | スイープからインパルス応答（IR）を取得し RT60（T20 / T30 / EDT）を算出 |
| `TUN` | **チューナー** | クロマチックチューナー、A 基準可変、ストロボ表示 |
| `CLK` | **メトロノーム** | タップテンポ、拍子設定 |
| `REC` | **2ch録音** | リハーサル・会場の WAV（16bit / 48kHz）録音とメモ管理 |

### 🧮 B. 計算・リファレンス（13ツール）

| バッジ | ツール名 | 概要 |
| :--- | :--- | :--- |
| `ms` | **ディレイ計算** | 距離 ↔ ms 換算、気温・湿度による音速補正 |
| `BPM` | **BPM ↔ ms** | 4分・8分・3連・付点のディレイ / リバーブタイム換算 |
| `dB` | **dB換算** | dBu / dBV / dBFS / dBSPL / V / W 換算、ゲインステージ計算 |
| `Ω` | **インピーダンス計算** | 直列 / 並列合成、アンプ負荷、ハイインピーダンス（70V / 100V）タップ計算 |
| `kW` | **電源計算** | 消費電力 → 電流、ブレーカー容量確認、ケーブル電圧降下 |
| `COV` | **距離減衰・カバレッジ** | 逆二乗則、指向角とカバー範囲、スロー距離計算 |
| `MHz` | **ワイヤレス周波数調整** | 入力周波数群の 3次・5次相互変調（混変調）干渉チェック |
| `PIN` | **ケーブル・コネクタ図鑑** | XLR / TRS / Speakon / DI、ファンタム電源、グランドリフト |
| `EQ` | **楽器帯域チャート** | 基音・倍音・強調帯域・カット帯域の EQ 早見表 |
| `劣化` | **音質劣化チェック** | ゲイン・ケーブル・無線・会場環境を上流から確認するガイド |
| `FIX` | **トラブルシュート** | 音が出ない・ハウリング・ハムノイズを分岐式で切り分け |
| `用語` | **PA用語辞典** | FOH / AUX / DCA などの現場用語・略語を日英で検索 |
| `信号` | **テスト信号ガイド** | ピンクノイズ・ホワイトノイズ・スイープの違いと使い分け |

### 📋 C. 現場ドキュメント・運営（10ツール）

| バッジ | ツール名 | 概要 |
| :--- | :--- | :--- |
| `本番` | **本番万能コントローラー** | 進行表カウントダウン・SE パッド連動・ハウリング監視・スペクトラム統合画面 |
| `進行` | **進行表・タイムテーブル** | リハ・本番の時間割管理、押し巻きの自動再計算、PDF 出力 |
| `TMR` | **本番タイマー** | カウントダウン・経過時間・押し表示の大画面タイマー |
| `SE` | **SE パッド** | 端末内の音声を取り込んでアプリ内に保持し、オフラインで即発音 |
| `CH` | **パッチ表・インプットリスト** | ch・楽器・マイク・スタンド・48V ファンタム・マルチ番号の管理と PDF 出力 |
| `図` | **ステージプロット** | ドラッグ配置のステージ平面図作成と PDF 出力 |
| `PDF` | **PDF出力・共有** | パッチ表・進行表・ステージプロット・見積書の PDF 出力 |
| `案件` | **案件管理** | 会場・日時・搬入時刻・連絡先などを案件単位で管理 |
| `再現` | **セッティング再現** | 卓設定・EQ・ディレイ値をメモ付きで保存 |
| `台帳` | **機材台帳・貸出管理** | 機材在庫・状態・貸出管理 |

### 💼 D. ビジネス（3ツール）

| バッジ | ツール名 | 概要 |
| :--- | :--- | :--- |
| `見積` | **見積書・請求書** | 案件ごとの明細作成、税率ごとの消費税端数処理（インボイス制度対応）、PDF 出力 |
| `稼働` | **稼働記録** | 現場ごとの稼働時間・移動費・収支の集計 |
| `同期` | **バックアップ** | ローカルデータベースのファイルエクスポートおよび復元 |

## 🏗️ Architecture

<details>
  <summary>📚 モジュール構成を開く</summary>

```text
app/                エントリーポイント、Navigation、Hilt 構成
build-logic/        Gradle convention plugins
core/
  model             純 Kotlin。ツール定義、校正・案件・進行表などのドメインモデル
  dsp               純 Kotlin。FFT・RTA・SPL・ハウリング検出・IR/RT60・信号生成
  calc              純 Kotlin。ディレイ・BPM・dB・インピーダンス・電源・混変調・請求計算
  reference         純 Kotlin。用語辞典・コネクタ図鑑・帯域チャート・トラブルシュートデータ
  audio             AAudio / AudioRecord / AudioTrack による音声入出力エンジン
  designsystem      テーマ（ライト / ダーク / 暗所赤 / 屋外高コントラスト）と基本コンポーネント
  ui                ツールカード、チャート、権限ゲート、共通スキャフォールド
  data              DataStore 設定管理、Room リポジトリ層
  database          Room データベース定義・DAO・エンティティ
  export            PDF / CSV / WAV 生成
  testing           テスト用 Fake 実装と Coroutine ルール
feature/
  home, settings, spl, calibration, siggen, rta, tuner, metronome,
  calc, reference, measure, analyzer, stageplot, wireless, recorder,
  business, patch, showtimer, showrunner, sfx, job, schedule
```

</details>

## 👍 Contribute

バグ報告・機能提案・Pull Request を歓迎します。

1. リポジトリに [GitHub Star](https://github.com/minetan1229/pa_system_app/stargazers) を付ける
2. バグ報告や改善提案を [Issues](https://github.com/minetan1229/pa_system_app/issues) に投稿する
3. 変更を加えたら `./scripts/verify.sh` でビルド・テスト・ライセンス検査・Lint がすべて通過することを確認して PR を作成する

## ⚠️ License

Copyright (c) 2026 [minetan1229](https://github.com/minetan1229). **PA Toolbox** is free and open-source software licensed under the [MIT License](LICENSE).

サードパーティライブラリのライセンス方針と一覧については [THIRD_PARTY.md](THIRD_PARTY.md) を参照してください。
