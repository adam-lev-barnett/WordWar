package org.words.wordwar.exceptions;

public class BadTurnException extends RuntimeException {
    public BadTurnException(String message) {
        super(message);
    }
}
