package mechanics;

import mechanics.turn.Submission;

/** Interface for dynamic loading of rulesets per-game.
 * Each game gets a turn processing engine based on what kind of game they're playing */
public interface TurnProcessor {
    boolean validateWord(String word);
    boolean validateSubmission(Submission submission);


}
