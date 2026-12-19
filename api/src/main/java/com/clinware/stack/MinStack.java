package com.clinware.stack;

/**
 * A stack of signed 64-bit integers that can also report its minimum.
 *
 * RULES (see README):
 *  - Write this from scratch. Do NOT use any java.util collection
 *    (ArrayList, LinkedList, Stack, Deque, ArrayDeque, PriorityQueue, ...)
 *    or any third-party data-structure library. Plain Java arrays are allowed.
 *  - push, pop, peek, min and size must be O(1). push may be amortised O(1).
 *  - The stack has no fixed capacity.
 *
 * You may add fields, private helpers and extra classes, but keep the
 * public method signatures below.
 */
public class MinStack {

    private static final int INITIAL_CAPACITY = 16;

    private long[] values = new long[INITIAL_CAPACITY];
    private long[] mins = new long[INITIAL_CAPACITY];
    private int size = 0;

    /** Pushes a value onto the top of the stack. */
    public synchronized void push(long value) {
        if (size == values.length) {
            resize(grownCapacity(values.length));
        }
        values[size] = value;
        mins[size] = (size == 0) ? value : Math.min(value, mins[size - 1]);
        size++;
    }

    /** Removes and returns the top value. */
    public synchronized long pop() {
        if (size == 0) {
            throw new IllegalStateException("Cannot pop: the stack is empty");
        }
        long popped = values[--size];
        if (values.length > INITIAL_CAPACITY && size <= values.length / 4) {
            resize(Math.max(INITIAL_CAPACITY, values.length / 2));
        }
        return popped;
    }

    /** Returns the top value without removing it. */
    public synchronized long peek() {
        if (size == 0) {
            throw new IllegalStateException("Cannot peek: the stack is empty");
        }
        return values[size - 1];
    }

    /** Returns the smallest value currently in the stack. Must be O(1). */
    public synchronized long min() {
        if (size == 0) {
            throw new IllegalStateException("Cannot get min: the stack is empty");
        }
        return mins[size - 1];
    }

    /** Number of values in the stack. */
    public synchronized int size() {
        return size;
    }

    /** True when the stack holds no values. */
    public synchronized boolean isEmpty() {
        return size == 0;
    }

    /** Copy of the values, index 0 = bottom, last index = top. O(n) is fine here. */
    public synchronized long[] toArray() {
        long[] copy = new long[size];
        System.arraycopy(values, 0, copy, 0, size);
        return copy;
    }

    /** Resets the stack to empty. */
    synchronized void clear() {
        size = 0;
        if (values.length > INITIAL_CAPACITY) {
            values = new long[INITIAL_CAPACITY];
            mins = new long[INITIAL_CAPACITY];
        }
    }

    private int grownCapacity(int currentCapacity) {
        if (currentCapacity == Integer.MAX_VALUE) {
            throw new OutOfMemoryError("Stack capacity limit reached");
        }
        int doubled = currentCapacity << 1;
        return (doubled < 0) ? Integer.MAX_VALUE : doubled;
    }

    private void resize(int newCapacity) {
        long[] nextValues = new long[newCapacity];
        long[] nextMins = new long[newCapacity];
        System.arraycopy(values, 0, nextValues, 0, size);
        System.arraycopy(mins, 0, nextMins, 0, size);
        values = nextValues;
        mins = nextMins;
    }
}
