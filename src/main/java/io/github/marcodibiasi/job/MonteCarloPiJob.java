package io.github.marcodibiasi.job;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Estimates pi by drawing random points in a square and counting those inside the quarter circle.
 *
 * <p>The job computes on a single thread, so a CPU limit above 1 core does not make it faster. The
 * result depends only on the number of samples and the seed, never on pauses or on the Worker. An
 * instance is not safe for use by several threads at once.
 */
public final class MonteCarloPiJob implements Job {

    /**
     * Samples per step: a pause waits for the end of the current step, so this keeps one well under
     * 100 ms. It never affects the result, so it can change without breaking saved checkpoints.
     */
    private static final long BATCH_SAMPLES = 10_000_000;

    /** Samples done, points inside and generator state, each a {@code long}. */
    private static final int CHECKPOINT_BYTES = 3 * Long.BYTES;

    private final JobSpecification specification;
    private final MonteCarloPiParameters parameters;
    private final long batchSamples;
    private SplitMix64 random;
    private long samplesDone;
    private long pointsInside;

    /**
     * Creates a job that has not started yet.
     *
     * @param specification the job's specification, with {@link MonteCarloPiParameters}
     * @throws NullPointerException if {@code specification} is {@code null}
     * @throws IllegalArgumentException if the specification is of another job type
     */
    public MonteCarloPiJob(JobSpecification specification) {
        this(specification, BATCH_SAMPLES);
    }

    /** Creates a job with its own number of samples per step, greater than 0; for tests. */
    MonteCarloPiJob(JobSpecification specification, long batchSamples) {
        this.specification = Objects.requireNonNull(specification, "specification");
        if (!(specification.parameters() instanceof MonteCarloPiParameters piParameters)) {
            throw new IllegalArgumentException(
                    "Job type must be " + JobType.MONTE_CARLO_PI + ", got " + specification.jobType());
        }
        if (batchSamples <= 0) {
            throw new IllegalArgumentException("Batch samples must be greater than 0, got " + batchSamples);
        }
        this.parameters = piParameters;
        this.batchSamples = batchSamples;
        this.random = new SplitMix64(piParameters.seed());
    }

    @Override
    public JobSpecification specification() {
        return specification;
    }

    @Override
    public void step() {
        if (isComplete()) {
            throw new IllegalStateException("Job is already complete");
        }
        long samples = Math.min(batchSamples, parameters.samples() - samplesDone);
        long inside = 0;
        for (long i = 0; i < samples; i++) {
            // Always exactly two draws per sample: restore() relies on it to check the generator state.
            double x = random.nextDouble();
            double y = random.nextDouble();
            if (x * x + y * y <= 1.0) {
                inside++;
            }
        }
        samplesDone += samples;
        pointsInside += inside;
    }

    @Override
    public boolean isComplete() {
        return samplesDone == parameters.samples();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Allowed at any time, including before the first step and after the last. The state is 24
     * bytes: the samples done, the points inside the circle and the generator's state, each a
     * {@code long} in big-endian order.
     */
    @Override
    public JobCheckpoint saveCheckpoint() {
        byte[] state = ByteBuffer.allocate(CHECKPOINT_BYTES)
                .putLong(samplesDone)
                .putLong(pointsInside)
                .putLong(random.state())
                .array();
        return new JobCheckpoint(specification.jobId(), specification.jobType(), state);
    }

    /**
     * {@inheritDoc}
     *
     * <p>A rejected checkpoint leaves the job's progress unchanged. A wrong but possible number of
     * points inside the circle cannot be detected.
     *
     * @throws NullPointerException if {@code checkpoint} is {@code null}
     * @throws IllegalArgumentException if the checkpoint's job ID or type differs from the
     *     specification's, or its state is impossible: not 24 bytes, a negative number of samples
     *     done or points inside, more samples done than requested, more points inside than samples
     *     done, or a generator state that does not match the samples done
     */
    @Override
    public void restore(JobCheckpoint checkpoint) {
        Objects.requireNonNull(checkpoint, "checkpoint");
        if (!checkpoint.jobId().equals(specification.jobId())) {
            throw new IllegalArgumentException("Checkpoint job ID must be " + specification.jobId()
                    + ", got " + checkpoint.jobId());
        }
        if (checkpoint.jobType() != specification.jobType()) {
            throw new IllegalArgumentException("Checkpoint job type must be " + specification.jobType()
                    + ", got " + checkpoint.jobType());
        }
        byte[] state = checkpoint.state();
        if (state.length != CHECKPOINT_BYTES) {
            throw new IllegalArgumentException(
                    "Checkpoint state must be " + CHECKPOINT_BYTES + " bytes, got " + state.length);
        }
        ByteBuffer buffer = ByteBuffer.wrap(state);
        long savedSamplesDone = buffer.getLong();
        long savedPointsInside = buffer.getLong();
        long savedGeneratorState = buffer.getLong();
        if (savedSamplesDone < 0) {
            throw new IllegalArgumentException("Samples done must not be negative, got " + savedSamplesDone);
        }
        if (savedPointsInside < 0) {
            throw new IllegalArgumentException("Points inside must not be negative, got " + savedPointsInside);
        }
        if (savedSamplesDone > parameters.samples()) {
            throw new IllegalArgumentException("Samples done must not exceed the " + parameters.samples()
                    + " requested, got " + savedSamplesDone);
        }
        if (savedPointsInside > savedSamplesDone) {
            throw new IllegalArgumentException("Points inside must not exceed the " + savedSamplesDone
                    + " samples done, got " + savedPointsInside);
        }
        // 2 * savedSamplesDone may overflow; stateAfter() wraps around the same way, so it stays right.
        long expectedGeneratorState = SplitMix64.stateAfter(parameters.seed(), 2 * savedSamplesDone);
        if (savedGeneratorState != expectedGeneratorState) {
            throw new IllegalArgumentException("Generator state must be " + expectedGeneratorState + " after "
                    + savedSamplesDone + " samples, got " + savedGeneratorState);
        }
        samplesDone = savedSamplesDone;
        pointsInside = savedPointsInside;
        random = new SplitMix64(savedGeneratorState);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The output is the estimate of pi; read it with
     * {@link MonteCarloPiDefinition#decodeResult(byte[])}.
     */
    @Override
    public JobResult result() {
        if (!isComplete()) {
            throw new IllegalStateException("Job is not complete: " + samplesDone + " of "
                    + parameters.samples() + " samples done");
        }
        double estimate = 4.0 * pointsInside / parameters.samples();
        byte[] output = ByteBuffer.allocate(Double.BYTES).putDouble(estimate).array();
        return new JobResult(specification.jobId(), specification.jobType(), output);
    }
}
