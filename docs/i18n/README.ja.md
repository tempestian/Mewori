<p align="center">
  <img src="../assets/mewori_logo.png" alt="Mewori ロゴ" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>言語 (13)</strong> — 日本語 · English · Türkçe · Deutsch · Español · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <a href="README.tr.md">Türkçe</a> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <a href="README.pt-BR.md">Português (Brasil)</a><br />
    <a href="README.id.md">Bahasa Indonesia</a> ·
    <a href="README.ru.md">Русский</a> ·
    <a href="README.ar.md">العربية</a> ·
    <strong>日本語</strong> ·
    <a href="README.ko.md">한국어</a> ·
    <a href="README.zh-CN.md">简体中文</a>
  </p>
</details>

<br />

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="最新リリース" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Apache 2.0 ライセンス" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="13言語対応" />
</p>

<p align="center">
  温かみのある Material 3 デザインを採用した、ローカルファーストの Android 向け <strong>デイリープランナー・習慣トラッカー・リマインダー・パーソナル日記アプリ</strong>。<br />
  アカウント不要・広告なし・クラウド同期なし・トラッキングなし — あなたの予定、習慣、アラーム、思い出はすべて端末内だけに安全に保存されます。
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">APK をダウンロード</a> ·
  <a href="https://tempestian.com/mewori">公式サイト</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">バグを報告</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">ディスカッション</a>
</p>

---

## スクリーンショット

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/ja/01_calendar.webp" alt="カレンダー" width="250" /><br /><sub><b>カレンダー</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ja/02_daily_planner.webp" alt="デイリープランナー" width="250" /><br /><sub><b>デイリープランナー</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ja/03_diary_entry.webp" alt="パーソナル日記" width="250" /><br /><sub><b>パーソナル日記</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/ja/04_planned_upcoming.webp" alt="予定と習慣" width="250" /><br /><sub><b>予定と習慣</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ja/05_sticker_picker.webp" alt="ステッカーパック" width="250" /><br /><sub><b>7パック · 140ステッカー</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ja/06_amoled_dark.webp" alt="AMOLED ダークモード" width="250" /><br /><sub><b>AMOLED ダークモード</b></sub></td>
  </tr>
</table>

## 主な機能

- **予定・習慣・リマインダーをひとつに統合:** **カレンダー**、**デイリープランナー**、**予定ハブ**、そして **5種類のホーム画面ウィジェット** がシームレスに連携します。
  - **習慣トラッキング＆分析:** Yes/No 型および数値カウント型（単位付きの `≥` / `≤` 目標）に対応。固定または柔軟な週間・月間目標、カスタムのデイリーステータス、日ごとのメモ、アーカイブ、連続記録（ストリーク）、30日間の統計、インタラクティブな8週間ヒートマップ、6か月間・曜日別の達成グラフに加え、**Loop Habit Tracker** からのワンタップインポート（`.db`、`.zip`、`.csv`）にも対応しています。
  - **タスク:** いつでもチェック可能（`✓`）で、正確なアラーム（`setAlarmClock`）、フルスクリーン通知、デフォルトまたはタスク別のアラーム音（システム着信音やローカル音声ファイル）、柔軟な繰り返しルール（毎日、平日、週末、曜日指定、毎月、毎年）と日ごとの独立した完了管理を備えています。
  - **リマインダー:** 請求書・家賃・予定・ルーティンに最適。支払い・対応完了時にチェックできる形式と、通知専用のリマインダーの両方に対応し、自動再スケジュールや鳴動中・解除済み・見逃しアラームの履歴も確認できます。
  - **記念日＆生理周期トラッカー:** 誕生日・記念日・大切な予定をカウントダウン（*「あと X 日」*）や事前リマインダー付きで管理。さらに、各フェーズの予測と複数履歴の管理に対応したオプションの **生理周期トラッカー** も搭載しています。
- **用途に合わせた2つの複数ページ対応ノート:**
  - **デイリープランナー（`Ajanda`）:** 罫線・ドット・方眼・ラベンダー・桜の用紙テンプレートを備えた複数ページの日次手帳。罫線に沿ったテキスト入力、手書きキャンバス（ペン、鉛筆、マーカー、ピクセル消しゴム＆ストローク消しゴム、元に戻す／やり直し）、音声メモ、長押しでプレビューできるポラロイド風メディアカード、オプションのリンクプレビュー、3D ページめくりまたは縦スクロールに対応しています。
  - **パーソナル日記（`Hatıra Defteri`）:** 6種類の気分と気分フィルター、*過去の今日* の振り返り、複数ページの日記エントリー、罫線・ドット・無地の日記用紙、ステッカー、写真・音声添付、そして関連する日同士を結びつける **双方向バックリンク** を備えた、落ち着いた時系列の思い出フィードです。
