package org.words.wordwar.game;

import jakarta.persistence.*;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.exceptions.GameInitializationException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.words.wordwar.exceptions.InvalidTileException;
import org.words.wordwar.mechanics.RuleSet;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.mechanics.turn.TurnResult;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterBag;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;

import java.util.UUID;

/** A game in progress. Saving a Game also saves its players, board and bag. */
@Entity
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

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

    // For JPA
    protected Game() {}

    public Game(Player p1, Player p2) {
        setPlayers(p1, p2);
        this.board = new GameBoard();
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

    private void submitMove(Player player, Submission submission) {
        if (!player.equals(getCurrentPlayer())) throw new InvalidMoveException("It is not your turn");

        try {
            // On success the tiles stay on the board, which makes the move final
            TurnResult result = ruleSet.getProcessor().processTurn(board, submission);
            // The move counted: its tiles now belong to the board, not the hand
            player.removeTilesFromHand(submission);

            //& Process points
            if (isP1sTurn) addP1Points(result.points());
            else addP2Points(result.points());

            //& Draw new tiles
            //! Player has to draw tiles before swapping hands effect happens. This call won't
            //! effect anything because it only draws until the player's hand is filled
            letterBag.drawTiles(player);

        } catch (RuntimeException e) {
            // Invalid move (or any other failure): put everything back the way it was before the move.
            // The tiles never left the player's hand, so only the board and any blanks' letters need undoing
            board.undoMove(submission);
            revertBlanks(submission);
            throw e;
        }
        isP1sTurn = !isP1sTurn;
    }

    public Player getCurrentPlayer() {
        return isP1sTurn ? p1 : p2;
    }

    /** Turns any blanks in a failed move back into blanks, so they return to the hand as ' '. */
    private void revertBlanks(Submission submission) {
        for (LetterTile tile : submission.getTiles()) {
            try {
                TileFactory.revertBlank(tile);
            } catch (InvalidTileException e) {
                // Can't happen: ' ' is always a valid letter
                throw new IllegalStateException(e);
            }
        }
    }

    private void completeTurn() {
        isP1sTurn = !isP1sTurn;
    }

}
