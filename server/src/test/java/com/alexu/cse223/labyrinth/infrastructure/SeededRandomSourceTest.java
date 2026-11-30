package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import org.junit.jupiter.api.Test;

class SeededRandomSourceTest {

    @Test
    void sameSeedGivesTheSameSequence() {
        RandomSource a = new SeededRandomSourceFactory().create(123);
        RandomSource b = new SeededRandomSource(123);
        for (int i = 0; i < 50; i++) {
            assertEquals(a.nextDouble(), b.nextDouble());
            assertEquals(a.nextInt(17), b.nextInt(17));
        }
    }

    @Test
    void valuesStayInTheDocumentedRanges() {
        RandomSource r = new SeededRandomSource(5);
        for (int i = 0; i < 500; i++) {
            double d = r.nextDouble();
            int n = r.nextInt(4);
            assertTrue(d >= 0.0 && d < 1.0);
            assertTrue(n >= 0 && n < 4);
        }
    }
}
