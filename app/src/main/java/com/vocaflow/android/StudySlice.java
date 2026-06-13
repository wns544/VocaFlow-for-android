package com.vocaflow.android;

import java.util.List;

final class StudySlice {
    final WordBook book;
    final int index;
    final List<Word> words;

    StudySlice(WordBook book, int index, List<Word> words) {
        this.book = book;
        this.index = index;
        this.words = words;
    }
}
