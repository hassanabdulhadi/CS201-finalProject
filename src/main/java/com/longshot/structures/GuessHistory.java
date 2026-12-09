package com.longshot.structures;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The guesses typed for the current prompt, newest first. An {@link ArrayDeque} used as a <b>stack</b>:
 * {@code push} and {@code pop} are O(1), iteration goes from the top (newest) down. When the stack is full the
 * oldest guess is dropped from the bottom with {@code removeLast} (also O(1)).
 * {@code ArrayDeque} is preferred over the legacy synchronized {@link java.util.Stack}.
 */
public final class GuessHistory {

    private final Deque<String> stack = new ArrayDeque<>();
    private final int capacity;

    public GuessHistory(int capacity) { this.capacity = capacity; }

    public void push(String guess) {
        stack.push(guess);
        if (stack.size() > capacity) stack.removeLast();
    }

    /** Removes and returns the newest guess, or null. */
    public String pop() { return stack.poll(); }

    public String peek() { return stack.peek(); }

    public int size() { return stack.size(); }

    public void clear() { stack.clear(); }

    /** Newest first. */
    public List<String> newestFirst() { return new ArrayList<>(stack); }
}
