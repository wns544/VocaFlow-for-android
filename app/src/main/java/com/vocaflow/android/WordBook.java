package com.vocaflow.android;

import java.util.List;

final class WordBook {
    final String id;
    String name;
    final List<Word> words;

    WordBook(String id, String name, List<Word> words) {
        this.id = id;
        this.name = name;
        this.words = words;
    }
}
