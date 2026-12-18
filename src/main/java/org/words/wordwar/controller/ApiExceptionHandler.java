package org.words.wordwar.controller;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.words.wordwar.exceptions.BadTurnException;
import org.words.wordwar.exceptions.InvalidMoveException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.words.wordwar.service.GameNotFoundException;

import java.util.Map;

/**
 * Turns game exceptions into HTTP responses with the reason, so the UI can show it.
 * Runs before GlobalExceptionHandler, whose catch-all would otherwise turn these into 500s without a reason.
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

    /** Two requests changed the same game at once (Game.version). The first one counted and this one didn't. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleSimultaneousChange(OptimisticLockingFailureException e) {
        return Map.of("error", "The game changed at the same time. Reload it and try again");
    }

    /** Thrown by the services with their own status: an unknown user, a missing player name, a taken username. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatus(ResponseStatusException e) {
        HttpStatus status = HttpStatus.valueOf(e.getStatusCode().value());
        // The reason is optional; fall back to the status's name so the UI always has something to show
        String reason = e.getReason() != null ? e.getReason() : status.getReasonPhrase();
        return ResponseEntity.status(status).body(Map.of("error", reason));
    }

    /** The request body is missing or isn't valid JSON. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleUnreadableBody(HttpMessageNotReadableException e) {
        return Map.of("error", "The request body is missing or isn't valid JSON");
    }

    /** A path value of the wrong type, such as a game id that isn't a UUID. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Map.of("error", "Invalid " + e.getName() + ": " + e.getValue());
    }
}
