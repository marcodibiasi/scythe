package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.util.SplittableRandom;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MonteCarloPiJobTest {

    private static final long SEED = 42;
    private static final long SAMPLES = 95;
    private static final long BATCH_SAMPLES = 10;
    private static final int STEPS = 10;

    private static JobSpecification specificationOf(long samples, long seed) {
        return JobSpecification.create(
                new MonteCarloPiDefinition(), new MonteCarloPiParameters(samples, seed), 1, 4096);
    }

    private static JobResult runToEnd(Job job) {
        while (!job.isComplete()) {
            job.step();
        }
        return job.result();
    }

    private static double decode(JobResult result) {
        return new MonteCarloPiDefinition().decodeResult(result.output());
    }

    /** The estimate of pi, calculated without the classes under test. */
    private static double expectedEstimate(long samples, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        long inside = 0;
        for (long i = 0; i < samples; i++) {
            double x = (random.nextLong() >>> 11) * 0x1.0p-53;
            double y = (random.nextLong() >>> 11) * 0x1.0p-53;
            if (x * x + y * y <= 1.0) {
                inside++;
            }
        }
        return 4.0 * inside / samples;
    }

    private static MonteCarloPiJob jobAfterSteps(JobSpecification specification, int steps) {
        MonteCarloPiJob job = new MonteCarloPiJob(specification, BATCH_SAMPLES);
        for (int i = 0; i < steps; i++) {
            job.step();
        }
        return job;
    }

    private static byte[] stateOf(long samplesDone, long pointsInside, long generatorState) {
        return ByteBuffer.allocate(3 * Long.BYTES)
                .putLong(samplesDone)
                .putLong(pointsInside)
                .putLong(generatorState)
                .array();
    }

    private static long generatorStateAfter(long samplesDone) {
        return SplitMix64.stateAfter(SEED, 2 * samplesDone);
    }

    private static void assertRestoreRejects(Job job, JobCheckpoint checkpoint, String expectedInMessage) {
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> job.restore(checkpoint));
        assertTrue(e.getMessage().contains(expectedInMessage), e.getMessage());
    }

    // Computation

    @Test
    void sameSamplesAndSeedGiveIdenticalOutput() {
        JobResult first = runToEnd(new MonteCarloPiJob(specificationOf(10_000, SEED)));
        JobResult second = runToEnd(new MonteCarloPiJob(specificationOf(10_000, SEED)));
        assertArrayEquals(first.output(), second.output());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 7, 1000})
    void batchSizeDoesNotChangeTheResult(long batchSamples) {
        JobSpecification specification = specificationOf(10_000, SEED);
        JobResult expected = runToEnd(new MonteCarloPiJob(specification));
        assertEquals(expected, runToEnd(new MonteCarloPiJob(specification, batchSamples)));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 42, 2026})
    void oneMillionSamplesGiveAValueCloseToPi(long seed) {
        assertEquals(Math.PI, decode(runToEnd(new MonteCarloPiJob(specificationOf(1_000_000, seed)))), 0.01);
    }

    @Test
    void knownSeedGivesTheKnownEstimate() {
        assertEquals(3.140756, decode(runToEnd(new MonteCarloPiJob(specificationOf(1_000_000, 42)))));
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "7, 1", "10, 1", "95, 10"})
    void drawsExactlyTheRequestedSamples(long samples, int expectedSteps) {
        MonteCarloPiJob job = new MonteCarloPiJob(specificationOf(samples, SEED), BATCH_SAMPLES);
        int steps = 0;
        while (!job.isComplete()) {
            job.step();
            steps++;
        }
        assertEquals(expectedSteps, steps);
        ByteBuffer state = ByteBuffer.wrap(job.saveCheckpoint().state());
        assertEquals(samples, state.getLong(0));
        assertEquals(generatorStateAfter(samples), state.getLong(2 * Long.BYTES));
        assertEquals(expectedEstimate(samples, SEED), decode(job.result()));
    }

    @Test
    void stepOnACompleteJobIsRejected() {
        MonteCarloPiJob job = jobAfterSteps(specificationOf(SAMPLES, SEED), STEPS);
        assertTrue(job.isComplete());
        assertThrows(IllegalStateException.class, job::step);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, STEPS - 1})
    void resultOfAnIncompleteJobIsRejected(int steps) {
        MonteCarloPiJob job = jobAfterSteps(specificationOf(SAMPLES, SEED), steps);
        assertFalse(job.isComplete());
        assertThrows(IllegalStateException.class, job::result);
    }

    @Test
    void resultCarriesTheIdAndTypeOfTheSpecification() {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        MonteCarloPiJob job = new MonteCarloPiJob(specification, BATCH_SAMPLES);
        assertSame(specification, job.specification());
        JobResult result = runToEnd(job);
        assertEquals(specification.jobId(), result.jobId());
        assertEquals(JobType.MONTE_CARLO_PI, result.jobType());
    }

    @Test
    void specificationOfAnotherJobTypeIsRejected() {
        JobSpecification matrix = new JobSpecification(
                UUID.randomUUID(),
                new MatrixMultiplicationParameters(10, MatrixInputSource.FORMULA, null),
                1, 4096, 0, 0);
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> new MonteCarloPiJob(matrix));
        assertTrue(e.getMessage().contains("MONTE_CARLO_PI"), e.getMessage());
        assertTrue(e.getMessage().contains("MATRIX_MULTIPLICATION"), e.getMessage());
    }

    @Test
    void nullSpecificationIsRejected() {
        assertThrows(NullPointerException.class, () -> new MonteCarloPiJob(null));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void batchSizeNotGreaterThanZeroIsRejected(long batchSamples) {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> new MonteCarloPiJob(specification, batchSamples));
        assertTrue(e.getMessage().contains("Batch samples"), e.getMessage());
    }

    // Checkpoint and restore

    @ParameterizedTest
    @ValueSource(ints = {0, 4, STEPS})
    void restoredJobGivesTheSameResultAsAnUninterruptedRun(int stepsBeforeSave) {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        JobResult expected = runToEnd(new MonteCarloPiJob(specification, BATCH_SAMPLES));
        JobCheckpoint checkpoint = jobAfterSteps(specification, stepsBeforeSave).saveCheckpoint();

        MonteCarloPiJob restored = new MonteCarloPiJob(specification, BATCH_SAMPLES);
        restored.restore(checkpoint);

        assertEquals(checkpoint, restored.saveCheckpoint());
        assertEquals(stepsBeforeSave == STEPS, restored.isComplete());
        assertEquals(expected, runToEnd(restored));
    }

    @Test
    void severalStopsInOneRunDoNotChangeTheResult() {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        JobResult expected = runToEnd(new MonteCarloPiJob(specification, BATCH_SAMPLES));
        MonteCarloPiJob job = new MonteCarloPiJob(specification, BATCH_SAMPLES);
        while (!job.isComplete()) {
            job.step();
            JobCheckpoint checkpoint = job.saveCheckpoint();
            job = new MonteCarloPiJob(specification, BATCH_SAMPLES);
            job.restore(checkpoint);
        }
        assertEquals(expected, job.result());
    }

    @Test
    void jobWithAnotherBatchSizeCanResume() {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        JobResult expected = runToEnd(new MonteCarloPiJob(specification, BATCH_SAMPLES));
        MonteCarloPiJob restored = new MonteCarloPiJob(specification, 7);
        restored.restore(jobAfterSteps(specification, 4).saveCheckpoint());
        assertEquals(expected, runToEnd(restored));
    }

    @Test
    void checkpointOfAnotherJobIsRejected() {
        MonteCarloPiJob job = jobAfterSteps(specificationOf(SAMPLES, SEED), 4);
        byte[] state = job.saveCheckpoint().state();
        assertRestoreRejects(job, new JobCheckpoint(UUID.randomUUID(), JobType.MONTE_CARLO_PI, state), "job ID");
    }

    @Test
    void checkpointOfAnotherJobTypeIsRejected() {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        MonteCarloPiJob job = jobAfterSteps(specification, 4);
        byte[] state = job.saveCheckpoint().state();
        assertRestoreRejects(
                job, new JobCheckpoint(specification.jobId(), JobType.MATRIX_MULTIPLICATION, state), "job type");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 23, 25})
    void checkpointOfWrongLengthIsRejected(int length) {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        assertRestoreRejects(
                new MonteCarloPiJob(specification, BATCH_SAMPLES),
                new JobCheckpoint(specification.jobId(), JobType.MONTE_CARLO_PI, new byte[length]),
                "24 bytes");
    }

    @ParameterizedTest
    @CsvSource({
        "-1, 0, Samples done must not be negative",
        "10, -1, Points inside must not be negative",
        "96, 50, Samples done must not exceed",
        "10, 11, Points inside must not exceed"
    })
    void impossibleCountersAreRejected(long samplesDone, long pointsInside, String expectedInMessage) {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        byte[] state = stateOf(samplesDone, pointsInside, generatorStateAfter(samplesDone));
        assertRestoreRejects(
                new MonteCarloPiJob(specification, BATCH_SAMPLES),
                new JobCheckpoint(specification.jobId(), JobType.MONTE_CARLO_PI, state),
                expectedInMessage);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 1})
    void generatorStateThatDoesNotMatchTheSamplesDoneIsRejected(long difference) {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        byte[] state = stateOf(10, 8, generatorStateAfter(10) + difference);
        assertRestoreRejects(
                new MonteCarloPiJob(specification, BATCH_SAMPLES),
                new JobCheckpoint(specification.jobId(), JobType.MONTE_CARLO_PI, state),
                "Generator state");
    }

    @Test
    void rejectedRestoreLeavesTheProgressUnchanged() {
        JobSpecification specification = specificationOf(SAMPLES, SEED);
        JobResult expected = runToEnd(new MonteCarloPiJob(specification, BATCH_SAMPLES));
        MonteCarloPiJob job = jobAfterSteps(specification, 4);
        JobCheckpoint before = job.saveCheckpoint();

        assertRestoreRejects(
                job,
                new JobCheckpoint(
                        UUID.randomUUID(), JobType.MONTE_CARLO_PI, stateOf(10, 8, generatorStateAfter(10))),
                "job ID");
        assertEquals(before, job.saveCheckpoint());

        assertRestoreRejects(
                job,
                new JobCheckpoint(
                        specification.jobId(),
                        JobType.MONTE_CARLO_PI,
                        stateOf(10, 8, generatorStateAfter(10) + 1)),
                "Generator state");
        assertEquals(before, job.saveCheckpoint());

        assertEquals(expected, runToEnd(job));
    }

    @Test
    void nullCheckpointIsRejected() {
        MonteCarloPiJob job = new MonteCarloPiJob(specificationOf(SAMPLES, SEED), BATCH_SAMPLES);
        assertThrows(NullPointerException.class, () -> job.restore(null));
    }
}
