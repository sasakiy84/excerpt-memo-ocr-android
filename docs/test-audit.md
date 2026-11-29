# テストの棚卸し

各テストを外したときに見逃す不具合を考え、同じ不具合を見つけるテストは代表ケースにまとめた。画像の再読取や撮影など、実行経路の違いが結果に影響する操作を残した。型や Android API の保証を確認するだけのアサーション、画面の描画結果を比較せず画像ファイルを作る処理、ベンチマークでの時間の合否判定を削った。

## ホストテスト

| 対象 | 削除・統合したケースと判断 |
| --- | --- |
| `CameraPreviewTest` | `rotationCropAndMirrorKeepFocusOnDisplayedPixel` の全回転と鏡像の組み合わせ、行列の往復検査を削除。クロップ中心から外れた1点の期待位置で、回転、鏡像、切り抜き位置のずれを確認する。 |
| `DocumentExtractionHostTest` | `copyUsesOnlyThePagesInTheSelectedCharactersAndDoesNotMutateText`、`correctingAndInsertingTextRetainsThePageOfANarrowerSelection` を、段落結合と編集を経ても見開きのページ番号が合う1シナリオに統合。`filteringPreservesPartialCharacterSelection` は、ルビを外したときに後続列の部分選択が残るケースに統合。進捗の固定文言と認識行数、テストで書き込んだステータスの消去の検査を削除した。 |
| `ImageEditsTest` | `appliedCropIsReadAutomaticallyWithRealModels` は補正済みページの切り抜き・保存・復元・再認識に統合。`editorRetainsCropAndFineAngleAfterActivityRecreationAndCancelDoesNotEditImage` は原本・補正画像の両方の下書きを保存するケースに統合。編集ビューの PNG 保存を削除した。 |
| `MainActivityHostTest` | `firstLaunchShowsCameraWithoutTryingToLoadDrawableZero` は言語切替テストで起動時のカメラ画面を確認する。`copyHonorsReverseTextSelection` は画像の描画と PNG 保存を除き、狭い幅でボタンが重ならないことと逆方向選択のコピーを確認する。モデル切替では、ダイアログ内の選択行番号や同一 `Bitmap` インスタンスの検査を削除した。 |
| `OcrHostTest` | `nativeEngineReadsJapaneseAndEnglishAndKeepsCropCoordinates` を削除。画像取り込みでの日英混在 OCR、画像編集後の再 OCR を残した。製品画面から呼ばれない `read(Rect)` の座標と進捗列の検査は外した。縦書きと白紙は画面が呼ぶ `readPage` で確認する。 |
| `OcrRoutingTest` | `longVerticalColumnsUseNdlWithoutAHeading`、`horizontalChapterHeadingAboveVerticalColumnsKeepsNdlLayout`、`newspaperColumnsStayWithNdlLayoutAndRecognition` を削除。実モデルの縦書き OCR と、横見出しを含む補正済み縦書きの経路選択を残した。`ctcDecodingCollapsesRepeatsButRetainsRepeatsSeparatedByBlank` は認識結果と信頼度の検査に統合した。 |
| `PaddleOcrHostTest` | `manualModelsOverrideAutomaticRouteAndCanReturnToAutomatic`、`japaneseDetectorsPreserveHorizontalAndVerticalText`、`actualPaddleModelsReadJapaneseAndEnglish`、`actualPaddleModelReadsAnIntactVerticalJapaneseColumn` を削除。画面から tiny への切替、medium を指定した縦書き、英語の自動経路、補正済みページの再読取を残した。以前の一括切替ケースには実モデル5回分の実行があり、記録上は約19秒かかった。アプリが使わないコントラスト補正と、試験用の既定ポリシーで両方向を重ねて読むケースを外した。`confidenceExcludesBlankAndRepeatedCtcFrames` は CTC の文字と信頼度の1ケースに統合した。 |
| `PageReferencesTest` | `oneDetectedFolioIsAppendedEvenThoughItIsExcludedFromBody` は全角ノンブル付きの引用コピーへ、`selectionOnOnlyOneSideUsesOnlyThatPagesFolio` と `selectionAcrossSpreadUsesBothPrintedFolios` のコピー結果は見開きの編集・コピーへ統合した。右綴じの見開きで印刷ページ番号に従う順序は直接確認する。`missingFolioAndEmptySelectionProduceNoReference` のノンブルがない場合は通常のコピーで確認し、章見出しと空選択のケースを残した。 |
| `PageViewHostTest` | `draggingEndHandleSelectsOnlyTheFirstThreeCharacters` を削除。縦書きの列をまたぐ終端ハンドルと、縮小表示での1文字移動を残した。`draggingAcrossTwoLinesSelectsCharactersInReadingOrder` は行をまたいでドラッグし、画面再作成後に選んだ文字列をコピーするところまで確認する。横書き終端だけを動かす専用シナリオは外した。 |
| `ParagraphTextTest` | `fullWidthLinesWithinParagraphAreJoined`、`englishWordsKeepTheirSpaceWhenLinesJoin`、`clearBlankLineRemainsAParagraphBoundary` は、見開きのコピー、アクセントや句読点を含む英語、改行付き引用で確認する。`oneCharacterShortEndingAndSmallBoxNoiseStayJoined`、`modestIndentAndLineSpacingStayJoinedInBothDirections`、`subCharacterIndentIsNotEnoughToSplitAParagraph`、`slightlyShortVerticalColumnStaysJoined`、`shortPreviousLineEndsParagraph`、`verticalShortColumnEndsParagraph` は、わずかにずれた列と明確に短い列を同じ縦書きのケースに入れた。`oneCharacterIndentStartsParagraphAndFollowingLineContinuesIt` は縦書きの字下げを代表に残した。`selectionAcrossJoinedLinesRetainsOriginalOffsets` は、結合と編集を経たコピーでページ番号が残ることを確認する。`columnsAndTableRowsRemainSeparate` は表の行の改行に絞った。 |
| `ReadingOrderTest` | `horizontalLinesReadFromTopToBottom` と `verticalColumnsReadFromRightToLeft` は段組みと高さのずれた縦書きを代表にした。`emptyPageHasNoText` は実画像の白紙で確認する。`rectangleSelectionIncludesIntersectingTextAndExcludesOutsideLines` は矩形の交差判定を単体で確認するため削除。OCR のノンブル分類と、引用に付くページ番号の検査を残した。`parseqDecoderStopsAtEndTokenAndKeepsRepeatedCharacters`、`parseqDecoderPreservesSupplementaryUnicode`、`parseqDecoderRemovesSpacesAroundJapanesePunctuation` は1組の入力トークンに統合した。 |
| `SettingsActivityTest` | `automaticDefaultsOnAndManualSelectionsSurviveRecreationAndToggle` を言語別設定と画面再作成のケースに統合。自動選択への切替後も手動設定が残り、NDL 選択時に Paddle 用設定が無効になることを確認する。設定画面の PNG 保存を削除した。 |
| `TextGeometryTest` | `fallsBackToTheNearestColumnCenterWhenThereIsNoInk` は無地の画像と重なる認識枠という人工的な組み合わせのため削除。実際にインクのある重複枠を残した。`rangeAcrossLinesIncludesOnlyTheRequestedCharacters` の絶対座標・内部文字位置は行をまたぐドラッグで確認する。 |
| `PrivateOcrBenchmarkTest` | `compareOriginalAndAutomaticPipelinesOnExternalImages` は別の正解ファイルを使う旧比較と採点コードの重複。`editActualUvdocResultAndRetainTheOriginalPhotograph` はホストでの補正・再 OCR と補正済み画像の復元に統合した。提供写真4枚を入力とした旧 Java 比較は当時のタグで再現できる。 |
| `SelectiveOcrBenchmarkTest` | `compareOriginalAndAutomaticPipelinesOnExternalImages` はモデル比較として残し、相対時間と誤り総数の合否判定を削除。時間と誤り数は比較用の JSON に出す。時間判定は実行環境の負荷に左右され、選択方針が同じ認識経路に合流した場合は合否から差を判断できなかった。 |

