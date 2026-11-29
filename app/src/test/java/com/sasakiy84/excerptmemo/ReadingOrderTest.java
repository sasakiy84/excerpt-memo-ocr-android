package com.sasakiy84.excerptmemo;

import static org.junit.Assert.*;
import java.util.List;
import java.nio.FloatBuffer;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@RunWith(JUnit4.class)
public final class ReadingOrderTest {
    @Test public void staggeredVerticalColumnsAndHorizontalAnnotationsKeepTheBodyOrder() {
        var left = new OcrLine(10, 10, 30, 100, "左の列");
        var right = new OcrLine(70, 200, 90, 300, "右の列");
        var ruby = new OcrLine(35, 30, 62, 40, "ひだり", OcrLine.Kind.RUBY);
        var folio = new OcrLine(35, 350, 62, 360, "51", OcrLine.Kind.PAGE_NUMBER);
        var lines = ReadingOrder.sort(List.of(left, folio, ruby, right));
        assertTrue(lines.indexOf(right) < lines.indexOf(left));
    }
    @Test public void horizontalNewspaperColumnsStayTogether() {
        var a = new OcrLine(10, 10, 200, 30, "左上");
        var b = new OcrLine(10, 40, 200, 60, "左下");
        var c = new OcrLine(260, 10, 450, 30, "右上");
        var d = new OcrLine(260, 40, 450, 60, "右下");
        assertEquals("左上\n左下\n右上\n右下", ReadingOrder.text(ReadingOrder.sort(List.of(d, b, c, a))));
    }
    @Test public void parseqDecoderKeepsCharacterTokensAndStopsAtEndOfText() {
        String[] characters = {"日", " ", "、", "𠮷", "。"};
        int[] tokens = {1, 1, 2, 3, 2, 4, 2, 5, 2, 0, 1};
        int classes = characters.length + 1;
        FloatBuffer logits = FloatBuffer.allocate(tokens.length * classes);
        for (int i = 0; i < tokens.length; i++) logits.put(i * classes + tokens[i], 1);
        assertEquals("日日、𠮷。", OcrEngine.decode(logits, tokens.length, classes, characters));
    }

    @Test public void ctcDecoderKeepsRepeatsSeparatedByBlankAndScoresOnlyEmittedCharacters() {
        FloatBuffer scores = FloatBuffer.wrap(new float[]{.99f, .005f, .005f, .1f, .8f, .1f,
                .05f, .9f, .05f, .8f, .1f, .1f, .2f, .6f, .2f, .1f, .1f, .8f});
        var result = PaddleOcr.decodeScored(scores, 6, 3, new String[]{"", "甲", "𠮷"});
        assertEquals("甲甲𠮷", result.text());
        assertEquals(.7333f, result.confidence(), .0001f);
    }
}
