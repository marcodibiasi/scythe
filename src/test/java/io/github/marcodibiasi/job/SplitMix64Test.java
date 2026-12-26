package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SplitMix64Test {

    private static final int DRAWS = 1000;

    @Test
    void firstValuesMatchTheKnownOnes() {
        SplitMix64 random = new SplitMix64(1234567);
        assertEquals(Long.parseUnsignedLong("6457827717110365317"), random.nextLong());
        assertEquals(Long.parseUnsignedLong("3203168211198807973"), random.nextLong());
        assertEquals(Long.parseUnsignedLong("9817491932198370423"), random.nextLong());
        assertEquals(Long.parseUnsignedLong("4593380528125082431"), random.nextLong());
        assertEquals(Long.parseUnsignedLong("16408922859458223821"), random.nextLong());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 42, -7, Long.MIN_VALUE})
    void valuesMatchSplittableRandom(long seed) {
        SplitMix64 random = new SplitMix64(seed);
        SplittableRandom expected = new SplittableRandom(seed);
        for (int i = 0; i < DRAWS; i++) {
            assertEquals(expected.nextLong(), random.nextLong());
        }
    }

    @Test
    void generatorCreatedFromAStateContinuesWithTheSameValues() {
        SplitMix64 original = new SplitMix64(42);
        for (int i = 0; i < DRAWS; i++) {
            original.nextLong();
        }
        SplitMix64 restored = new SplitMix64(original.state());
        for (int i = 0; i < DRAWS; i++) {
            assertEquals(original.nextLong(), restored.nextLong());
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {42, Long.MAX_VALUE - 1})
    void stateAfterMatchesTheStateReachedByDrawing(long seed) {
        SplitMix64 random = new SplitMix64(seed);
        assertEquals(random.state(), SplitMix64.stateAfter(seed, 0));
        for (int i = 0; i < DRAWS; i++) {
            random.nextLong();
        }
        assertEquals(random.state(), SplitMix64.stateAfter(seed, DRAWS));
    }

    @Test
    void nextDoubleStaysFromZeroToOneExcluded() {
        SplitMix64 random = new SplitMix64(42);
        for (int i = 0; i < DRAWS; i++) {
            double value = random.nextDouble();
            assertTrue(value >= 0 && value < 1, "Out of range: " + value);
        }
    }
}