## Android 16 の端末テスト

| 対象 | 削除・統合したケースと判断 |
| --- | --- |
| `DocumentUiTest` | `languageSwitchIsSharedByCaptureAndResultScreens` はホストの言語切替へ、`openImageRecognizeAndCopyWithBundledModels` はホストの取り込みからコピーと端末の縦書き認識へ統合。`selectCharactersSwitchToTextCopyAndRestoreAfterRotation` はホストの選択から画面再作成後のコピーへ統合した。端末では操作に入る前に Activity の起動待ちで止まり、座標変換の再実装やドロワー・編集ダイアログの重複検査も外した。Android 固有のコピー制約はこのテストでは検出しなくなる。 |
| `ImageEditUiTest` / `SettingsInstrumentedTest` | `switchOriginalAndCorrectionKeepDraftsAcrossRecreation` と `manualModelAndResultTextSizePersistAcrossRecreation` を削除。ホストから同じビューと保存処理を実行し、両画像の下書き、言語別設定、文字サイズを確認する。端末でこれらの画面を個別に再作成するケースは外した。 |
| `OcrInstrumentedTest` | `bundledModelsRecognizeJapaneseAndEnglishAndHonorCrop` と `blankImageProducesNoText` を削除。`verticalJapaneseIsRotatedBeforeRecognition` は Android の ONNX Runtime で実際に縦書きが読めるケースとして、本番と同じ `readPage` を使う。白紙、横書き、トリミング結果はホストで確認する。 |
| `PaddleInstrumentedTest` | `bundledMediumReadsJapaneseOnAndroidCpu` と `bundledPaddleReadsJapaneseAndEnglishOnAndroidCpu` を削除。medium と日本語向け検出器は小さい入力で Android の JNI 実行を、英語文は OpenCV を含む認識を確認する。`bundledUvdocPreservesOutputDimensionsOnAndroidCpu` は削除。仮想化なしで20分でも終わらなかった履歴があり、同じ寸法で返ることだけを確認していた。UVDoc の実処理はホストで残した。Android 固有の UVDoc の実行失敗は通常の端末テストの対象から外れる。 |
| `CameraFlowTest` / `LocalTestRunner` | 撮影から画面に戻る実機経路を残し、スクリーンショット取得と事前の `UiAutomation` 待ち専用ランナーを削除。標準の `AndroidJUnitRunner` で実行する。 |

## 確認結果

- ホストのテストは 96 件から 58 件になり、通常実行では 57 件が成功、写真を使う任意の 1 件をスキップした。Lint と debug・Android テストの APK ビルド、固定モデルと文字表の検証も成功した。
- 端末テストは 15 件から 5 件になった。Android 16 エミュレーターでは標準ランナーで `japaneseDetectorsExecuteOnAndroidCpu` を実行し、成功した。残り 4 件の端末実行は未確認。
