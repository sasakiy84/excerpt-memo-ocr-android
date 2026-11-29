package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public final class OcrRoutingTest {
    @Test public void paddedSmallFolioMatchesWithoutMisclassifyingTheSurroundingBodyColumn() {
        OcrLine folio = new OcrLine(474, 701, 484, 709, "32", OcrLine.Kind.PAGE_NUMBER);
        assertEquals(1f, OcrRouting.categoryOverlap(new OcrLine(472, 699, 487, 711, "32"), folio), 0f);
        assertEquals(0f, OcrRouting.categoryOverlap(new OcrLine(470, 100, 492, 750, "本文"), folio), 0f);
    }
    @Test public void rectifiedVerticalColumnsStillUseNdl() {
        List<OcrLine> lines = new ArrayList<>();
        lines.add(new OcrLine(100, 150, 125, 410, "本文"));
        lines.add(new OcrLine(140, 140, 165, 420, "本文"));
        lines.add(new OcrLine(95, 60, 270, 82, "見出し"));
        assertEquals(OcrRouting.Route.NDL, OcrRouting.choose(lines, 900, true, OcrLanguage.JAPANESE));
    }
    @Test public void overlappingLongHorizontalRowsCanBeFlattenedOnce() {
        List<OcrLine> lines = new ArrayList<>();
        for (int i = 0; i < 12; i++) lines.add(new OcrLine(100, 100 + i * 25, 700, 180 + i * 25, "本文"));
        assertEquals(OcrRouting.Route.FLATTEN_PADDLE, OcrRouting.choose(lines, 900, false, OcrLanguage.JAPANESE));
    }
    @Test public void flatHorizontalRowsDoNotSpendEnergyOnUnwarping() {
        List<OcrLine> lines = new ArrayList<>();
        for (int i = 0; i < 12; i++) lines.add(new OcrLine(100, 100 + i * 40, 700, 120 + i * 40, "本文"));
        assertEquals(OcrRouting.Route.NDL, OcrRouting.choose(lines, 900, false, OcrLanguage.JAPANESE));
    }
}
