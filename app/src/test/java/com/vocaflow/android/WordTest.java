package com.vocaflow.android;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public final class WordTest {
    @Test
    public void roundTripsJsonWithStudyState() throws Exception {
        Word word = new Word(
                "study",
                "공부하다",
                "study",
                "I study every day.",
                "나는 매일 공부한다.",
                StudyState.REVIEW
        );

        JSONObject json = word.toJson();
        Word restored = Word.fromJson(json);

        assertEquals("study", restored.term);
        assertEquals("공부하다", restored.meaning);
        assertEquals("study", restored.reading);
        assertEquals("I study every day.", restored.example);
        assertEquals("나는 매일 공부한다.", restored.exampleMeaning);
        assertEquals(StudyState.REVIEW, restored.state);
    }

    @Test
    public void missingExampleMeaningDefaultsToEmptyString() {
        JSONObject json = new JSONObject()
                .put("term", "focus")
                .put("meaning", "집중하다")
                .put("reading", "focus")
                .put("example", "Focus on one card.")
                .put("state", StudyState.NEW.name());

        Word restored = Word.fromJson(json);

        assertEquals("", restored.exampleMeaning);
    }
}
