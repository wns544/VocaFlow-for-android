package com.vocaflow.android;

import java.util.ArrayList;
import java.util.List;

final class CsvWordParser {
    private CsvWordParser() {
    }

    static List<Word> words(String content) {
        List<Word> words = new ArrayList<>();
        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            List<String> columns = parseLine(line);
            if (columns.size() < 3) continue;
            String term = columns.get(0).trim();
            if ("term".equalsIgnoreCase(term) || "word".equalsIgnoreCase(term) || "단어".equals(term)) continue;
            String meaning = columns.get(1).trim();
            String reading = columns.get(2).trim();
            if (term.isEmpty() || meaning.isEmpty() || reading.isEmpty()) continue;
            String example = columns.size() > 3 ? columns.get(3).trim() : "";
            String exampleMeaning = columns.size() > 4 ? columns.get(4).trim() : "";
            words.add(new Word(
                    term,
                    meaning,
                    reading,
                    example,
                    exampleMeaning,
                    StudyState.NEW
            ));
        }
        return words;
    }

    static List<String> parseLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuote && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuote = !inQuote;
                }
            } else if (c == ',' && !inQuote) {
                columns.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        columns.add(current.toString());
        return columns;
    }
}
