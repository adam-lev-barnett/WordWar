package org.words.wordwar.dto;

/**
 * Immutable transport schema for targeted notifications.
 */
public record GameNotification(
        String message,
        String targetPlayerId
) {}
