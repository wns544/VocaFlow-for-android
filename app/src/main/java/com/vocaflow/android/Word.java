package com.vocaflow.android;

import org.json.JSONException;
import org.json.JSONObject;

final class Word {
    final String term;
    final String meaning;
    final String reading;
    final String example;
    final String exampleMeaning;
    StudyState state;

    Word(String term, String meaning, String reading, String example, String exampleMeaning, StudyState state) {
        this.term = term;
        this.meaning = meaning;
        this.reading = reading;
        this.example = example == null ? "" : example;
        this.exampleMeaning = exampleMeaning == null ? "" : exampleMeaning;
        this.state = state;
    }

    JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("term", term);
        object.put("meaning", meaning);
        object.put("reading", reading);
        object.put("example", example);
        object.put("exampleMeaning", exampleMeaning);
        object.put("state", state.name());
        return object;
    }

    static Word fromJson(JSONObject object) {
        return new Word(
                object.optString("term"),
                object.optString("meaning"),
                object.optString("reading"),
                object.optString("example"),
                object.optString("exampleMeaning"),
                StudyState.valueOf(object.optString("state", StudyState.NEW.name()))
        );
    }
}
