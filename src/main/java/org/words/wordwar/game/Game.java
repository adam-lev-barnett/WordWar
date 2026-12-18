package org.words.wordwar.game;

import jakarta.persistence.*;
import org.words.wordwar.board.BoardLayout;
import org.words.wordwar.board.BoardPosition;
import org.words.wordwar.board.BoardSquareEffect;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.exceptions.GameInitializationException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.exceptions.InvalidTileException;
import org.words.wordwar.mechanics.RuleSet;
import org.words.wordwar.mechanics.turn.LastTurn;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TurnResult;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterBag;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** A game in progress. Saving a Game also saves its players, board and bag. */
@Entity
public class Game {

    /** This many passes in a row, by either player, end the game. */
    public static final int PASSES_TO_END = 3;

    /** Turns left once the bag is empty: one for each player. */
    public static final int FINAL_TURNS = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Two requests at once each load their own copy of the game. JPA checks this number on save,
    // so the second one fails (ApiExceptionHandler: 409) instead of overwriting the first
    @Version
    private long version;

    @Embedded
    private GameBoard board;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    private LetterBag letterBag = new LetterBag();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    private Player p1;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    private Player p2;

    @Enumerated(EnumType.STRING)
    private RuleSet ruleSet;

    @Column
    private int p1Score;

    @Column
    private int p2Score;

    // Whose turn it is. Stored, so it survives saving and loading; getCurrentPlayer() turns it into a Player
    private boolean isP1sTurn;

    // Passes in a row, by either player. A move or an exchange resets it, whatever it scores.
    // PASSES_TO_END in a row ends the game
    private int consecutivePasses;

    // Turns left before the game ends. Null until the turn that empties the bag
    private Integer finalTurnsLeft;

    @Embedded
    private LastTurn lastTurn;

    // The result. Not stored: GameService turns a finished game into a GameHistory and deletes it
    // in the same transaction, so a stored Game is always still in progress
    @Transient
    private GameEndReason endReason;

    // Null for a draw, and while the game is in progress
    @Transient
    private Player winner;

    // For JPA
    protected Game() {}

    public Game(Player p1, Player p2) {
        setPlayers(p1, p2);
        this.board = new GameBoard(BoardLayout.STANDARD);
        this.p1Score = 0;
        this.p2Score = 0;
        this.ruleSet = RuleSet.STANDARD;
        // Player 1 is the challenger and goes first
        isP1sTurn = true;

        distributeStartingTiles();
    }

    public UUID getId() {
        return id;
    }

    public GameBoard getBoard() {
        return board;
    }

    public LetterBag getLetterBag() {
        return letterBag;
    }

    public Player getP1() {
        return p1;
    }

    public Player getP2() {
        return p2;
    }

    private void setPlayers(Player player1, Player player2) {
        if (player1 == null || player2 == null) throw new GameInitializationException("Player cannot be null");
        this.p1 = player1;
        this.p2 = player2;
    }

    public int getP1Score() {
        return p1Score;
    }

    public void addP1Points(int points) {
        this.p1Score += points;
    }

    public int getP2Score() {
        return p2Score;
    }

    public void addP2Points(int points) {
        this.p2Score += points;
    }

    private void distributeStartingTiles() {
        letterBag.drawTiles(p1);
        letterBag.drawTiles(p2);
    }

    public void submitMove(Player player, Submission submission) {
        checkCanPlay(player);

        try {
            // On success the tiles stay on the board, which makes the move final
            TurnResult result = ruleSet.getProcessor().processTurn(board, submission);
            // The move counted: its tiles now belong to the board, not the hand
            player.removeTilesFromHand(submission);

            List<BoardSquareEffect> firedEffects = new ArrayList<>();

            //& Effects fire once the move is known to be valid, before its points are added
            // HALVE_LETTERS fires once per move
            if (coversEffect(submission, BoardSquareEffect.HALVE_LETTERS)) {
                getOpponent(player).discardHalfHand();
                firedEffects.add(BoardSquareEffect.HALVE_LETTERS);
            }
            // The move still scores: processTurn already counted its points. The NUKE square it covered can no longer be used
            if (coversEffect(submission, BoardSquareEffect.NUKE)) {
                board.removeAllTiles();
                for (BoardPosition position : submission.getPositions()) {
                    if (board.getEffect(position) == BoardSquareEffect.NUKE) board.useUpSquare(position);
                }
                firedEffects.add(BoardSquareEffect.NUKE);
            }

            //& Process points
            if (isP1sTurn) addP1Points(result.points());
            else addP2Points(result.points());

            // Even a move worth 0 points isn't a pass
            consecutivePasses = 0;

            //& Draw new tiles
            //! Player has to draw tiles before swapping hands effect happens. This call won't
            //! effect anything because it only draws until the player's hand is filled
            letterBag.drawTiles(player);

            lastTurn = LastTurn.move(player.getName(), result, firedEffects);

        } catch (RuntimeException e) {
            // Invalid move (or any other failure): put everything back the way it was before the move.
            // The tiles never left the player's hand, so only the board and any blanks' letters need undoing
            board.undoMove(submission);
            revertBlanks(submission);
            throw e;
        }
        completeTurn();
    }

