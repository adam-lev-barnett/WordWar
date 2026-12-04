package org.words.wordwar.tiles;

import org.junit.jupiter.api.Test;
import org.words.wordwar.player.Player;
import org.words.wordwar.user.User;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** LetterBag: its contents, tile count, drawing and returning. */
public class LetterBagTest {

    private static Player newPlayer() {
        return new Player(new User("alice", "pw"));
    }

    /** Draws every tile out of the bag. */
    private static List<LetterTile> drawAll(LetterBag bag) {
        List<LetterTile> drawn = new ArrayList<>();
        Player sink = newPlayer();
        while (!bag.isEmpty()) {
            sink.getHand().clear();
            bag.drawTiles(sink);
            drawn.addAll(sink.getHand());
        }
        return drawn;
    }

    @Test
    void newBag_holds100Tiles() {
        assertEquals(100, new LetterBag().getTileCount());
    }

    @Test
    void newBag_holdsThreeBlanks() {
        long blanks = drawAll(new LetterBag()).stream().filter(t -> t.getLetter() == TileFactory.BLANK).count();

        assertEquals(3, blanks);
    }

    @Test
    void drawTiles_fillsHandToSevenAndLowersCount() {
        LetterBag bag = new LetterBag();
        Player player = newPlayer();

        bag.drawTiles(player);

        assertEquals(LetterBag.MAX_TILES, player.getHand().size());
        assertEquals(100 - LetterBag.MAX_TILES, bag.getTileCount());
    }

    @Test
    void drawTiles_fewerLeftThanNeeded_drawsWhatsLeft() {
        LetterBag bag = new LetterBag();
        Player sink = newPlayer();
        // 100 = 14 x 7 + 2: leave 2 tiles in the bag
        for (int i = 0; i < 14; i++) {
            sink.getHand().clear();
            bag.drawTiles(sink);
        }
        Player player = newPlayer();

        bag.drawTiles(player);

        assertEquals(2, player.getHand().size());
        assertTrue(bag.isEmpty());
    }

    @Test
    void drawTiles_emptyBag_returnsFalse() {
        LetterBag bag = new LetterBag();
        drawAll(bag);

        assertEquals(0, bag.getTileCount());
        assertFalse(bag.drawTiles(newPlayer()));
    }

    @Test
    void returnTile_raisesCount() throws Exception {
        LetterBag bag = new LetterBag();
        Player player = newPlayer();
        bag.drawTiles(player);

        bag.returnTile(List.of(player.getHand().get(0), player.getHand().get(1)));

        assertEquals(100 - LetterBag.MAX_TILES + 2, bag.getTileCount());
    }
}
