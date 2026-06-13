package com.vocaflow.android;

enum StudyState {
    NEW("새 단어"),
    MEMORIZED("외움"),
    REVIEW("다시 보기");

    final String label;

    StudyState(String label) {
        this.label = label;
    }
}
