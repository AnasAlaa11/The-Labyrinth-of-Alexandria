package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import org.junit.jupiter.api.Test;

class SeededRandomSourceTest {

    @Test
    void sameSeedGivesTheSameIntAndDoubleSequences() {
        RandomSource first = new SeededRandomSource(123L);
        RandomSource second = new SeededRandomSource(123L);

        for (int i = 0; i < 50; i++) {
            assertEquals(first.nextInt(17), second.nextInt(17));
            assertEquals(first.nextDouble(), second.nextDouble());
        }
    }

    @Test
    void nextIntStaysWithinRepresentativeBounds() {
        RandomSource random = new SeededRandomSource(5L);
        int[] bounds = {1, 2, 17, 256, Integer.MAX_VALUE};

        for (int bound : bounds) {
            for (int i = 0; i < 100; i++) {
                int value = random.nextInt(bound);
                assertTrue(value >= 0 && value < bound,
                        () -> "value " + value + " must be in [0, " + bound + ")");
            }
        }
    }

    @Test
    void nextIntRejectsNonPositiveBoundsUsingJavaRandomContract() {
        RandomSource random = new SeededRandomSource(5L);

        assertThrows(IllegalArgumentException.class, () -> random.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(-1));
    }

    @Test
    void nextDoubleStaysInTheDocumentedRange() {
        RandomSource random = new SeededRandomSource(5L);
        for (int i = 0; i < 500; i++) {
            double value = random.nextDouble();
            assertTrue(value >= 0.0 && value < 1.0);
        }
    }
}
