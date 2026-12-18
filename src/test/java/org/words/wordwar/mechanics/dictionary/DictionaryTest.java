package org.words.wordwar.mechanics.dictionary;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DictionaryTest {

    /** All 107 two-letter words in the North American tournament list (NASPA Word List 2023), which NYT Crossplay's list is based on. */
    private static final Set<String> TWO_LETTER_WORDS = Set.of((
                "AA AB AD AE AG AH AI AL AM AN AR AS AT AW AX AY BA BE BI BO BY DA DE DO ED EF EH "
                + "EL EM EN ER ES ET EW EX FA FE GI GO HA HE HI HM HO ID IF IN IS IT JO KA KI LA LI "
                + "LO MA ME MI MM MO MU MY NA NE NO NU OD OE OF OH OI OK OM ON OP OR OS OW OX OY PA "
                + "PE PI PO QI RE SH SI SO TA TE TI TO UH UM UN UP US UT WE WO XI XU YA YE YO ZA").split(" "));

    @Test
    void validateWord_usesTheWordList() {
        // Not one of the fallback test words, so this fails if wordList.txt is missing or empty
        assertTrue(Dictionary.INSTANCE.validateWord("QUIXOTIC"));
    }

    /** Every two-letter combination, so this catches both missing words and ones that shouldn't be there. */
    @Test
    void validateWord_acceptsExactlyTheTwoLetterWords() {
        Set<String> accepted = new HashSet<>();
        for (char first = 'A'; first <= 'Z'; first++) {
            for (char second = 'A'; second <= 'Z'; second++) {
                String word = "" + first + second;
                if (Dictionary.INSTANCE.validateWord(word)) accepted.add(word);
            }
        }
        assertEquals(TWO_LETTER_WORDS, accepted);
    }

    @Test
    void validateWord_acceptsPluralsOfTheExtraWords() {
        for (String word : Set.of("DAS", "FES", "GIS", "KIS", "POS", "QIS", "TES", "ZAS")) {
            assertTrue(Dictionary.INSTANCE.validateWord(word), word);
        }
    }

    @Test
    void validateWord_rejectsNonWords() {
        assertFalse(Dictionary.INSTANCE.validateWord("CA"));
        assertFalse(Dictionary.INSTANCE.validateWord(""));
    }
}
