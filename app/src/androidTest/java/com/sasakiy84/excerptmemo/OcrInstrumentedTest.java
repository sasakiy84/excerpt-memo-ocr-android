package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class OcrInstrumentedTest {
    @Test(timeout = 600000) public void bundledNdlReadsVerticalJapaneseOnAndroidCpu() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Bitmap page = Bitmap.createBitmap(800, 1000, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(page); canvas.drawColor(Color.WHITE);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setColor(Color.BLACK); paint.setTextSize(64);
        String phrase = "資料の文字を読む";
        for (int i = 0; i < phrase.length(); i++) canvas.drawText(phrase.substring(i, i + 1), 500, 120 + i * 70, paint);
        try (OcrEngine engine = new OcrEngine(context)) {
            var result = engine.readPage(page, false, new AtomicBoolean(), (stage, done, total) -> {});
            assertTrue(ReadingOrder.text(result.lines()).contains("資料"));
            assertTrue(result.lines().stream().anyMatch(OcrLine::vertical));
        } finally { page.recycle(); }
    }
}
