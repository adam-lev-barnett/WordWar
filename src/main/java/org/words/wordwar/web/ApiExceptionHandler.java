package org.words.wordwar.web;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.words.wordwar.exceptions.BadTurnException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.words.wordwar.service.GameNotFoundException;

import java.util.Map;

/**
 * Turns game exceptions into HTTP responses with the reason, so the UI can show it.
 * Runs before GlobalExceptionHandler, whose catch-all would otherwise turn these into 500s.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    /** "Invalid move": the board has already been rolled back, so the UI returns the tiles to the player's hand. */
    @ExceptionHandler(InvalidMoveException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleInvalidMove(InvalidMoveException e) {
        return Map.of("error", e.getMessage());
    }

    /** A player tried to move when it isn't their turn. */
    @ExceptionHandler(BadTurnException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleBadTurn(BadTurnException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(GameNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleGameNotFound(GameNotFoundException e) {
        return Map.of("error", e.getMessage());
    }
}