- **複数の暦法と時刻表記:** **グレゴリオ暦**、**イラン暦（太陽ヒジュラ暦／ジャラーリー暦）**、**イスラム暦（太陰ヒジュラ暦）** を自由に切り替え可能。週の開始曜日（月曜／日曜）、自然な CJK 日付表記、12時間／24時間表記にも対応しています。
- **7種類のステッカーパック · 140枚のカスタムベクターステッカー:** デイリープランナーと日記の両方を、ライト用紙にも AMOLED ダーク用紙にも美しく映える140枚のダイカット風ベクターステッカーで彩れます（*Mewori Cats、Memories & Mood、Planner & Washi、Seasonal & Sakura、Cafe & Cups、Cookie Buddies、Cake Faces*）。ドラッグ、リサイズ、回転、反転、最近使ったステッカー、誤操作を防ぐ閲覧専用ロックモードに対応しています。
- **テーマ・用紙トーン・アイコン・5種類のウィジェット:** **クラシックノート用紙**（デフォルト）と **テーマ連動用紙** から選択可能。7種類の手作りカラーパレットと Android 12+ の壁紙ダイナミックカラーを、ライト・ダーク・完全黒の AMOLED モードで楽しめます。さらにコーナー猫ステッカー、14種類のアダプティブアプリアイコン、テーマ連動の **5種類のホーム画面ウィジェット**（**Mewori 今日**、**Mewori 予定**、**Mewori 習慣**、**Mewori 日記・週間ムード**、**Mewori 生理周期**）を用意しています。
- **プライバシー・高速検索・検証済みバックアップ:** タスク・習慣・リマインダー・日記・キャプション・音声メモ・`#タグ` を横断する即時検索に対応。生体認証／PIN によるアプリロック（最近使ったアプリ画面の保護とロック時のウィジェット非表示設定付き）、ローカルストレージと一時キャッシュのクリーンアップ、さらに SHA-256 整合性検証とオプションの **AES-256-GCM** 暗号化（PBKDF2 600,000 回反復）、**自動バックアップ同期フォルダ**、データベースダウングレード復旧を備えたローカル `.mewori` バックアップ＆復元（`.zip` 後方互換対応）を提供します。
- **13言語と完全な RTL 対応:** アプリ内言語切替機能により、**English**、**Türkçe**、**Deutsch**、**Español**、**Français**、**Italiano**、**Português (Brasil)**、**Bahasa Indonesia**、**Русский**、**العربية**（完全 RTL 対応）、**日本語**、**한국어**、**简体中文** をサポートしています。

## インストール

[GitHub Releases](https://github.com/tempestian/Mewori/releases/latest) から最新の署名済み APK をダウンロードし、Android 8.0 以降の端末に直接インストールしてください。公式リリースは永続的なリリース鍵で署名されているため、今後のアップデートもアンインストールせずに上書き更新できます。

## 技術仕様

- **パッケージ ID:** `com.tempestian.mewori`
- **技術スタック:** Kotlin、Jetpack Compose、Material 3、Hilt、Room（`v19`）、DataStore、Coroutines/Flow — 100% オープンソースの AndroidX 依存関係のみで構成され、プロプライエタリな SDK や解析ツールは一切含みません。
- **対応環境:** Android 8.0 以降（`minSdk 26`、`targetSdk 36`）
- **アーキテクチャ:** [docs/ARCHITECTURE.md](../ARCHITECTURE.md) を参照してください。

## ビルド方法

### 前提条件

Mewori は最新の Android ツールチェーンを使用しています。ローカルビルドが失敗する原因の大半は、古い JDK、SDK 36 の未導入、または古い IDE／Gradle バージョンによるものです。

- **JDK 17**（例：Eclipse Temurin 17）— `JAVA_HOME` を JDK 17 に設定してください。
- **Android SDK Platform 36** および **Build-Tools 36**（`compileSdk 36`、`targetSdk 36`）— `ANDROID_HOME` に Android SDK パスを設定するか、ローカルに `sdk.dir=/path/to/Android/Sdk` を記載した `local.properties` を作成してください。
- **Gradle Wrapper（`./gradlew`）:** システムにインストールされた Gradle ではなく、必ず同梱の `./gradlew`（`Gradle 9.6.0`、`AGP 9.5.3`、`Kotlin 2.4.10`、`KSP 2.3.12`）を使用してください。Android Studio で開く場合は `AGP 9.5+` に対応したバージョンをご利用ください。

### コマンド

デバッグ用 APK をビルド：

```bash
./gradlew assembleDebug
```

ユニットテストと Lint を実行：

```bash
./gradlew testDebugUnitTest lintDebug
```

未署名の F-Droid 向けリリース APK をビルド（再現可能ビルドのため `dependenciesInfo` と `vcsInfo` を無効化）：

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **再現可能ビルドと SHA-256 について:** `local.properties` や署名用キーストアなどのローカルファイルはソースビルドの入力には含まれません（`local.properties` は Gradle に Android SDK の場所を伝えるだけです）。公式 GitHub Release の APK はプロジェクト固有のリリース鍵で署名されているため、生のハッシュ値はローカルの未署名ビルドと異なります。公式リリース APK とのビット単位での再現性を検証するには、未署名ビルド同士を比較するか、`apksigcopier`（F-Droid Reproducible Builds で採用されている手法）を使って公式リリース署名をローカルでビルドした未署名 APK にコピーして比較してください。

GitHub Releases に署名済み APK を公開するには、**Actions → Build & Publish APK Release → Run workflow** から `version_name` と `version_code` を指定して手動実行します。

## コントリビューション・プライバシー・セキュリティ

- **コントリビューション:** プルリクエストを作成する前に [CONTRIBUTING.md](../../CONTRIBUTING.md) をお読みください。
- **プライバシーポリシー:** [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md) をご覧ください。
- **セキュリティポリシー:** 脆弱性の報告は [SECURITY.md](../../SECURITY.md) に従い、非公開でご連絡ください。

## 謝辞

- バグ報告と丁寧な機能フィードバックをくださった **[mkkurisu](https://github.com/mkkurisu)** さんに心より感謝いたします。
- ステッカーパックのアイデアとクリエイティブな提案をくれた **Elif ❤️** に特別な感謝を捧げます。

## ライセンス

Apache License 2.0 — 詳細は [LICENSE](../../LICENSE) を参照してください。
