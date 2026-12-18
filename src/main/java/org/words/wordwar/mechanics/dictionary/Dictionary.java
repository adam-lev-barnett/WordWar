package org.words.wordwar.mechanics.dictionary;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Every word a move can form. The word list is read into memory once, when this class is first used:
 * WordWarApplication does that at startup, so no player's move has to wait for it.
 */
public enum Dictionary {
    INSTANCE;

    private static final Logger LOGGER = LoggerFactory.getLogger(Dictionary.class);
    private final static Set<String> allowedWords = new HashSet<>();

    // Loaded from the classpath (src/main/resources), so it's found no matter which folder the program runs from
    private static final String dictPath = "/mechanics/dictionary/wordList.txt";

    // Words the main list doesn't have. Kept apart so the main list can be replaced without losing them
    private static final String extraWordsPath = "/mechanics/dictionary/extraWords.txt";

    // Used when wordList.txt is missing or empty
    private static final Set<String> TEST_WORDS = Set.of(
            "AT", "TO", "IN", "IT", "ON", "AN", "AS", "BE",
            "CAT", "DOG", "BAT", "RAT", "HAT", "TEN", "NET", "TAN", "ANT", "ART", "CAR",
            "STAR", "RATE", "TEAR", "HEAT", "WORD", "GAME"
    );

    static {
        loadWords(dictPath);
        // Checked before the extra words load, so they can't hide a missing word list
        if (allowedWords.isEmpty()) {
            allowedWords.addAll(TEST_WORDS);
            LOGGER.warn("{} is missing or empty, so only {} test words and any extra words are valid",
                    dictPath, TEST_WORDS.size());
        }
        loadWords(extraWordsPath);
        LOGGER.info("Dictionary has {} words", allowedWords.size());
    }

    /** Adds every word in a file, one per line. A missing file adds nothing. */
    private static void loadWords(String path) {
        try (InputStream in = Dictionary.class.getResourceAsStream(path)) {
            if (in == null) return;
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String word;
            while ((word = reader.readLine()) != null) {
                word = word.trim();
                // Tiles are uppercase, so words are stored uppercase to match
                if (!word.isEmpty()) allowedWords.add(word.toUpperCase());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public boolean validateWord(String word) {
        return allowedWords.contains(word);
    }
}
