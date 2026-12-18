package org.words.wordwar.mechanics.turn;

import jakarta.persistence.*;
import org.words.wordwar.board.BoardSquareEffect;

import java.util.ArrayList;
import java.util.List;

/**
 * What happened on a game's most recent turn, so the other player can be shown it: the board alone doesn't
 * explain a halved hand or a nuke. Stored in its Game, for a player who opens the game later.
 */
@Embeddable
public class LastTurn {

    @Column(name = "last_turn_player")
    private String playerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_turn_type")
    private TurnType type;

    // Integer, not int: the column is null until the first turn is played
    @Column(name = "last_turn_points")
    private Integer points;

    @ElementCollection
    @CollectionTable(name = "last_turn_words")
    @OrderColumn
    private List<String> words = new ArrayList<>();

    // The special effects the move fired. Bonus squares aren't listed: they only change the points
    @ElementCollection
    @CollectionTable(name = "last_turn_effects")
    @Enumerated(EnumType.STRING)
    @OrderColumn
    private List<BoardSquareEffect> effects = new ArrayList<>();

    // For JPA
    protected LastTurn() {}

    private LastTurn(String playerName, TurnType type, int points, List<String> words, List<BoardSquareEffect> effects) {
        this.playerName = playerName;
        this.type = type;
        this.points = points;
        this.words = new ArrayList<>(words);
        this.effects = new ArrayList<>(effects);
    }

    public static LastTurn move(String playerName, TurnResult result, List<BoardSquareEffect> effects) {
        return new LastTurn(playerName, TurnType.MOVE, result.points(), result.words(), effects);
    }

    public static LastTurn exchange(String playerName) {
        return new LastTurn(playerName, TurnType.EXCHANGE, 0, List.of(), List.of());
    }

    public static LastTurn pass(String playerName) {
        return new LastTurn(playerName, TurnType.PASS, 0, List.of(), List.of());
    }

    public String getPlayerName() {
        return playerName;
    }

    public TurnType getType() {
        return type;
    }

    public int getPoints() {
        return points == null ? 0 : points;
    }

    public List<String> getWords() {
        return words;
    }

    public List<BoardSquareEffect> getEffects() {
        return effects;
    }
}
