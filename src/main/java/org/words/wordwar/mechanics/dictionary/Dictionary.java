package org.words.wordwar.mechanics.dictionary;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

public enum Dictionary {
    INSTANCE;
    private final static Set<String> allowedWords = new HashSet<>();

    // Loaded from the classpath (src/main/resources), so it's found no matter which folder the program runs from
    private static final String dictPath = "/mechanics/dictionary/wordList.txt";

    // Used when wordList.txt is missing or empty
    private static final Set<String> TEST_WORDS = Set.of(
            "AT", "TO", "IN", "IT", "ON", "AN", "AS", "BE",
            "CAT", "DOG", "BAT", "RAT", "HAT", "TEN", "NET", "TAN", "ANT", "ART", "CAR",
            "STAR", "RATE", "TEAR", "HEAT", "WORD", "GAME"
    );

    static {
        try (InputStream in = Dictionary.class.getResourceAsStream(dictPath)) {
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String word;
                while ((word = reader.readLine()) != null) {
                    word = word.trim();
                    // Tiles are uppercase, so words are stored uppercase to match
                    if (!word.isEmpty()) allowedWords.add(word.toUpperCase());
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if (allowedWords.isEmpty()) allowedWords.addAll(TEST_WORDS);
    }

    public boolean validateWord(String word) {
        return allowedWords.contains(word);
    }
}
