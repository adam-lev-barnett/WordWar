package game;

import exceptions.EmptyBagException;
import exceptions.InvalidMoveException;
import exceptions.InvalidPointValueException;
import exceptions.InvalidTileException;
import mechanics.dictionary.Dictionary;
import mechanics.pieceplacement.Direction;
import mechanics.turn.PlacedTile;
import mechanics.turn.Submission;
import org.junit.Before;
import org.junit.Test;
import player.Player;
import tiles.LetterTile;
import tiles.TileFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class GameTest {

    private Player p1;
    private Player p2;
    private Game game;

    @Before
    public void setUp() {
        Dictionary.INSTANCE.addWords(Arrays.asList("CAT", "CATS", "AT", "TO", "DOG", "IN", "PIN"));
        p1 = new Player("Alice");
        p2 = new Player("Bob");
        game = new Game(p1, p2);
    }

    private List<LetterTile> makeTiles(String letters) {
        List<LetterTile> tiles = new ArrayList<>();
        for (char c : letters.toCharArray()) {
            try {
                tiles.add(TileFactory.createLetterTile(c));
            } catch (InvalidTileException | InvalidPointValueException e) {
                throw new RuntimeException(e);
            }
        }
        return tiles;
    }

    private LetterTile makeTile(char letter) {
        try {
            return TileFactory.createLetterTile(letter);
        } catch (InvalidTileException | InvalidPointValueException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testInitialGameStateAndHands() {
        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(7, p1.getHand().size());
        assertEquals(7, p2.getHand().size());
        assertEquals(0, game.getP1Score());
        assertEquals(0, game.getP2Score());
        assertEquals(0, game.getConsecutivePasses());
        assertFalse(game.isGameOver());
    }

    @Test
    public void testValidMoveReplenishesHandAndSwitchesTurn() {
        // Set p1's hand with specific tiles
        p1.getHand().clear();
        p1.addTilesToHand(makeTiles("CATXXXX"));

        Submission submission = new Submission(makeTiles("CAT"), 7, 6, Direction.HORIZONTAL);
        int score = game.playTurn(submission);

        assertTrue(score > 0);
        assertEquals(score, game.getP1Score());
        assertEquals(p2, game.getCurrentPlayer());
        // Hand should have been replenished back to 7
        assertEquals(7, p1.getHand().size());
        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    public void testInvalidMoveRestoresTilesToHand() {
        p1.getHand().clear();
        List<LetterTile> initialTiles = makeTiles("CATXXXX");
        p1.addTilesToHand(initialTiles);

        // Invalid placement: off-center on first turn
        Submission offCenter = new Submission(makeTiles("CAT"), 0, 0, Direction.HORIZONTAL);

        try {
            game.playTurn(offCenter);
            fail("Expected InvalidMoveException");
        } catch (InvalidMoveException e) {
            // Expected
        }

        // Tiles must be returned back to player's hand
        assertEquals(7, p1.getHand().size());
        assertTrue(p1.hasTiles(makeTiles("CAT")));
        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(0, game.getP1Score());
    }

    @Test
    public void testMoveFailsIfPlayerLacksTiles() {
        p1.getHand().clear();
        p1.addTilesToHand(makeTiles("ZZZZZZZ"));

        Submission submission = new Submission(makeTiles("CAT"), 7, 6, Direction.HORIZONTAL);
        try {
            game.playTurn(submission);
            fail("Expected InvalidMoveException");
        } catch (InvalidMoveException e) {
            // Expected
        }

        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(7, p1.getHand().size());
    }

    @Test
    public void testPassTurn() {
        assertEquals(p1, game.getCurrentPlayer());
        game.passTurn();

        assertEquals(p2, game.getCurrentPlayer());
        assertEquals(1, game.getConsecutivePasses());

        game.passTurn();
        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(2, game.getConsecutivePasses());
    }

    @Test
    public void testSixConsecutivePassesEndsGame() {
        for (int i = 0; i < 6; i++) {
            assertFalse(game.isGameOver());
            game.passTurn();
        }
        assertTrue(game.isGameOver());

        try {
            game.passTurn();
            fail("Expected InvalidMoveException because game is over");
        } catch (InvalidMoveException e) {
            // Expected
        }
    }

    @Test
    public void testReplaceTilesEndsTurn() {
        p1.getHand().clear();
        p1.addTilesToHand(makeTiles("ABCDEFG"));

        List<LetterTile> toReplace = makeTiles("AB");
        game.replaceTiles(toReplace);

        // Turn should have switched to p2
        assertEquals(p2, game.getCurrentPlayer());
        // p1 hand should still have 7 tiles
        assertEquals(7, p1.getHand().size());
        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    public void testReplaceTilesFailsIfPlayerLacksTiles() {
        p1.getHand().clear();
        p1.addTilesToHand(makeTiles("ABCDEFG"));

        List<LetterTile> notInHand = makeTiles("ZZ");
        try {
            game.replaceTiles(notInHand);
            fail("Expected InvalidMoveException");
        } catch (InvalidMoveException e) {
            // Expected
        }

        // Still p1's turn
        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(7, p1.getHand().size());
    }

    @Test
    public void testPlayTurnWithInBetweenTile() {
        Dictionary.INSTANCE.addWord("FAR");
        // Turn 1: Alice places CAT across center
        p1.getHand().clear();
        p1.addTilesToHand(makeTiles("CATXXXX"));
        game.playTurn(new Submission(makeTiles("CAT"), 7, 6, Direction.HORIZONTAL));

        // Turn 2: Bob bridges existing 'A' at (7, 7) to place 'F' at (6, 7) and 'R' at (8, 7) -> "FAR"
        assertEquals(p2, game.getCurrentPlayer());
        p2.getHand().clear();
        p2.addTilesToHand(makeTiles("FRYYYYY"));

        List<PlacedTile> placements = Arrays.asList(
                new PlacedTile(makeTile('F'), 6, 7),
                new PlacedTile(makeTile('R'), 8, 7)
        );
        Submission bridgeTurn = new Submission(placements);

        int score = game.playTurn(bridgeTurn);
        assertTrue(score > 0);
        assertEquals(score, game.getP2Score());
        assertEquals(p1, game.getCurrentPlayer());
        assertEquals(7, p2.getHand().size());
    }
}
