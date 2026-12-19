package com.clinware.stack;

/** Snapshot of the stack returned by most endpoints. See README for the JSON contract. */
public class StackState {
    public String[] items;
    public int size;
    public String top;
    public String min;

    public static StackState of(MinStack stack) {
        synchronized (stack) {
            long[] raw = stack.toArray();
            String[] items = new String[raw.length];
            for (int i = 0; i < raw.length; i++) {
                items[i] = Long.toString(raw[i]);
            }

            StackState s = new StackState();
            s.items = items;
            s.size = raw.length;
            if (raw.length == 0) {
                s.top = null;
                s.min = null;
            } else {
                s.top = items[raw.length - 1];
                s.min = Long.toString(stack.min());
            }
            return s;
        }
    }
}
