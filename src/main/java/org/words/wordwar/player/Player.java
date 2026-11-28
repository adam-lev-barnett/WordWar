package org.words.wordwar.player;

import jakarta.persistence.*;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.user.User;

import java.util.ArrayList;
import java.util.List;

/** One user's seat in one game. Stored with its Game. */
@Entity
public class Player {

    @Id
    @GeneratedValue
    private Long id;

    String name;
    int score;

    // @OrderColumn keeps rack order when stored: moves refer to tiles by their spot in the rack
    @ElementCollection
    @CollectionTable(name = "player_hand")
    @OrderColumn
    private List<LetterTile> hand = new ArrayList<>();

    // For JPA
    protected Player() {}

    public Player(User user) {
        this.name = user.getUsername();
        this.score = 0;
    }

    public List<LetterTile> getHand() {
        return hand;
    }

    public String getName() {
        return name;
    }

    public int getScore() {
        return score;
    }
}
