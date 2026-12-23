package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JobSpecificationTest {

    private static final long STUB_RAM_BYTES = 1024;
    private static final long STUB_COST_OPERATIONS = 5000;
    private static final MonteCarloPiParameters PI = new MonteCarloPiParameters(1000, 1);

    private static final class StubDefinition implements JobDefinition<MonteCarloPiParameters, Double> {
        private final JobType type;

        StubDefinition(JobType type) {
            this.type = type;
        }

        @Override
        public JobType jobType() {
            return type;
        }

        @Override
        public long estimateCostOperations(MonteCarloPiParameters parameters) {
            return STUB_COST_OPERATIONS;
        }

        @Override
        public long estimateRamBytes(MonteCarloPiParameters parameters) {
            return STUB_RAM_BYTES;
        }

        @Override
        public Double decodeResult(byte[] output) {
            return 3.14;
        }
    }

    private static final StubDefinition PI_DEFINITION = new StubDefinition(JobType.MONTE_CARLO_PI);

    @Test
    void createReadsBackAllComponents() {
        JobSpecification spec = JobSpecification.create(PI_DEFINITION, PI, 2.0, 4096);
        assertEquals(4, spec.jobId().version());
        assertEquals(PI, spec.parameters());
        assertEquals(2.0, spec.cpuLimitCores());
        assertEquals(4096, spec.ramLimitBytes());
        assertEquals(STUB_RAM_BYTES, spec.estimatedRamBytes());
        assertEquals(STUB_COST_OPERATIONS, spec.estimatedCostOperations());
        assertEquals(JobType.MONTE_CARLO_PI, spec.jobType());
    }

    @Test
    void createGivesDifferentIds() {
        assertNotEquals(
                JobSpecification.create(PI_DEFINITION, PI, 1, 4096).jobId(),
                JobSpecification.create(PI_DEFINITION, PI, 1, 4096).jobId());
    }

    @Test
    void decimalCpuLimitIsAccepted() {
        assertEquals(0.5, JobSpecification.create(PI_DEFINITION, PI, 0.5, 4096).cpuLimitCores());
    }

    @Test
    void estimatedRamEqualToLimitIsAccepted() {
        assertEquals(STUB_RAM_BYTES,
                JobSpecification.create(PI_DEFINITION, PI, 1, STUB_RAM_BYTES).ramLimitBytes());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -0.5, Double.NaN, Double.POSITIVE_INFINITY})
    void invalidCpuLimitIsRejected(double cpu) {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> JobSpecification.create(PI_DEFINITION, PI, cpu, 4096));
        assertTrue(e.getMessage().contains("CPU limit"));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void nonPositiveRamLimitIsRejected(long ram) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new JobSpecification(UUID.randomUUID(), PI, 1, ram, 0, 0));
        assertTrue(e.getMessage().contains("RAM limit"));
    }

    @Test
    void estimatedRamAboveLimitIsRejectedByCreate() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> JobSpecification.create(PI_DEFINITION, PI, 1, STUB_RAM_BYTES - 1));
        assertTrue(e.getMessage().contains("Estimated RAM"));
    }

    @Test
    void estimatedRamAboveLimitIsRejectedByConstructor() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new JobSpecification(UUID.randomUUID(), PI, 1, 1024, 2048, 0));
        assertTrue(e.getMessage().contains("Estimated RAM"));
    }

    @Test
    void negativeEstimatesAreRejected() {
        IllegalArgumentException ram = assertThrows(IllegalArgumentException.class,
                () -> new JobSpecification(UUID.randomUUID(), PI, 1, 1024, -1, 0));
        assertTrue(ram.getMessage().contains("Estimated RAM"));
        IllegalArgumentException cost = assertThrows(IllegalArgumentException.class,
                () -> new JobSpecification(UUID.randomUUID(), PI, 1, 1024, 0, -1));
        assertTrue(cost.getMessage().contains("Estimated cost"));
    }

    @Test
    void definitionTypeDifferentFromParametersIsRejected() {
        StubDefinition matrixDefinition = new StubDefinition(JobType.MATRIX_MULTIPLICATION);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> JobSpecification.create(matrixDefinition, PI, 1, 4096));
        assertTrue(e.getMessage().contains("type"));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> new JobSpecification(null, PI, 1, 1024, 0, 0));
        assertThrows(NullPointerException.class,
                () -> new JobSpecification(UUID.randomUUID(), null, 1, 1024, 0, 0));
        assertThrows(NullPointerException.class, () -> JobSpecification.create(null, PI, 1, 1024));
        assertThrows(NullPointerException.class, () -> JobSpecification.create(PI_DEFINITION, null, 1, 1024));
    }
}
