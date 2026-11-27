# バックトレース（Wear OS 7）

Apple Watch 標準の「バックトレース」を Wear OS 7 で再現する、完全オフラインの経路記録・帰還アプリです。
時計の GPS・コンパス・加速度・気圧センサーだけを使い、通信は一切行いません（`INTERNET` 権限なし）。

## 対応環境

| 項目 | 内容 |
| --- | --- |
| OS | Wear OS 7（Android 17 / API 37）のみ |
| minSdk / targetSdk / compileSdk | 37 / 37 / 37.2 |
| UI | Wear Compose Material 3 Expressive 1.7.2 |
| 言語 | Kotlin 2.4.21（AGP 9.5.3 の組み込み Kotlin） |
| ビルド | Gradle 9.6.0 / JDK 17 以上（CI は 21） |

## 機能

### 1. コンパス＆計測
- 回転ベクトルセンサーによる滑らかな方位（0〜359°＋16方位）。回転ベクトルが無い端末では加速度＋地磁気でフォールバック。
- 丸画面に合わせたコンパスリング。8方位ラベル・目盛り・目標方位マーカー。
- `GeomagneticField` によるオフラインの地磁気偏角補正（真北／磁北を切替）。
- 緯度・経度（十進度／度分秒をタップで切替）、GPS高度、気圧高度、精度を表示。
- コンパス非搭載時は GPS の進行方向で代用。

### 2. 経路の記録
- 位置情報の Foreground Service（`foregroundServiceType="location"`）で、画面オフ中も記録を継続。
- 5 m 以上移動、または 10 秒経過ごとに軌跡ポイントを保存（精度 60 m 超の点は破棄）。
- `filesDir/active_track.json` へ逐次保存。アプリ再起動・プロセス終了後も軌跡が残る。
- スタート地点は白い点として記録。
- 直近 20 件の経路を `track_history.json` に保存。

### 3. 経路をたどる（バックトレース）
- 丸型 Canvas に軌跡を描画。ヘディングアップ（コンパス連動回転）。
- 回転ベゼル（ロータリー）とピンチでズーム。
- スタート地点（または選択中のウェイポイント）までの直線距離・方角・矢印、記録時間・総距離を表示。
- 「削除」→ 確認ダイアログで経路を消去。

### 4. ウェイポイント
- 現在地を名前付きで保存。一覧からタップで目標に設定、長押しで名前変更・削除。
- 選択したウェイポイントへの方角と距離をコンパス／バックトレース画面で案内。

### 5. Wear OS ならではの配慮
- `AppScaffold` / `ScreenScaffold` / `TimeText` / `EdgeButton` / `TransformingLazyColumn` / `ScrollIndicator` / `SwitchButton` / `AlertDialog` を使用。
- `dynamicColorScheme(LocalContext.current)` でウォッチフェイス／端末のダイナミックカラーに連動。取得できない場合は独自のアウトドア調パレット（`ColorScheme()` フォールバック）に切り替え。
- 位置情報・通知の権限を日本語UIで案内。拒否時は設定アプリへの導線を表示。
- UI は日本語、コミットメッセージは英語。

## 画面構成

```
AppScaffold
 └ ホーム（記録を開始 / コンパス / 経路をたどる / ウェイポイント / 設定）
    ├ 記録画面（経過時間・距離・地点数・スタートまでの距離、EdgeButton で終了）
    ├ コンパス（リング＋座標＋高度＋真北切替）
    ├ バックトレース（ヘディングアップ地図＋距離・方角＋削除）
    ├ ウェイポイント（追加・選択・名称変更・削除）
    └ 設定（真北／度分秒／アプリ情報）
```

## アーキテクチャ

```
app/src/main/java/com/orokichi/backtrack/
├── MainActivity.kt / BacktrackApplication.kt
├── data/
│   ├── Models.kt               Track / TrackPoint / Waypoint / AppLocation / AppSettings
│   ├── TrackStore.kt           JSON 永続化（active_track / track_history / waypoints）
│   ├── SettingsStore.kt        SharedPreferences
│   └── BacktrackRepository.kt  単一の状態源（StateFlow）＋ GPS 購読＋記録ロジック
├── location/TrackRecordingService.kt  Foreground Service（location）＋通知
├── sensors/DeviceSensors.kt    回転ベクトル／加速度＋地磁気／気圧
├── geo/GeoMath.kt              距離・方位・偏角・16方位・座標/距離/時間の書式
└── ui/
    ├── BacktrackApp.kt         画面遷移・権限フロー
    ├── Heading.kt              真北/磁北の表示方位
    ├── components/             CompassRing / TrackMap / DirectionArrow
    ├── screens/                Home / Compass / Record / Backtrack / Waypoints / Settings / Permission
    └── theme/Theme.kt          ダイナミックカラー＋フォールバック
```

- 位置情報の購読は `BacktrackRepository` に集約。UI 表示中は Activity、記録中はサービスが購読を維持します。
- 記録中の点は `Track` のコピーとして `StateFlow` に流すため、Compose が確実に再描画されます。
- すべての保存は単一スレッドの IO ディスパッチャで順序を保証します。

## ビルド

```bash
# ローカル（Android SDK 37.2 が必要）
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions

GitHub App 連携の権限の都合で `.github/workflows/` はこのリポジトリに含めていません。
`.github/workflows/build-apk.yml` として使えるワークフロー定義の参考版を
[`docs/build-apk.yml`](docs/build-apk.yml) に置いています（そのままコピーして有効化できます）。

## 権限

| 権限 | 用途 |
| --- | --- |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | 経路の記録、現在地 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` | 画面オフ中の記録継続 |
| `POST_NOTIFICATIONS` | 記録中の通知 |

`ACCESS_BACKGROUND_LOCATION` は宣言していません。記録はユーザーがアプリを開いた状態で開始され、
Foreground Service として継続するためです。

## 検証

- `./gradlew :app:assembleDebug` 成功（AGP 9.5.3 / Gradle 9.6.0 / JDK 21、compileSdk 37.2）
- `./gradlew :app:testDebugUnitTest` 成功（GeoMath の距離・方位・書式テスト 9 件）
- `./gradlew :app:lintDebug` 成功（エラーなし）
- APK のマニフェストに `INTERNET` 権限が無いことを `aapt2 dump permissions` で確認済み
