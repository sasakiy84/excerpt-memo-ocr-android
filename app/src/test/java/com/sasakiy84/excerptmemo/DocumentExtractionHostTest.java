package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.Manifest;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Looper;
import androidx.lifecycle.ViewModelProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class DocumentExtractionHostTest {
    @Before public void startWithoutSavedDocumentOrInclusions() {
        var app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.CAMERA);
        app.getSharedPreferences("extraction", 0).edit().clear().commit();
        new File(app.getFilesDir(), "page.json").delete();
        new File(app.getFilesDir(), "page.png").delete();
    }

    private static DocumentViewModel document(MainActivity activity) throws Exception {
        var model = new ViewModelProvider(activity).get(DocumentViewModel.class);
        awaitIdle(model);
        model.closePage().get();
        model.page = Bitmap.createBitmap(1000, 1000, Bitmap.Config.ARGB_8888);
        return model;
    }

    static void awaitIdle(DocumentViewModel model) throws Exception {
        long deadline = System.nanoTime() + 60_000_000_000L;
        while (System.nanoTime() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            if (!model.busy) return;
            Thread.sleep(10);
        }
        throw new AssertionError("Document work timed out");
    }

    static void close(org.robolectric.android.controller.ActivityController<MainActivity> controller) throws Exception {
        new ViewModelProvider(controller.get()).get(DocumentViewModel.class).closePage().get();
        controller.pause().stop().destroy();
    }

    @Test public void filtersDefaultOffAndTogglingImmediatelyChangesTheExcerpt() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            var model = document(controller.get());
            model.allLines = List.of(new OcrLine(100, 100, 500, 150, "本文"),
                    new OcrLine(100, 180, 500, 200, "ほんぶん", OcrLine.Kind.RUBY),
                    new OcrLine(100, 300, 500, 350, "表の値", OcrLine.Kind.TABLE),
                    new OcrLine(450, 940, 500, 980, "12", OcrLine.Kind.PAGE_NUMBER));
            model.setInclusions(model.includePageNumbers, model.includeRuby, model.includeTables);
            assertEquals("本文", model.text);
            ((android.widget.Toolbar) controller.get().findViewById(R.id.toolbar)).getMenu().performIdentifierAction(4, 0);
            android.app.Dialog options = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            options.findViewById(R.id.include_page_numbers).performClick();
            options.findViewById(R.id.include_ruby).performClick();
            options.findViewById(R.id.include_tables).performClick();
            options.dismiss();
            assertEquals("本文\nほんぶん\n表の値\n12", model.text);
            model.setInclusions(false, false, false);
            assertEquals("本文", model.text);
        } finally { close(controller); }
    }

    @Test public void copyDecoratesTheSelectedExcerptAndAppendsItsPageNumber() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        var activity = controller.get();
        var model = new ViewModelProvider(activity).get(DocumentViewModel.class);
        var prefs = QuotationFormat.preferences(model.getApplication());
        try {
            document(activity);
            model.allLines = List.of(new OcrLine(100, 100, 500, 150, "引用の一行目"),
                    new OcrLine(100, 250, 500, 300, "次の一行目"),
                    new OcrLine(450, 940, 500, 980, "１２", OcrLine.Kind.PAGE_NUMBER));
            model.setInclusions(false, false, false);
            assertTrue(prefs.edit().putString(QuotationFormat.PREFIX, "「").putString(QuotationFormat.SUFFIX, "」")
                    .putString(QuotationFormat.LINE_PREFIX, "> ").putString(QuotationFormat.LINE_SUFFIX, "!").commit());
            var editor = activity.<android.widget.EditText>findViewById(R.id.result_text);
            editor.setSelection(2, model.text.length());
            activity.findViewById(R.id.copy_button).performClick();
            var clipboard = activity.getSystemService(android.content.ClipboardManager.class);
            assertEquals("> 「の一行目!\n> 次の一行目」!（p. 12）", clipboard.getPrimaryClip().getItemAt(0).getText().toString());
            assertEquals("引用の一行目\n次の一行目", model.text);
        } finally {
            prefs.edit().clear().commit();
            close(controller);
        }
    }

    @Test public void joinedParagraphsKeepPageReferencesThroughTextCorrections() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            var model = document(controller.get());
            model.allLines = List.of(
                    new OcrLine(600, 100, 950, 120, "右の本文の前半"),
                    new OcrLine(600, 130, 950, 150, "右の本文の後半"),
                    new OcrLine(100, 100, 450, 120, "左の本文の前半"),
                    new OcrLine(100, 130, 450, 150, "左の本文の後半"),
                    new OcrLine(850, 940, 900, 980, "12", OcrLine.Kind.PAGE_NUMBER),
                    new OcrLine(100, 940, 150, 980, "13", OcrLine.Kind.PAGE_NUMBER));
            model.setInclusions(false, false, false);
            String right = "右の本文の前半右の本文の後半", left = "左の本文の前半左の本文の後半";
            assertEquals(right + "\n" + left, model.text);
            android.widget.EditText editor = controller.get().findViewById(R.id.result_text);
            editor.getText().replace(0, 1, "引用 右");
            assertEquals(left + "（p. 13）", model.forClipboard(right.length() + 4, model.text.length()));
            assertEquals("引用 " + right + "\n" + left + "（pp. 12–13）", model.forClipboard(0, 0));
            model.select(model.geometry().starts[1] + 2, model.geometry().starts[1] + 6);
            assertEquals("本文の後（p. 12）", model.forClipboard(0, 0));
        } finally { close(controller); }
    }

    @Test public void filteringAndCopyingFollowTheRecognizedOrder() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            var model = document(controller.get());
            var right = new OcrLine(200, 400, 220, 600, "右の本文");
            var left = new OcrLine(100, 50, 120, 250, "左の本文");
            var ruby = new OcrLine(230, 420, 240, 460, "みぎ", OcrLine.Kind.RUBY);
            model.allLines = List.of(right, ruby, left);
            model.setInclusions(false, true, false);
            assertEquals(List.of(right, ruby, left), model.geometry().lines);
            assertEquals("右の本文\nみぎ\n左の本文", model.text);
            int start = model.geometry().starts[2] + 2;
            model.select(start, start + 2);
            model.setInclusions(false, false, false);
            assertEquals("本文", model.text);
            assertEquals(model.geometry().starts[1] + 2, model.selectionStart);
            model.select(0, model.geometry().length());
            assertEquals("右の本文\n左の本文", model.forClipboard(0, 0));
        } finally { close(controller); }
    }

    @Test public void legacyOffsetsFollowTheSameCharactersAfterReordering() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            var model = document(controller.get());
            var right = new OcrLine(200, 150, 220, 350, "右の本文");
            var left = new OcrLine(100, 50, 120, 250, "左の本文");
            model.allLines = List.of(right, left);
            var saved = new org.json.JSONObject().put("selectionStart", 5).put("selectionEnd", 8).put("text", "右側の本");
            model.restoreSelection(saved, List.of(left, right), false);
            assertEquals("右の本", model.geometry().text.substring(model.selectionStart, model.selectionEnd));
            assertEquals("右側の本", model.text);
        } finally { close(controller); }
    }

    @Test public void openingImageAutomaticallyRunsActualBundledOcr() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            var model = new ViewModelProvider(controller.get()).get(DocumentViewModel.class);
            awaitIdle(model);
            File input = new File(RuntimeEnvironment.getApplication().getCacheDir(), "auto-ocr.png");
            try (var source = getClass().getResourceAsStream("/horizontal.png"); var output = new FileOutputStream(input)) {
                source.transferTo(output);
            }
            model.open(Uri.fromFile(input));
            assertTrue(model.busy);
            awaitIdle(model);
            assertTrue(model.status.isEmpty());
            assertEquals("資料の文字をコピーする\nAndroid 16", model.text);
            var files = model.getApplication().getFilesDir().toPath();
            assertArrayEquals(Files.readAllBytes(files.resolve("page.png")), Files.readAllBytes(files.resolve("source.png")));
            assertTrue(model.processingSeconds > 0);
            assertEquals(model.getApplication().getString(R.string.processing_seconds, model.processingSeconds),
                    ((android.widget.TextView) controller.get().findViewById(R.id.status)).getText().toString());
            controller.get().findViewById(R.id.copy_button).performClick();
            var clipboard = controller.get().getSystemService(android.content.ClipboardManager.class);
            assertEquals("資料の文字をコピーする\nAndroid 16", clipboard.getPrimaryClip().getItemAt(0).getText().toString());
        } finally { close(controller); }
    }
}
