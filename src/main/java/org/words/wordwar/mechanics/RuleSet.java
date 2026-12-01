package org.words.wordwar.mechanics;

import org.words.wordwar.mechanics.turn.turnprocessors.TurnProcessor;
import org.words.wordwar.mechanics.turn.turnprocessors.TurnProcessorImpl;

public enum RuleSet {
    STANDARD(new TurnProcessorImpl());

    private final TurnProcessor processor;

    RuleSet(TurnProcessor processor) {
        this.processor = processor;
    }

    public TurnProcessor getProcessor() {
        return processor;
    }
}
