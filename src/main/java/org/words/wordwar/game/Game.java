package org.words.wordwar.game;

import jakarta.persistence.*;
import org.words.wordwar.board.GameBoard;
import org.words.wordwar.exceptions.GameInitializationException;
import org.words.wordwar.exceptions.InvalidTileException;
import org.words.wordwar.exceptions.NoTilesPlayedException;
import org.words.wordwar.mechanics.RuleSet;
import org.words.wordwar.player.Player;
import org.words.wordwar.tiles.LetterBag;
import org.words.wordwar.tiles.LetterTile;

import java.util.List;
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

    private int p1Score;
    private int p2Score;

    // For JPA
    protected Game() {}

    public Game(Player p1, Player p2) {
        setPlayers(p1, p2);
        this.board = new GameBoard();
        this.p1Score = 0;
        this.p2Score = 0;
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

    public void placeTiles(List<LetterTile> letters, int row, int col) {
        if (letters == null || letters.isEmpty()) throw new NoTilesPlayedException();

        // Validates submitted letters form an accepted word

    }




}
