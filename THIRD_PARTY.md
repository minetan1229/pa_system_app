# サードパーティ依存とライセンス方針

PA Toolbox は [MIT License](LICENSE) で公開されているオープンソースソフトウェアです。
MIT ライセンスとの互換性を保つため、配布バイナリに含まれる依存ライブラリはパーミッシブライセンスのみを許可しています。

## 許可ライセンス方針

許可リストは [`app/build.gradle.kts`](app/build.gradle.kts) の `licensee` ブロックで管理し、`./gradlew :app:licensee` によって CI で機械的に検証しています。

- **許可対象**: Apache-2.0 / MIT / BSD-2-Clause / BSD-3-Clause / CC0-1.0（実際に使用しているライセンスのみ `licensee` ブロックに列挙）
- **除外対象**: GPL / AGPL / LGPL などのコピーレフト系ライセンス、非商用限定ライセンス、ライセンス表記のない依存関係

フォントやアイコンなどの外部素材は同梱せず、端末標準フォントと自作ベクター描画を使用しています。

## 現在の主な依存ライブラリ

| ライブラリ | 用途 | ライセンス |
|---|---|---|
| Android Gradle Plugin 9.3.1 | ビルド | Apache-2.0 |
| Kotlin 2.3.20 / kotlinx.coroutines 1.11.0 | 言語・非同期処理 | Apache-2.0 |
| Jetpack Compose (BOM 2026.06.01) | UI | Apache-2.0 |
| AndroidX Core / Activity / Lifecycle / Navigation / DataStore / ProfileInstaller | Android 基盤 | Apache-2.0 |
| Room 2.8.4 | ローカルデータベース | Apache-2.0 |
| Dagger Hilt 2.60.1 | DI | Apache-2.0 |
| KSP 2.3.11 | アノテーション処理 | Apache-2.0 |
| kotlinx.serialization 1.11.0 | 型安全ナビゲーション・シリアライズ | Apache-2.0 |
| protobuf-javalite（DataStore の推移依存） | 設定の永続化 | BSD-3-Clause |
| JUnit4 / Truth / Turbine / Robolectric | テスト（配布バイナリには含まれない） | EPL-1.0 / Apache-2.0 / MIT |
| app.cash.licensee 1.14.1 | ライセンス検査（ビルド時のみ） | Apache-2.0 |
