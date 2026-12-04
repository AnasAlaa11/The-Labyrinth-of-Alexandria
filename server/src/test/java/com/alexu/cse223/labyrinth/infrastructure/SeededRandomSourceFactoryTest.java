package com.alexu.cse223.labyrinth.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import org.junit.jupiter.api.Test;

class SeededRandomSourceFactoryTest {

    @Test
    void eachCreateCallReturnsAnIndependentSourceInitializedFromTheExactSeed() {
        SeededRandomSourceFactory factory = new SeededRandomSourceFactory();
        long seed = 987654321L;
        RandomSource first = factory.create(seed);
        RandomSource second = factory.create(seed);
        RandomSource control = factory.create(seed);

        assertNotSame(first, second);
        assertEquals(first.nextInt(1000), second.nextInt(1000));

        // Consuming the first session's next value must not advance the second session's stream.
        first.nextDouble();
        control.nextInt(1000);
        assertEquals(control.nextDouble(), second.nextDouble());
    }
}
