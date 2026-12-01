package org.words.wordwar.player;

import jakarta.persistence.*;
import org.words.wordwar.mechanics.turn.Submission;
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

    // @OrderColumn keeps hand order when stored: moves refer to tiles by their spot in the hand
    @ElementCollection
    @CollectionTable(name = "player_hand")
    @OrderColumn
    private final List<LetterTile> hand = new ArrayList<>();

    // For JPA
    protected Player() {}

    public Player(User user) {
        this.name = user.getUsername();
    }

    public List<LetterTile> getHand() {
        return hand;
    }

    public String getName() {
        return name;
    }

    public void removeTilesFromHand(Submission submission) {
        for (LetterTile tile : submission.getTiles()) {
            // nothing happens if the tile doesn't exist
            hand.remove(tile);
        }
    }

    public void swapHands(Player other) {
        List<LetterTile> tempHand =  new ArrayList<>(hand);
        hand.clear();
        hand.addAll(other.hand);
        other.hand.clear();
        other.hand.addAll(tempHand);
    }

}
