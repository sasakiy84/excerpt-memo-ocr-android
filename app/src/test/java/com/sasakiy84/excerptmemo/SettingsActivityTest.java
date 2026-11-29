package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
public final class SettingsActivityTest {
    @Test public void quotationFieldsKeepTheirExactValuesAfterRecreation() {
        var controller = Robolectric.buildActivity(SettingsActivity.class).setup();
        try {
            var activity = controller.get();
            int[] ids = {R.id.quotation_prefix, R.id.quotation_suffix, R.id.quotation_line_prefix, R.id.quotation_line_suffix};
            String[] values = {"「", "」", "> ", "  "};
            for (int i = 0; i < ids.length; i++) activity.<EditText>findViewById(ids[i]).setText(values[i]);

            controller.recreate();
            activity = controller.get();
            assertEquals(new QuotationFormat("「", "」", "> ", "  "), QuotationFormat.load(activity));
            for (int i = 0; i < ids.length; i++) assertEquals(values[i], activity.<EditText>findViewById(ids[i]).getText().toString());

            activity.<EditText>findViewById(R.id.quotation_line_prefix).setText("");
            assertEquals("", QuotationFormat.load(activity).linePrefix());
        } finally {
            QuotationFormat.preferences(controller.get()).edit().clear().commit();
            controller.pause().stop().destroy();
        }
    }

    @Test public void languageTabsKeepIndependentModelsAndSelectedLanguageAfterRecreation() {
        var controller = Robolectric.buildActivity(SettingsActivity.class).setup();
        try {
            var activity = controller.get();
            var tabs = (android.widget.RadioGroup) activity.findViewById(R.id.model_language_japanese).getParent();
            tabs.check(R.id.model_language_japanese);
            assertFalse(activity.findViewById(R.id.detection_model).isEnabled());
            ((Switch) activity.findViewById(R.id.automatic_model)).setChecked(false);
            ((Spinner) activity.findViewById(R.id.detection_model)).setSelection(OcrSettings.Model.MEDIUM.ordinal());
            ShadowLooper.idleMainLooper();
            ((Spinner) activity.findViewById(R.id.recognition_model)).setSelection(1);
            ((Switch) activity.findViewById(R.id.flatten_model)).setChecked(true);
            tabs.check(R.id.model_language_english); ShadowLooper.idleMainLooper();
            assertTrue(((Switch) activity.findViewById(R.id.automatic_model)).isChecked());
            ((Switch) activity.findViewById(R.id.automatic_model)).setChecked(false);
            ((Spinner) activity.findViewById(R.id.detection_model)).setSelection(OcrSettings.Model.SMALL.ordinal());
            ShadowLooper.idleMainLooper();
            controller.recreate(); activity = controller.get(); ShadowLooper.idleMainLooper();
            assertTrue(((android.widget.RadioButton) activity.findViewById(R.id.model_language_english)).isChecked());
            assertEquals(new OcrSettings.Selection(false, OcrSettings.Model.SMALL, false, false),
                    OcrSettings.load(activity, OcrLanguage.ENGLISH));
            ((android.widget.RadioGroup) activity.findViewById(R.id.model_language_japanese).getParent()).check(R.id.model_language_japanese);
            ShadowLooper.idleMainLooper();
            var automatic = (Switch) activity.findViewById(R.id.automatic_model);
            automatic.setChecked(true);
            assertFalse(activity.findViewById(R.id.detection_model).isEnabled());
            automatic.setChecked(false);
            assertEquals(new OcrSettings.Selection(false, OcrSettings.Model.MEDIUM, true, true),
                    OcrSettings.load(activity, OcrLanguage.JAPANESE));
            ((Spinner) activity.findViewById(R.id.detection_model)).setSelection(OcrSettings.Model.NDL.ordinal());
            ShadowLooper.idleMainLooper();
            assertFalse(activity.findViewById(R.id.recognition_model).isEnabled());
            assertFalse(activity.findViewById(R.id.flatten_model).isEnabled());
        } finally { clear(controller.get()); controller.pause().stop().destroy(); }
    }
    @Test public void existingSharedModelSettingsMigrateWithoutLinkingLanguages() {
        var context = org.robolectric.RuntimeEnvironment.getApplication();
        try {
            context.getSharedPreferences("ocr", 0).edit().putBoolean("automatic", false).putString("model", "MEDIUM").commit();
            var japanese = OcrSettings.load(context, OcrLanguage.JAPANESE);
            assertFalse(japanese.automatic()); assertEquals(OcrSettings.Model.MEDIUM, japanese.model());
            assertEquals(japanese, OcrSettings.load(context, OcrLanguage.ENGLISH));
            OcrSettings.preferences(context, OcrLanguage.ENGLISH).edit().putBoolean("automatic", true).commit();
            assertFalse(OcrSettings.load(context, OcrLanguage.JAPANESE).automatic());
            assertTrue(OcrSettings.load(context, OcrLanguage.ENGLISH).automatic());
        } finally { clear(context); }
    }
    private static void clear(android.content.Context context) {
        for (String name : new String[]{"ocr", "ocr_ja", "ocr_en"}) context.getSharedPreferences(name, 0).edit().clear().commit();
    }
}
