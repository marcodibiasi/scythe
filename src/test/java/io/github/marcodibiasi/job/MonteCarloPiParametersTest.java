package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MonteCarloPiParametersTest {

    @Test
    void validValuesReadBack() {
        MonteCarloPiParameters parameters = new MonteCarloPiParameters(1_000_000L, -42L);
        assertEquals(1_000_000L, parameters.samples());
        assertEquals(-42L, parameters.seed());
    }

    @Test
    void jobTypeIsMonteCarloPi() {
        assertEquals(JobType.MONTE_CARLO_PI, new MonteCarloPiParameters(1, 0).jobType());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void nonPositiveSamplesAreRejected(long samples) {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> new MonteCarloPiParameters(samples, 7));
        assertTrue(e.getMessage().contains("Number of samples"));
    }
}
