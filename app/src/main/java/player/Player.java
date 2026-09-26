package player;

import exceptions.InvalidMoveException;
import tiles.LetterTile;
import user.User;

import java.util.ArrayList;
import java.util.List;

public class Player {

    String name;
    int score;
    private final List<LetterTile> hand = new ArrayList<>();

    public Player(User user) {
        this.name = user.getUsername();
        this.score = 0;
    }

    public Player(String name) {
        this.name = name;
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

    public void addScore(int points) {
        this.score += points;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public boolean hasTiles(List<LetterTile> requiredTiles) {
        if (requiredTiles == null) return false;
        List<LetterTile> handCopy = new ArrayList<>(this.hand);
        for (LetterTile required : requiredTiles) {
            boolean found = false;
            for (int i = 0; i < handCopy.size(); i++) {
                if (handCopy.get(i).getLetter() == required.getLetter()) {
                    handCopy.remove(i);
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    public void removeTilesFromHand(List<LetterTile> tilesToRemove) {
        if (tilesToRemove == null || tilesToRemove.isEmpty()) return;
        for (LetterTile toRemove : tilesToRemove) {
            for (int i = 0; i < hand.size(); i++) {
                if (hand.get(i).getLetter() == toRemove.getLetter()) {
                    hand.remove(i);
                    break;
                }
            }
        }
    }

    public void addTilesToHand(List<LetterTile> tilesToAdd) {
        if (tilesToAdd != null) {
            hand.addAll(tilesToAdd);
        }
    }
}
