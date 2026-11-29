package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class PaddleInstrumentedTest {
    @Test(timeout = 600000) public void japaneseDetectorsExecuteOnAndroidCpu() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (OcrEngine engine = new OcrEngine(context);
             var input = ai.onnxruntime.OnnxTensor.createTensor(ai.onnxruntime.OrtEnvironment.getEnvironment(), java.nio.FloatBuffer.wrap(new float[3 * 32 * 32]), new long[]{1, 3, 32, 32})) {
            for (String model : new String[]{PaddleOcr.TINY_DETECTOR, PaddleOcr.MEDIUM_DETECTOR}) {
                var session = engine.session(model);
                try (var output = session.run(java.util.Map.of(session.getInputNames().iterator().next(), input))) {
                    var tensor = (ai.onnxruntime.OnnxTensor)output.get(0);
                    assertTrue(Float.isFinite(tensor.getFloatBuffer().get(0)));
                }
            }
        }
    }

    @Test(timeout = 600000) public void bundledSmallReadsAnEnglishSentenceOnAndroidCpu() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Bitmap image = Bitmap.createBitmap(600, 200, Bitmap.Config.ARGB_8888);
        var canvas = new android.graphics.Canvas(image); canvas.drawColor(android.graphics.Color.WHITE);
        var ink = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ink.setColor(android.graphics.Color.BLACK); ink.setTextSize(36);
        canvas.drawText("Read, select and copy.", 40, 100, ink);
        try (OcrEngine engine = new OcrEngine(context)) {
            // Runs Android OpenCV and ONNX Runtime together.
            var paddle = new PaddleOcr(context, engine::session, PaddleOcr.Policy.SMALL);
            var lines = paddle.read(image, new AtomicBoolean(), (stage, done, total) -> {}, true);
            assertEquals("Read, select and copy.", ReadingOrder.text(lines));
        } finally { image.recycle(); }
    }

    @Test(timeout = 1200000) public void bundledMediumExecutesOnAndroidCpu() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (OcrEngine engine = new OcrEngine(context);
             var input = ai.onnxruntime.OnnxTensor.createTensor(ai.onnxruntime.OrtEnvironment.getEnvironment(), java.nio.FloatBuffer.wrap(new float[3 * 48 * 32]), new long[]{1, 3, 48, 32})) {
            var session = engine.session(PaddleOcr.MEDIUM);
            try (var output = session.run(java.util.Map.of(session.getInputNames().iterator().next(), input))) {
                var tensor = (ai.onnxruntime.OnnxTensor)output.get(0);
                assertTrue(Float.isFinite(tensor.getFloatBuffer().get(0)));
            }
        }
    }

}
