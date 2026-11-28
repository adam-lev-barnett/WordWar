package org.words.wordwar.mechanics.turn;

import java.util.List;

public record TurnResult(Submission submission,
                         List<String> words,
                         int points) {
}
