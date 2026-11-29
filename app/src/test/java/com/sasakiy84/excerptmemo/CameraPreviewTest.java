package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import android.graphics.Matrix;
import android.graphics.RectF;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public final class CameraPreviewTest {
    @Test public void textureCorrectionKeepsTheBufferBoundsWhileRotatingPixels() {
        Matrix matrix = CameraPreview.textureCorrection(1280, 960, -90);
        RectF bounds = new RectF(); matrix.mapRect(bounds, new RectF(0, 0, 1280, 960));
        assertEquals(0, bounds.left, .001f); assertEquals(0, bounds.top, .001f);
        assertEquals(1280, bounds.right, .001f); assertEquals(960, bounds.bottom, .001f);
        float[] point = {0, 0}; matrix.mapPoints(point);
        assertEquals(0, point[0], .001f); assertEquals(960, point[1], .001f);
    }
    @Test public void offCenterSensorPointMatchesTheRotatedMirroredPreview() {
        Matrix display = CameraPreview.transform(1280, 960, new RectF(200, 100, 800, 500), 90, true, 300, 600);
        float[] point = {440, 220};
        display.mapPoints(point);
        assertArrayEquals(new float[]{70, 240}, point, .001f);
    }
}
