package org.words.wordwar.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.BoardSquareEffect;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TilePlacement;
import org.words.wordwar.mechanics.turn.TurnType;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterBag;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;
import org.words.wordwar.user.User;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Turn actions in Game: pass, exchange, the end of the game, the last turn, the consecutive-pass counter,
 * and blanks in a move.
 */
public class GameTest {

    private Player p1;
    private Player p2;
    private Game game;

    @BeforeEach
    void setUp() {
        p1 = new Player(new User("alice", "pw"));
        p2 = new Player(new User("bob", "pw"));
        game = new Game(p1, p2);
    }

    // ---------- Helpers ----------

    /** A real tile from TileFactory, so point values match the game. */
    private static LetterTile tile(char letter) {
        try {
            return TileFactory.createLetterTile(letter);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** A blank the player has given a letter, the way GameService does before a move. */
    private static LetterTile blankAs(char letter) {
        try {
            return TileFactory.convertBlank(tile(TileFactory.BLANK), letter);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** Replaces a player's dealt hand with known tiles. */
    private static void giveHand(Player player, LetterTile... tiles) {
        player.getHand().clear();
        player.getHand().addAll(List.of(tiles));
    }

    private static TilePlacement at(LetterTile tile, int row, int col) {
        return new TilePlacement(tile, new BoardPosition(row, col));
    }

    private static Submission submission(TilePlacement... placements) {
        return new Submission(List.of(placements));
    }

    /** Draws tiles out of the bag until exactly `remaining` are left. */
    private void drainBagTo(int remaining) {
        LetterBag bag = game.getLetterBag();
        Player sink = new Player(new User("sink", "pw"));
        while (bag.getTileCount() > remaining) {
            int toDraw = Math.min(LetterBag.MAX_TILES, bag.getTileCount() - remaining);
            // drawTiles fills the hand up to 7, so pre-filling the sink's hand controls how many it takes
            sink.getHand().clear();
            for (int i = 0; i < LetterBag.MAX_TILES - toDraw; i++) sink.getHand().add(tile('A'));
            bag.drawTiles(sink);
        }
        assertEquals(remaining, bag.getTileCount());
    }

    // ---------- Pass ----------

    @Test
    void pass_switchesPlayer() {
        game.pass(p1);

        assertSame(p2, game.getCurrentPlayer());
    }

    @Test
    void pass_notYourTurn_throws() {
        assertThrows(InvalidMoveException.class, () -> game.pass(p2));

        assertSame(p1, game.getCurrentPlayer());
        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    void pass_scoresNothing() {
        game.pass(p1);

        assertEquals(0, game.getP1Score());
    }

    // ---------- Exchange ----------

    @Test
    void exchange_swapsChosenTilesForNewOnes() {
        List<LetterTile> chosen = List.of(p1.getHand().get(0), p1.getHand().get(1), p1.getHand().get(2));
        int bagCount = game.getLetterBag().getTileCount();

        game.exchangeTiles(p1, chosen);

        assertEquals(LetterBag.MAX_TILES, p1.getHand().size());
        for (LetterTile tile : chosen) assertFalse(p1.getHand().contains(tile));
        // Drew 3, returned 3
        assertEquals(bagCount, game.getLetterBag().getTileCount());
        assertEquals(0, game.getP1Score());
        assertSame(p2, game.getCurrentPlayer());
    }

    @Test
    void exchange_notYourTurn_throws() {
        List<LetterTile> chosen = List.of(p2.getHand().getFirst());

        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p2, chosen));
    }

    @Test
    void exchange_noTiles_throws() {
        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, List.of()));
        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, null));
    }

    @Test
    void exchange_sameTileTwice_throwsAndChangesNothing() {
        List<LetterTile> handBefore = new ArrayList<>(p1.getHand());
        LetterTile first = p1.getHand().getFirst();

        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, List.of(first, first)));

        assertEquals(handBefore, p1.getHand());
        assertSame(p1, game.getCurrentPlayer());
    }

    @Test
    void exchange_tileNotInHand_throwsAndChangesNothing() {
        List<LetterTile> handBefore = new ArrayList<>(p1.getHand());
        int bagCount = game.getLetterBag().getTileCount();

        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, List.of(tile('A'))));

        assertEquals(handBefore, p1.getHand());
        assertEquals(bagCount, game.getLetterBag().getTileCount());
        assertSame(p1, game.getCurrentPlayer());
    }

    @Test
    void exchange_exactlySevenInBag_allowed() {
        drainBagTo(7);

        assertDoesNotThrow(() -> game.exchangeTiles(p1, List.of(p1.getHand().getFirst())));
        assertSame(p2, game.getCurrentPlayer());
    }

    @Test
    void exchange_sixInBag_throwsAndChangesNothing() {
        drainBagTo(6);
        List<LetterTile> handBefore = new ArrayList<>(p1.getHand());

        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, List.of(p1.getHand().getFirst())));

        assertEquals(handBefore, p1.getHand());
        assertSame(p1, game.getCurrentPlayer());
    }

    // ---------- End of game ----------

    @Test
    void end_threePassesInARow_endsGame() {
        game.addP2Points(5);

        game.pass(p1);
        game.pass(p2);
        assertFalse(game.isOver());
        game.pass(p1);

        assertTrue(game.isOver());
        assertEquals(GameEndReason.THREE_PASSES, game.getEndReason());
        assertSame(p2, game.getWinner());
    }

    @Test
    void end_exchangeBetweenPasses_doesNotEndGame() {
        game.pass(p1);
        game.pass(p2);
        game.exchangeTiles(p1, List.of(p1.getHand().getFirst()));
        game.pass(p2);

        assertFalse(game.isOver());
    }

    @Test
    void end_equalScores_isADraw() {
        game.pass(p1);
        game.pass(p2);
        game.pass(p1);

        assertTrue(game.isOver());
        assertNull(game.getWinner());
    }

    @Test
    void end_bagEmptied_eachPlayerGetsOneMoreTurn() {
        // p1 plays CAT and draws the last 3 tiles
        playCatAndEmptyBag();
        assertEquals(Game.FINAL_TURNS, game.getFinalTurnsLeft());
        assertFalse(game.isOver());

        // The opponent of the player who emptied the bag goes first
        assertSame(p2, game.getCurrentPlayer());
        game.pass(p2);
        assertFalse(game.isOver());

        assertSame(p1, game.getCurrentPlayer());
        game.pass(p1);
        assertTrue(game.isOver());
        assertEquals(GameEndReason.BAG_EMPTY, game.getEndReason());
        assertSame(p1, game.getWinner());
    }

    @Test
    void end_usingUpTilesWithBagEmpty_doesNotEndGameEarly() {
        playCatAndEmptyBag();
        LetterTile s = tile('S');
        giveHand(p2, s);

        // CATS uses p2's only tile. p1 still gets a last turn
        game.submitMove(p2, submission(at(s, 7, 9)));

        assertTrue(p2.getHand().isEmpty());
        assertFalse(game.isOver());
        game.pass(p1);
        assertTrue(game.isOver());
    }

    @Test
    void end_leftoverTilesDoNotChangeScores() {
        playCatAndEmptyBag();
        int p1Score = game.getP1Score();
        giveHand(p1, tile('Q'), tile('Z'));

        game.pass(p2);
        game.pass(p1);

        assertTrue(game.isOver());
        assertEquals(p1Score, game.getP1Score());
        assertEquals(0, game.getP2Score());
    }

    @Test
    void end_rejectedMoveDoesNotUseUpAFinalTurn() {
        playCatAndEmptyBag();
        LetterTile x = tile('X');
        giveHand(p2, x);

        // CATX isn't a word
        assertThrows(InvalidMoveException.class, () -> game.submitMove(p2, submission(at(x, 7, 9))));

        assertEquals(Game.FINAL_TURNS, game.getFinalTurnsLeft());
        assertSame(p2, game.getCurrentPlayer());
    }

    @Test
    void resign_onOpponentsTurn_opponentWinsWhateverTheScores() {
        game.addP2Points(100);

        game.resign(p2);

        assertEquals(GameEndReason.RESIGNED, game.getEndReason());
        assertSame(p1, game.getWinner());
    }

    @Test
    void finishedGame_rejectsEveryAction() {
        game.resign(p1);
        LetterTile a = tile('A'), t = tile('T');
        giveHand(p1, a, t);

        assertThrows(InvalidMoveException.class, () -> game.pass(p1));
        assertThrows(InvalidMoveException.class, () -> game.exchangeTiles(p1, List.of(a)));
        assertThrows(InvalidMoveException.class, () -> game.submitMove(p1, submission(at(a, 7, 7), at(t, 7, 8))));
        assertThrows(InvalidMoveException.class, () -> game.resign(p2));
        assertSame(p2, game.getWinner());
        assertTrue(game.getBoard().isEmpty());
    }

    /** p1 plays CAT through the center, then draws the last 3 tiles in the bag. */
    private void playCatAndEmptyBag() {
        drainBagTo(3);
        LetterTile c = tile('C'), a = tile('A'), t = tile('T');
        giveHand(p1, c, a, t, tile('E'), tile('E'), tile('E'), tile('E'));
        game.submitMove(p1, submission(at(c, 7, 6), at(a, 7, 7), at(t, 7, 8)));
        assertTrue(game.getLetterBag().isEmpty());
    }

    // ---------- Last turn ----------

    @Test
    void lastTurn_describesTheMove() {
        assertNull(game.getLastTurn());
        LetterTile c = tile('C'), a = tile('A'), t = tile('T');
        giveHand(p1, c, a, t);

        game.submitMove(p1, submission(at(c, 7, 6), at(a, 7, 7), at(t, 7, 8)));

        assertEquals("alice", game.getLastTurn().getPlayerName());
        assertEquals(TurnType.MOVE, game.getLastTurn().getType());
        assertEquals(List.of("CAT"), game.getLastTurn().getWords());
        assertEquals(10, game.getLastTurn().getPoints()); // (C3 + A1 + T1) x 2
        assertEquals(List.of(), game.getLastTurn().getEffects());
    }

    @Test
    void lastTurn_listsFiredEffects() {
        // Across row 3 from an A at (3,4): CAT covers HALVE_LETTERS at (3,3)
        LetterTile c = tile('C'), t = tile('T');
        giveHand(p1, c, t);
        game.getBoard().placeMove(submission(at(tile('A'), 3, 4)));

        game.submitMove(p1, submission(at(c, 3, 3), at(t, 3, 5)));

        assertEquals(List.of(BoardSquareEffect.HALVE_LETTERS), game.getLastTurn().getEffects());
        assertEquals(4, p2.getHand().size());
    }

    // ---------- Consecutive-pass counter ----------

    @Test
    void consecutivePasses_startsAtZero() {
        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    void consecutivePasses_countsPassesByBothPlayers() {
        game.pass(p1);
        game.pass(p2);
        game.pass(p1);

        assertEquals(3, game.getConsecutivePasses());
    }

    @Test
    void consecutivePasses_exchangeResetsCounter() {
        game.pass(p1);
        game.exchangeTiles(p2, List.of(p2.getHand().getFirst()));

        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    void consecutivePasses_scoringMoveResetsCounter() {
        game.pass(p1);
        game.pass(p2);
        LetterTile c = tile('C'), a = tile('A'), t = tile('T');
        giveHand(p1, c, a, t);

        game.submitMove(p1, submission(at(c, 7, 6), at(a, 7, 7), at(t, 7, 8)));

        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    void consecutivePasses_zeroPointMoveResetsCounter() {
        game.pass(p1);
        game.pass(p2);
        // AT made of two blanks scores 0, even on the center double word
        LetterTile a = blankAs('A'), t = blankAs('T');
        giveHand(p1, a, t);

        game.submitMove(p1, submission(at(a, 7, 7), at(t, 7, 8)));

        assertEquals(0, game.getP1Score());
        assertEquals(0, game.getConsecutivePasses());
    }

    @Test
    void consecutivePasses_invalidMoveLeavesCounterAlone() {
        game.pass(p1);
        game.pass(p2);
        // TAC isn't a word, so the move is rejected and the turn isn't used up
        LetterTile t = tile('T'), a = tile('A'), c = tile('C');
        giveHand(p1, t, a, c);

        assertThrows(InvalidMoveException.class,
                () -> game.submitMove(p1, submission(at(t, 7, 6), at(a, 7, 7), at(c, 7, 8))));

        assertEquals(2, game.getConsecutivePasses());
        assertSame(p1, game.getCurrentPlayer());
    }

    // ---------- Blanks in a move ----------

    @Test
    void blank_validMove_keepsLetterAndScoresZero() {
        LetterTile blank = blankAs('C'), a = tile('A'), t = tile('T');
        giveHand(p1, blank, a, t);

        game.submitMove(p1, submission(at(blank, 7, 6), at(a, 7, 7), at(t, 7, 8)));

        LetterTile onBoard = game.getBoard().getTile(new BoardPosition(7, 6));
        assertSame(blank, onBoard);
        assertEquals('C', onBoard.getLetter());
        assertEquals(0, onBoard.getPointValue());
        assertEquals(4, game.getP1Score()); // (C0 + A1 + T1) x 2
        assertFalse(p1.getHand().contains(blank));
    }

    @Test
    void blank_invalidMove_goesBackToHandAsBlank() {
        // CA isn't a word
        LetterTile blank = blankAs('C'), a = tile('A');
        giveHand(p1, blank, a);

        assertThrows(InvalidMoveException.class,
                () -> game.submitMove(p1, submission(at(blank, 7, 7), at(a, 7, 8))));

        assertEquals(TileFactory.BLANK, blank.getLetter());
        assertEquals(0, blank.getPointValue());
        assertTrue(p1.getHand().contains(blank));
        assertTrue(game.getBoard().isEmpty());
    }
}
