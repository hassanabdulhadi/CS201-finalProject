package com.longshot.game;

/** A rule violation with a message that is safe to show to the player. */
public class GameException extends RuntimeException {
    public GameException(String message) { super(message); }
}
