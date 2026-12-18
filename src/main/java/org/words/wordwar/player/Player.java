package org.words.wordwar.player;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.words.wordwar.mechanics.turn.Submission;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.user.User;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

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

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // For JPA
    protected Player() {}

    public Player(User user) {
        this.user = user;
        this.name = user.getUsername();
    }

    public List<LetterTile> getHand() {
        return hand;
    }

    public String getName() {
        return name;
    }

    public User getUser() {
        return user;
    }

    public void removeTilesFromHand(Submission submission) {
        for (LetterTile tile : submission.getTiles()) {
            // nothing happens if the tile doesn't exist
            hand.remove(tile);
        }
    }

    /**
     * HALVE_LETTERS, used on this player by their opponent: removes half the tiles in this hand
     * (rounded down), picked at random. The removed tiles leave the game; they don't go back in the bag.
     */
    public void discardHalfHand() {
        int discardCount = hand.size() / 2;
        for (int i = 0; i < discardCount; i++) {
            hand.remove(ThreadLocalRandom.current().nextInt(hand.size()));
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
