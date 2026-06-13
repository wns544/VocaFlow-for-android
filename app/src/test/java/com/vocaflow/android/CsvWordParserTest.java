package com.vocaflow.android;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public final class CsvWordParserTest {
    @Test
    public void parsesHeaderAndRequiredColumns() {
        String csv = "term,meaning,reading,example,exampleMeaning\n"
                + "apple,사과,apple,I eat an apple.,나는 사과를 먹는다.";

        List<Word> words = CsvWordParser.words(csv);

        assertEquals(1, words.size());
        assertEquals("apple", words.get(0).term);
        assertEquals("사과", words.get(0).meaning);
        assertEquals("apple", words.get(0).reading);
        assertEquals("I eat an apple.", words.get(0).example);
        assertEquals("나는 사과를 먹는다.", words.get(0).exampleMeaning);
        assertEquals(StudyState.NEW, words.get(0).state);
    }

    @Test
    public void keepsCommasInsideQuotedColumns() {
        List<String> columns = CsvWordParser.parseLine("term,\"뜻, 보충\",reading,\"hello, world\"");

        assertEquals(4, columns.size());
        assertEquals("뜻, 보충", columns.get(1));
        assertEquals("hello, world", columns.get(3));
    }

    @Test
    public void supportsEscapedQuotesInsideQuotedColumns() {
        List<String> columns = CsvWordParser.parseLine("word,\"say \"\"hello\"\"\",reading");

        assertEquals("say \"hello\"", columns.get(1));
    }
}
