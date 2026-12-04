package org.words.wordwar.tiles;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Blank tiles: creating, converting to a chosen letter, and reverting. */
public class TileFactoryTest {

    @Test
    void createBlank_holdsBlankLetterAndScoresZero() throws Exception {
        LetterTile blank = TileFactory.createLetterTile(TileFactory.BLANK);

        assertEquals(TileFactory.BLANK, blank.getLetter());
        assertEquals(0, blank.getPointValue());
    }

    @Test
    void space_isNotATile() {
        assertThrows(Exception.class, () -> TileFactory.createLetterTile(' '));
    }

    @Test
    void convertBlank_setsUppercaseLetterOnSameTile() throws Exception {
        LetterTile blank = TileFactory.createLetterTile(TileFactory.BLANK);

        LetterTile converted = TileFactory.convertBlank(blank, 'q');

        assertSame(blank, converted);
        assertEquals('Q', blank.getLetter());
        assertEquals(0, blank.getPointValue());
    }

    @Test
    void convertBlank_nonBlankTile_unchanged() throws Exception {
        LetterTile a = TileFactory.createLetterTile('A');

        TileFactory.convertBlank(a, 'Z');

        assertEquals('A', a.getLetter());
        assertEquals(1, a.getPointValue());
    }

    @Test
    void revertBlank_convertedBlank_becomesBlankAgain() throws Exception {
        LetterTile blank = TileFactory.createLetterTile(TileFactory.BLANK);
        TileFactory.convertBlank(blank, 'E');

        TileFactory.revertBlank(blank);

        assertEquals(TileFactory.BLANK, blank.getLetter());
        assertEquals(0, blank.getPointValue());
    }

    @Test
    void revertBlank_ordinaryTile_unchanged() throws Exception {
        LetterTile e = TileFactory.createLetterTile('E');

        TileFactory.revertBlank(e);

        assertEquals('E', e.getLetter());
    }

    @Test
    void revertedBlank_canBeConvertedAgain() throws Exception {
        LetterTile blank = TileFactory.createLetterTile(TileFactory.BLANK);
        TileFactory.convertBlank(blank, 'E');
        TileFactory.revertBlank(blank);

        TileFactory.convertBlank(blank, 'S');

        assertEquals('S', blank.getLetter());
    }
}
