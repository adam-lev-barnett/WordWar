package game;

import board.GameBoard;
import exceptions.GameInitializationException;
import exceptions.InvalidMoveException;
import exceptions.InvalidTileException;
import exceptions.NoTilesPlayedException;
import player.Player;
import tiles.LetterBag;
import tiles.LetterTile;

import mechanics.turn.Submission;

import java.util.List;

public class Game {

    private final GameBoard board;
    private final LetterBag letterBag = new LetterBag();
    private Player p1;
    private Player p2;
    private int p1Score;
    private int p2Score;
    private Player currentPlayer;
    private int consecutivePasses = 0;
    public static final int MAX_CONSECUTIVE_PASSES = 6;

    public Game(Player p1, Player p2) {
        setPlayers(p1, p2);
        this.board = new GameBoard();
        this.p1Score = 0;
        this.p2Score = 0;
        this.currentPlayer = this.p1;
        letterBag.drawTiles(p1);
        letterBag.drawTiles(p2);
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

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    public void switchTurn() {
        currentPlayer = (currentPlayer == p1) ? p2 : p1;
    }

    public boolean isGameOver() {
        if (consecutivePasses >= MAX_CONSECUTIVE_PASSES) {
            return true;
        }
        if (letterBag.isEmpty() && (p1.getHand().isEmpty() || p2.getHand().isEmpty())) {
            return true;
        }
        return false;
    }

    public Player getWinner() {
        if (p1Score > p2Score) return p1;
        if (p2Score > p1Score) return p2;
        return null;
    }

    public int playTurn(Submission submission) {
        if (isGameOver()) {
            throw new InvalidMoveException("Game is over");
        }
        if (submission == null || submission.tiles() == null || submission.tiles().isEmpty()) {
            throw new NoTilesPlayedException();
        }
        if (!currentPlayer.hasTiles(submission.tiles())) {
            throw new InvalidMoveException("Player does not have the required tiles in hand");
        }

        List<LetterTile> tiles = submission.tiles();
        currentPlayer.removeTilesFromHand(tiles);

        int score;
        try {
            score = board.placeWord(submission);
        } catch (RuntimeException e) {
            // If a move is invalid, the tiles go back to their hands.
            currentPlayer.addTilesToHand(tiles);
            throw e;
        }

        currentPlayer.addScore(score);
        if (currentPlayer == p1) {
            p1Score = currentPlayer.getScore();
        } else {
            p2Score = currentPlayer.getScore();
        }

        if (!letterBag.isEmpty()) {
            letterBag.drawTiles(currentPlayer);
        }

        consecutivePasses = 0;
        switchTurn();
        return score;
    }

    public void passTurn() {
        if (isGameOver()) {
            throw new InvalidMoveException("Game is over");
        }
        consecutivePasses++;
        switchTurn();
    }

    public void replaceTiles(List<LetterTile> tilesToReplace) {
        if (isGameOver()) {
            throw new InvalidMoveException("Game is over");
        }
        if (tilesToReplace == null || tilesToReplace.isEmpty()) {
            throw new IllegalArgumentException("Must select at least one tile to replace");
        }
        if (!currentPlayer.hasTiles(tilesToReplace)) {
            throw new InvalidMoveException("Player does not have the specified tiles to replace");
        }

        letterBag.replaceTiles(currentPlayer, tilesToReplace);
        consecutivePasses = 0;
        switchTurn();
    }
}
