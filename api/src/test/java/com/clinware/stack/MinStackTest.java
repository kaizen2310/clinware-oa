package com.clinware.stack;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinStackTest {

    @Test
    void pushPopIsLastInFirstOut() {
        MinStack s = new MinStack();
        s.push(1);
        s.push(2);
        s.push(3);
        assertEquals(3, s.pop());
        assertEquals(2, s.pop());
        assertEquals(1, s.pop());
        assertTrue(s.isEmpty());
        assertEquals(0, s.size());
    }

    @Test
    void peekDoesNotRemove() {
        MinStack s = new MinStack();
        s.push(10);
        assertEquals(10, s.peek());
        assertEquals(1, s.size());
        assertFalse(s.isEmpty());
    }

    @Test
    void minTracksSmallestValueIncludingDuplicatesAndExtremes() {
        MinStack s = new MinStack();
        s.push(5);
        s.push(2);
        s.push(8);
        assertEquals(2, s.min());
        s.pop();
        s.pop();
        assertEquals(5, s.min());

        s.push(Long.MAX_VALUE);
        s.push(2);
        s.push(2);
        s.push(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, s.min());
        assertEquals(Long.MIN_VALUE, s.pop());
        assertEquals(2, s.min());
        assertEquals(2, s.pop());
        assertEquals(2, s.min());
        assertEquals(2, s.pop());
        assertEquals(5, s.min());
    }

    @Test
    void toArrayReturnsBottomToTopCopy() {
        MinStack s = new MinStack();
        assertArrayEquals(new long[0], s.toArray());
        s.push(5);
        s.push(2);
        s.push(8);
        long[] arr = s.toArray();
        assertArrayEquals(new long[]{5, 2, 8}, arr);
        arr[0] = 999;
        assertArrayEquals(new long[]{5, 2, 8}, s.toArray());
    }

    @Test
    void growsBeyondInitialCapacityAndShrinksSafely() {
        MinStack s = new MinStack();
        int count = 2000;
        for (int i = count; i >= 1; i--) {
            s.push(i);
            assertEquals(i, s.min());
        }
        assertEquals(count, s.size());
        for (int i = 1; i <= count; i++) {
            assertEquals(i, s.min());
            assertEquals(i, s.pop());
        }
        assertTrue(s.isEmpty());
        s.push(42);
        assertEquals(42, s.peek());
        assertEquals(42, s.min());
    }

    @Test
    void emptyOperationsThrow() {
        MinStack s = new MinStack();
        assertThrows(IllegalStateException.class, s::pop);
        assertThrows(IllegalStateException.class, s::peek);
        assertThrows(IllegalStateException.class, s::min);
    }

    @Test
    void concurrentOperationsMaintainConsistency() throws Exception {
        MinStack s = new MinStack();
        int threads = 8;
        int pushesPerThread = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int tid = t;
                tasks.add(() -> {
                    for (int i = 0; i < pushesPerThread; i++) {
                        s.push(tid * 1000L + i);
                        s.min();
                        s.peek();
                    }
                    return null;
                });
            }
            for (Future<Void> f : pool.invokeAll(tasks)) {
                f.get();
            }
            assertEquals(threads * pushesPerThread, s.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