    /**
     * The player skips their turn. Scores 0. They still draw back up to 7 afterward,
     * which only matters if their hand was halved (HALVE_LETTERS) since their last turn.
     */
    public void pass(Player player) {
        checkCanPlay(player);
        letterBag.drawTiles(player);
        consecutivePasses++;
        lastTurn = LastTurn.pass(player.getName());
        completeTurn();
    }

    /**
     * The player swaps some of their tiles for new ones from the bag. Scores 0.
     * Allowed only while the bag has at least 7 tiles. As in standard play, the new tiles are drawn
     * before the old ones go back in the bag, so the player can't draw back the tiles they gave up.
     */
    public void exchangeTiles(Player player, List<LetterTile> tiles) {
        checkCanPlay(player);
        if (tiles == null || tiles.isEmpty()) throw new InvalidMoveException("Choose at least one tile to exchange");
        if (letterBag.getTileCount() < LetterBag.MAX_TILES) {
            throw new InvalidMoveException("Tiles can only be exchanged while the bag has at least "
                    + LetterBag.MAX_TILES + " tiles");
        }

        // Checked before anything changes. LetterTile doesn't override equals, so these compare the same tile objects
        if (new HashSet<>(tiles).size() != tiles.size()) {
            throw new InvalidMoveException("The same tile was chosen twice");
        }
        if (!new HashSet<>(player.getHand()).containsAll(tiles)) throw new InvalidMoveException("Those tiles aren't in your hand");

        player.getHand().removeAll(tiles);
        letterBag.drawTiles(player);
        try {
            letterBag.returnTile(tiles);
        } catch (InvalidTileException e) {
            // Can't happen: tiles was checked for null above
            throw new IllegalStateException(e);
        }

        consecutivePasses = 0;
        lastTurn = LastTurn.exchange(player.getName());
        completeTurn();
    }

    /** The player gives up, on either player's turn. Their opponent wins, whatever the scores. */
    public void resign(Player player) {
        if (isOver()) throw new InvalidMoveException("The game is over");
        end(GameEndReason.RESIGNED, getOpponent(player));
    }

    /** The player's account is being deleted. Their opponent wins, whatever the scores. */
    public void forfeit(Player player) {
        if (isOver()) throw new InvalidMoveException("The game is over");
        end(GameEndReason.ACCOUNT_DELETED, getOpponent(player));
    }

    public boolean isOver() {
        return endReason != null;
    }

    /** Why the game ended, or null while it's in progress. */
    public GameEndReason getEndReason() {
        return endReason;
    }

    /** The winner, or null for a draw. Also null while the game is in progress: check isOver(). */
    public Player getWinner() {
        return winner;
    }

    /** Turns left before the game ends, or null while there are still tiles in the bag. */
    public Integer getFinalTurnsLeft() {
        return finalTurnsLeft;
    }

    /** The most recent turn, or null before the first one. */
    public LastTurn getLastTurn() {
        // JPA may load an empty LastTurn instead of null
        return lastTurn == null || lastTurn.getType() == null ? null : lastTurn;
    }

    /** Passes in a row, by either player. Exchanges and 0-point moves don't count, and end the run. */
    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    public Player getCurrentPlayer() {
        return isP1sTurn ? p1 : p2;
    }

    public Player getOpponent(Player player) {
        return player.equals(p1) ? p2 : p1;
    }

    /**
     * Whether a tile placed this move sits on a square with this effect. Only new tiles count:
     * an effect square isn't used up, but a tile already sitting on it doesn't fire it again.
     */
    private boolean coversEffect(Submission submission, BoardSquareEffect effect) {
        return submission.getPositions().stream().anyMatch(position -> board.getEffect(position) == effect);
    }

    /** Turns any blanks in a failed move back into blanks, so they return to the hand as TileFactory.BLANK. */
    private void revertBlanks(Submission submission) {
        for (LetterTile tile : submission.getTiles()) {
            try {
                TileFactory.revertBlank(tile);
            } catch (InvalidTileException e) {
                // Can't happen: BLANK is always a valid letter
                throw new IllegalStateException(e);
            }
        }
    }

    /** A player can only take a turn in a game that's still going, when it's their turn. */
    private void checkCanPlay(Player player) {
        if (isOver()) throw new InvalidMoveException("The game is over");
        if (!player.equals(getCurrentPlayer())) throw new InvalidMoveException("It is not your turn");
    }

    /**
     * Ends the turn: either the game is over, or the other player is next. As in NYT Crossplay, once the bag
     * is empty each player gets one more turn, starting with the opponent of the player who emptied it.
     * The bag can't fill up again: exchanging needs at least 7 tiles in it.
     */
    private void completeTurn() {
        if (finalTurnsLeft != null) finalTurnsLeft--;
        else if (letterBag.isEmpty()) finalTurnsLeft = FINAL_TURNS;

        if (finalTurnsLeft != null && finalTurnsLeft == 0) end(GameEndReason.BAG_EMPTY, getLeader());
        else if (consecutivePasses >= PASSES_TO_END) end(GameEndReason.THREE_PASSES, getLeader());
        else isP1sTurn = !isP1sTurn;
    }

    /** The player ahead on points, or null if the scores are equal. Tiles left in a hand don't count. */
    private Player getLeader() {
        if (p1Score == p2Score) return null;
        return p1Score > p2Score ? p1 : p2;
    }

    private void end(GameEndReason reason, Player winner) {
        this.endReason = reason;
        this.winner = winner;
    }

}
