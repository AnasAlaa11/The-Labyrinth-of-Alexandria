package com.alexu.cse223.labyrinth.support;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.util.ArrayDeque;
import java.util.Deque;

/** Test double for {@link RandomSource}: returns prepared numbers in order and counts how many were drawn. */
public final class ScriptedRandom implements RandomSource {

    private final Deque<Double> doubles = new ArrayDeque<>();
    private final Deque<Integer> ints = new ArrayDeque<>();
    public int draws;

    public ScriptedRandom doubles(double... v) {
        for (double d : v) {
            doubles.add(d);
        }
        return this;
    }

    public ScriptedRandom ints(int... v) {
        for (int i : v) {
            ints.add(i);
        }
        return this;
    }

    @Override
    public double nextDouble() {
        draws++;
        return doubles.isEmpty() ? 0.99 : doubles.poll();
    }

    @Override
    public int nextInt(int bound) {
        draws++;
        return ints.isEmpty() ? 0 : ints.poll() % bound;
    }
}
