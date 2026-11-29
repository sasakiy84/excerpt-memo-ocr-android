package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class OcrHostTest {
    private static Bitmap fixture(String name) throws Exception {
        try (InputStream input = OcrHostTest.class.getResourceAsStream("/" + name)) {
            assertNotNull(input);
            return BitmapFactory.decodeStream(input);
        }
    }

    @Test public void nativeEngineReadsVerticalJapanese() throws Exception {
        try (OcrEngine engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            Bitmap page = fixture("vertical.png");
            try {
                var result = engine.readPage(page, false, new AtomicBoolean(), (stage, done, total) -> {});
                assertEquals("ndl", result.workflow());
                assertEquals("資料の文字を読む", ReadingOrder.text(result.lines()));
                assertTrue(result.lines().get(0).vertical());
            } finally { page.recycle(); }
        }
    }

    @Test public void nativeEngineReturnsNoTextForBlankPage() throws Exception {
        try (OcrEngine engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            Bitmap blank = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888);
            blank.eraseColor(Color.WHITE);
            try {
                assertTrue(engine.readPage(blank, false, new AtomicBoolean(), (stage, done, total) -> {}).lines().isEmpty());
            } finally { blank.recycle(); }
        }
    }

    @Test public void detectorLoadsFromAssetsAndRemovesLegacyModelCopies() throws Exception {
        var context = RuntimeEnvironment.getApplication();
        var legacy = context.getNoBackupFilesDir().toPath().resolve("models-v1.3.0");
        Files.createDirectories(legacy);
        Files.write(legacy.resolve("deim-s-1024x1024.onnx"), new byte[]{0});

        try (var engine = new OcrEngine(context)) {
            engine.prepareDetector();
            assertFalse(Files.exists(legacy));
        }
    }

    @Test public void manualPaddleDetectsLayoutOnceAfterCorrection() throws Exception {
        var page = fixture("horizontal.png");
        var stages = new ArrayList<OcrEngine.Stage>();
        try (var engine = new OcrEngine(RuntimeEnvironment.getApplication())) {
            var selection = new OcrSettings.Selection(false, OcrSettings.Model.TINY, false, true);
            var result = engine.readPage(page, false, OcrLanguage.JAPANESE, selection, new AtomicBoolean(),
                    (stage, done, total) -> stages.add(stage));
            try {
                assertTrue(result.rectified());
                assertEquals(1, stages.stream().filter(stage -> stage == OcrEngine.Stage.NDL_DETECTION).count());
            } finally {
                if (result.image() != page) result.image().recycle();
            }
        } finally {
            page.recycle();
        }
    }
}
