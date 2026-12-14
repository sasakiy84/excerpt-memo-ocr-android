# 方解抄（ほうかいしょう）

紙の資料から必要な文章だけをスマホで抜き出せる、Android 16 以上向けのオフライン OCR アプリです。カメラ撮影や保存済みの画像から日本語・英語の文字を端末内で読み取り、欲しい範囲だけを選んでコピーできます。

ダウンロード: [最新版の APK（GitHub Releases）](https://github.com/sasakiy84/excerpt-memo-ocr-android/releases/latest)

## 画面

| 画像を見ながら文章を選択 | 言語ごとに読み取りを設定 |
| --- | --- |
| <img src="docs/screenshots/selection.png" alt="資料画像の文字を開始・終了ハンドルで選び、下の欄で抜粋内容を確認する画面" width="320"> | <img src="docs/screenshots/settings.png" alt="読み取り結果の文字サイズ、日本語・英語別のモデル自動選択と手動選択を設定する画面" width="320"> |

画面の資料にはサンプル文章を使用しています。

## できること

- 撮ってすぐ読み取る: カメラで撮影するか保存済みの画像を取り込むと、自動で文字を認識します。
- 欲しい範囲だけコピーする: 画像上の開始・終了ハンドルで抜粋範囲を選べます。段落内の改行は自動で結合し、コピーしやすい文章に整えます。
- 画像と文章を見比べる: ページ表示とテキスト表示を切り替えられます。下の文章欄は引き上げて高さを調整でき、コピー前に文章を手直しすることもできます。
- 画像を整える: 手動での切り抜き・回転に加え、見開きページなどの湾曲補正（UVDoc）にも対応します。
- 引用形式を調整する: ページ番号・ルビ・表を含めるか選べます。識別できたページ番号は引用文の末尾へ付けられます。
- オフラインで完結する: OCR モデルをアプリに同梱しているため、認識のための通信や追加ダウンロードは不要です。

## 使い方

1. カメラ画面で日本語または英語を選び、資料を撮影するか画像を取り込みます。
2. 読み取り結果を確認し、画像上のハンドルで抜き出したい範囲を選びます。
3. 下の文章欄を確認し、必要に応じて訂正してからコピーボタンを押します。

## 設定

- 文字サイズ: 読み取り結果の文字サイズは 6〜24 の範囲で変更できます。
- 引用の書式: コピーする文章全体や各行の前後に付ける記号を指定できます。
- 読み取りモデル: 初期設定ではモデルを自動選択し、日本語の縦書きが中心のページは NDLOCR-Lite で読み取ります。読み取り画面の再読取ボタンの隣から、自動選択、NDLOCR-Lite、PP-OCRv6（tiny / small / medium）を切り替えられ、変更すると開いている画像を読み直します。選択は日本語・英語ごとに保存されます。PP-OCRv6 の文字認識モデルと UVDoc による湾曲補正は設定画面から指定できます。

## 開発とリリース

Android 16（API 36）以上を対象に、Java・Android Views・CameraX・ONNX Runtime で構成しています。モデルの整合性確認と基本のローカル検証コマンドは次のとおりです。

```sh
python3 scripts/verify-models.py
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

ホスト環境での OCR テストや端末テストの詳細は [テスト手順](docs/testing.md)、署名付き APK のビルドと公開手順は [リリース手順](docs/release.md)、依存関係の管理方針は [依存関係](docs/dependencies.md) を参照してください。

## ライセンスと謝辞

文字認識と画像補正には [NDLOCR-Lite 2.0.0](https://github.com/ndl-lab/ndlocr-lite/releases/tag/2.0.0)（国立国会図書館、CC BY 4.0）、[PP-OCRv6](https://huggingface.co/PaddlePaddle/PP-OCRv6_small_rec_onnx)、[UVDoc](https://huggingface.co/PaddlePaddle/UVDoc_onnx)（Apache-2.0）、OpenCV を使用しています。DINOv3 を蒸留した検出モデルには DINOv3 License が適用されます。

各モデルとライブラリの出典・ライセンスは、アプリ内の「ライセンス」と [同梱ライセンス](app/src/main/assets/licenses) に収録しています。アプリ独自コードは [MIT License](LICENSE) です。
