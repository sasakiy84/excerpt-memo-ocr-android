package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public final class ParagraphTextTest {
    private static OcrLine h(float start, float end, float y, String text) { return new OcrLine(start, y, end, y + 20, text); }
    private static OcrLine v(float start, float end, float x, String text) { return new OcrLine(x, start, x + 20, end, text); }
    private static String joined(List<OcrLine> lines) { return ParagraphText.extract(lines, 0, ReadingOrder.text(lines).length()).text(); }
    @Test public void japaneseFullWidthNumbersStayJoined() {
        assertEquals("２０２５年", joined(List.of(h(0, 200, 0, "２０２"), h(0, 200, 30, "５年"))));
    }
    @Test public void englishWordsKeepSpacesAndAccentedLettersAcrossLineBreaks() {
        assertEquals("A café keeps ideas", joined(List.of(h(0, 200, 0, "A café"), h(0, 200, 30, "keeps ideas"))));
        assertEquals("A quote” continues here", joined(List.of(h(0, 200, 0, "A quote”"), h(0, 200, 30, "continues here"))));
        assertEquals("well-known", joined(List.of(h(0, 200, 0, "well-"), h(0, 200, 30, "known"))));
    }
    @Test public void verticalColumnsUseTopIndentAndBottomLineEnd() {
        assertEquals("あいうえおかきくけこ\nさしすせそたちつてとなにぬねのはひふへ", joined(List.of(v(0,200,100,"あいうえおかきくけこ"), v(20,200,70,"さしすせそたちつて"), v(0,200,40,"となにぬねのはひふへ"))));
    }
    @Test public void onlyAClearlyShortColumnEndsTheParagraph() {
        assertEquals("あいうえおかきくけこさしすせそたちつてなにぬねの\nはひふへほまみむめも", joined(List.of(
                v(0, 200, 140, "あいうえおかきくけこ"), v(8, 188, 110, "さしすせそたちつて"),
                v(0, 100, 80, "なにぬねの"), v(0, 200, 50, "はひふへほまみむめも"))));
    }
    @Test public void overlappingSlantedColumnsJoinWithinThePage() {
        var right = new OcrLine(100, 0, 165, 200, "あいうえおかきくけこ");
        var left = new OcrLine(70, 0, 135, 200, "さしすせそたちつてと");
        var stripes = Map.of(right, new VerticalInkGeometry.Stripe(110, 150, 10),
                left, new VerticalInkGeometry.Stripe(80, 120, 10));
        var lines = List.of(right, left);
        assertEquals(right.text() + left.text(), ParagraphText.extract(lines, 0, 21, stripes, Float.NaN).text());
        assertEquals(right.text() + "\n" + left.text(), ParagraphText.extract(lines, 0, 21, stripes, 115).text());
    }
    @Test public void adjacentTableRowsStayOnSeparateLines() {
        assertEquals("項目\n数値", joined(List.of(new OcrLine(0,0,200,20,"項目",OcrLine.Kind.TABLE),new OcrLine(0,30,200,50,"数値",OcrLine.Kind.TABLE))));
    }
}
