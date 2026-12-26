package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MonteCarloPiDefinitionTest {

    private static final MonteCarloPiDefinition DEFINITION = new MonteCarloPiDefinition();
    private static final long MAX_SAMPLES_WITH_EXACT_COST = Long.MAX_VALUE / 12;

    private static long costOf(long samples) {
        return DEFINITION.estimateCostOperations(new MonteCarloPiParameters(samples, 1));
    }

    private static long ramOf(long samples) {
        return DEFINITION.estimateRamBytes(new MonteCarloPiParameters(samples, 1));
    }

    @Test
    void jobTypeIsMonteCarloPi() {
        assertEquals(JobType.MONTE_CARLO_PI, DEFINITION.jobType());
    }

    @Test
    void costIsPositiveForOneSample() {
        assertTrue(costOf(1) > 0);
    }

    @Test
    void costDoublesWhenSamplesDouble() {
        assertEquals(2 * costOf(1000), costOf(2000));
    }

    @Test
    void largestCostThatFitsIsExact() {
        assertEquals(MAX_SAMPLES_WITH_EXACT_COST * 12, costOf(MAX_SAMPLES_WITH_EXACT_COST));
    }

    @ParameterizedTest
    @ValueSource(longs = {MAX_SAMPLES_WITH_EXACT_COST + 1, Long.MAX_VALUE})
    void costThatDoesNotFitIsTheLargestLong(long samples) {
        assertEquals(Long.MAX_VALUE, costOf(samples));
    }

    @Test
    void ramIsSmallAndTheSameForAnyNumberOfSamples() {
        assertTrue(ramOf(1) > 0);
        assertTrue(ramOf(1) < 1024);
        assertEquals(ramOf(1), ramOf(Long.MAX_VALUE));
    }

    @Test
    void decodeResultReadsBackTheEstimate() {
        byte[] output = ByteBuffer.allocate(Double.BYTES).putDouble(3.140756).array();
        assertEquals(3.140756, DEFINITION.decodeResult(output));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 7, 9})
    void resultOfWrongLengthIsRejected(int length) {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> DEFINITION.decodeResult(new byte[length]));
        assertTrue(e.getMessage().contains("Result"));
    }

    @Test
    void specificationCarriesBothEstimates() {
        MonteCarloPiParameters parameters = new MonteCarloPiParameters(1000, 1);
        JobSpecification spec = JobSpecification.create(new MonteCarloPiDefinition(), parameters, 1, 4096);
        assertEquals(DEFINITION.estimateRamBytes(parameters), spec.estimatedRamBytes());
        assertEquals(DEFINITION.estimateCostOperations(parameters), spec.estimatedCostOperations());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> DEFINITION.estimateCostOperations(null));
        assertThrows(NullPointerException.class, () -> DEFINITION.estimateRamBytes(null));
        assertThrows(NullPointerException.class, () -> DEFINITION.decodeResult(null));
    }
}
