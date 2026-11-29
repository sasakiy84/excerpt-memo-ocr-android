package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import androidx.lifecycle.ViewModelProvider;
import android.widget.Toolbar;
import java.util.List;
import java.io.File;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36, qualifiers = "w411dp-h731dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class MainActivityHostTest {
    @Before public void cameraRequiresExplicitPermission() {
        var app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.CAMERA);
        app.getSharedPreferences("extraction", 0).edit().clear().commit();
        new File(app.getFilesDir(), "page.json").delete();
        new File(app.getFilesDir(), "page.png").delete();
    }

    @Test public void languageButtonIsAvailableOnCaptureAndResultScreens() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        DocumentViewModel model = new ViewModelProvider(controller.get()).get(DocumentViewModel.class);
        try {
            DocumentExtractionHostTest.awaitIdle(model); model.closePage().get(); model.setLanguage(OcrLanguage.JAPANESE);
            assertEquals(View.VISIBLE, controller.get().findViewById(R.id.camera_panel).getVisibility());
            Toolbar toolbar = controller.get().findViewById(R.id.toolbar);
            toolbar.getMenu().performIdentifierAction(5, 0);
            assertEquals(OcrLanguage.ENGLISH, model.language);
            assertEquals("English", toolbar.getMenu().findItem(5).getTitle());
            model.page = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888);
            model.allLines = List.of(new OcrLine(10, 10, 90, 30, "A local note", OcrLine.Kind.TEXT, true));
            model.setInclusions(false, false, false);
            assertTrue(toolbar.getMenu().findItem(5).isVisible());
            assertEquals("English", toolbar.getMenu().findItem(5).getTitle());
        } finally { DocumentExtractionHostTest.close(controller); }
    }

    @Test public void resultTextSizeSettingUsesDedicatedActivityAndPersistsInBothModes() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            MainActivity activity = controller.get();
            var model = new ViewModelProvider(activity).get(DocumentViewModel.class);
            DocumentExtractionHostTest.awaitIdle(model);
            model.page = Bitmap.createBitmap(100, 200, Bitmap.Config.ARGB_8888);
            model.allLines = List.of(new OcrLine(10, 10, 90, 30, "資料の文字"));
            model.textMode = false; model.setInclusions(false, false, false);
            ((Toolbar) activity.findViewById(R.id.toolbar)).getMenu().performIdentifierAction(6, 0);
            var intent = org.robolectric.Shadows.shadowOf(activity).getNextStartedActivity();
            assertEquals(SettingsActivity.class.getName(), intent.getComponent().getClassName());
            var settings = Robolectric.buildActivity(SettingsActivity.class).setup();
            ((android.widget.SeekBar) settings.get().findViewById(R.id.page_text_size)).setProgress(6);
            settings.pause().stop().destroy();
            controller.pause().resume();
            float scaled = activity.getResources().getDisplayMetrics().scaledDensity;
            assertEquals(6, ((EditText) activity.findViewById(R.id.result_text)).getTextSize() / scaled, .01f);
            controller.recreate(); activity = controller.get();
            assertEquals(6, ((EditText) activity.findViewById(R.id.result_text)).getTextSize() / scaled, .01f);
            ((android.widget.RadioGroup) activity.findViewById(R.id.mode_toggle)).check(R.id.text_mode);
            assertEquals(6, ((EditText) activity.findViewById(R.id.result_text)).getTextSize() / scaled, .01f);
        } finally {
            controller.get().getSharedPreferences("display", 0).edit().clear().commit();
            DocumentExtractionHostTest.close(controller);
        }
    }

    @Test public void modelChooserRereadsTheOpenPageAndCanReturnToAutomatic() throws Exception {
        HostOpenCv.load();
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        var model = new ViewModelProvider(activity).get(DocumentViewModel.class);
        var settings = OcrSettings.preferences(model.getApplication(), OcrLanguage.JAPANESE);
        try (var fixture = getClass().getResourceAsStream("/vertical.png")) {
            DocumentExtractionHostTest.awaitIdle(model);
            model.closePage().get();
            model.setLanguage(OcrLanguage.JAPANESE);
            var page = BitmapFactory.decodeStream(fixture);
            model.page = page;
            model.setInclusions(false, false, false);
            Button button = activity.findViewById(R.id.ocr_model_button);
            assertEquals("自動 ▾", button.getText().toString());

            button.performClick();
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            var choices = dialog.getListView();
            assertEquals("PP-OCRv6 tiny", choices.getItemAtPosition(2).toString());
            choices.performItemClick(null, 2, choices.getItemIdAtPosition(2));
            assertTrue(model.busy);
            assertFalse(button.isEnabled());
            DocumentExtractionHostTest.awaitIdle(model);
            assertTrue(model.text.contains("資料"));
            assertEquals(OcrSettings.Model.TINY, model.ocrSelection().model());
            assertFalse(model.ocrSelection().automatic());
            assertEquals("tiny ▾", button.getText().toString());

            button.performClick();
            choices = ShadowAlertDialog.getLatestAlertDialog().getListView();
            choices.performItemClick(null, 0, choices.getItemIdAtPosition(0));
            assertTrue(model.busy);
            DocumentExtractionHostTest.awaitIdle(model);
            assertTrue(model.text.contains("資料"));
            assertTrue(model.ocrSelection().automatic());
            assertEquals("自動 ▾", button.getText().toString());
        } finally {
            settings.edit().clear().commit();
            DocumentExtractionHostTest.close(controller);
        }
    }

    @Test public void narrowFooterStaysUsableAndCopyHonorsReverseTextSelection() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        try {
            MainActivity activity = controller.get();
            DocumentViewModel model = new ViewModelProvider(activity).get(DocumentViewModel.class);
            DocumentExtractionHostTest.awaitIdle(model);
            model.page = Bitmap.createBitmap(1200, 1700, Bitmap.Config.ARGB_8888);
            model.allLines = List.of(new OcrLine(80, 132, 560, 190, "地域図書館の利用調査"));
            model.setInclusions(false, false, false);
            View root = activity.findViewById(R.id.root);
            root.measure(View.MeasureSpec.makeMeasureSpec(840, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1470, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 840, 1470);
            View modes = activity.findViewById(R.id.mode_toggle);
            View modelButton = activity.findViewById(R.id.ocr_model_button);
            View readButton = activity.findViewById(R.id.read_button);
            View copyButton = activity.findViewById(R.id.copy_button);
            assertEquals(modes.getTop(), modelButton.getTop());
            assertEquals(modes.getTop(), readButton.getTop());
            assertEquals(modes.getTop(), copyButton.getTop());
            assertTrue(modes.getRight() <= modelButton.getLeft() && modelButton.getRight() <= readButton.getLeft()
                    && readButton.getRight() <= copyButton.getLeft());
            assertTrue(copyButton.getRight() <= root.getWidth());
            EditText text = activity.findViewById(R.id.result_text);
            text.setSelection(5, 0);
            activity.findViewById(R.id.copy_button).performClick();
            assertEquals("地域図書館", activity.getSystemService(ClipboardManager.class).getPrimaryClip().getItemAt(0).getText().toString());
        } finally { DocumentExtractionHostTest.close(controller); }
    }

}
