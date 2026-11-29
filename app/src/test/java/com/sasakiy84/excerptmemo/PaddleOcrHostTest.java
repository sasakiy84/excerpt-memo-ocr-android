package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class PaddleOcrHostTest {
    @BeforeClass public static void loadHostCpuOpenCv() { HostOpenCv.load(); }
    @Test public void englishPageUsesPaddleAndPreservesWordsAndPunctuation() throws Exception {
        Bitmap image = Bitmap.createBitmap(1500, 500, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(image); canvas.drawColor(android.graphics.Color.WHITE);
        android.graphics.Paint ink = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ink.setColor(android.graphics.Color.BLACK); ink.setTextSize(48);
        String[] truth = {"A local library keeps ideas within reach.", "Read the page, choose a passage, and copy it.", "Offline recognition protects private notes."};
        for (int i = 0; i < truth.length; i++) canvas.drawText(truth[i], 60, 100 + i * 110, ink);
        try (OcrEngine engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            var result = engine.readPage(image, false, OcrLanguage.ENGLISH, new AtomicBoolean(),
                    (stage, done, total) -> {});
            assertEquals("paddle-english", result.workflow());
            assertEquals(String.join("\n", truth), ReadingOrder.text(result.lines()));
            assertTrue(result.lines().stream().noneMatch(OcrLine::vertical));
        } finally { image.recycle(); }
    }

    @Test public void manualMediumReadsVerticalJapanese() throws Exception {
        try (var input = getClass().getResourceAsStream("/vertical.png"); OcrEngine engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            Bitmap image = BitmapFactory.decodeStream(input);
            try {
                var stages = new ArrayList<OcrEngine.Stage>();
                var selection = new OcrSettings.Selection(false, OcrSettings.Model.MEDIUM, true, false);
                var result = engine.readPage(image, false, OcrLanguage.JAPANESE, selection, new AtomicBoolean(),
                        (stage, done, total) -> stages.add(stage));
                assertTrue(stages.contains(OcrEngine.Stage.PADDLE_MEDIUM_DETECTION));
                assertEquals("資料の文字を読む", ReadingOrder.text(result.lines()));
            } finally { image.recycle(); }
        }
    }
    @Test public void rereadingRectifiedPageKeepsPaddleRecognitionWithoutAnotherWarp() throws Exception {
        try (var input = getClass().getResourceAsStream("/horizontal.png"); OcrEngine engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            Bitmap image = BitmapFactory.decodeStream(input);
            try {
                var stages = new ArrayList<OcrEngine.Stage>();
                var result = engine.readPage(image, true, new AtomicBoolean(), (stage, done, total) -> stages.add(stage));
                assertFalse(stages.contains(OcrEngine.Stage.UVDOC));
                assertFalse(result.rectified());
                assertEquals("paddle-medium-det", result.workflow());
                assertEquals("資料の文字をコピーする\nAndroid 16", ReadingOrder.text(result.lines()));
            } finally { image.recycle(); }
        }
    }
}
