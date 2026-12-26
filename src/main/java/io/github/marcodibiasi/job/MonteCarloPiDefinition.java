package io.github.marcodibiasi.job;

import java.nio.ByteBuffer;
import java.util.Objects;

/** The estimates and the result format of the {@link JobType#MONTE_CARLO_PI} job type. Stateless. */
public final class MonteCarloPiDefinition implements JobDefinition<MonteCarloPiParameters, Double> {

    /**
     * Additions and multiplications per sample: two random numbers (2 additions, 4 multiplications),
     * their conversion to a number between 0 and 1 (2 multiplications), {@code x * x + y * y}
     * (2 multiplications, 1 addition) and the count of points inside (1 addition). Bit shifts,
     * comparisons and the loop counter are left out.
     */
    private static final long OPERATIONS_PER_SAMPLE = 12;

    /**
     * The job object, its generator, its specification with ID and parameters, and one checkpoint:
     * about 300 to 400 bytes, rounded up.
     */
    private static final long RAM_BYTES = 512;

    /** Creates the definition. */
    public MonteCarloPiDefinition() {
    }

    @Override
    public JobType jobType() {
        return JobType.MONTE_CARLO_PI;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The cost grows in proportion to the number of samples. When the real number does not fit in
     * a {@code long}, the estimate is {@link Long#MAX_VALUE}.
     *
     * @throws NullPointerException if {@code parameters} is {@code null}
     */
    @Override
    public long estimateCostOperations(MonteCarloPiParameters parameters) {
        Objects.requireNonNull(parameters, "parameters");
        if (parameters.samples() > Long.MAX_VALUE / OPERATIONS_PER_SAMPLE) {
            return Long.MAX_VALUE;
        }
        return parameters.samples() * OPERATIONS_PER_SAMPLE;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The estimate is the same for any number of samples. It covers only the job's own data and
     * leaves out the memory Java itself needs to run.
     *
     * @throws NullPointerException if {@code parameters} is {@code null}
     */
    @Override
    public long estimateRamBytes(MonteCarloPiParameters parameters) {
        Objects.requireNonNull(parameters, "parameters");
        return RAM_BYTES;
    }

    /**
     * Reads the estimate of pi from the output bytes of a {@link JobResult} of this type.
     *
     * @param output the result's output bytes: one {@code double}, 8 bytes in big-endian order
     * @return the estimate of pi
     * @throws NullPointerException if {@code output} is {@code null}
     * @throws IllegalArgumentException if {@code output} is not 8 bytes long
     */
    @Override
    public Double decodeResult(byte[] output) {
        Objects.requireNonNull(output, "output");
        if (output.length != Double.BYTES) {
            throw new IllegalArgumentException(
                    "Result must be " + Double.BYTES + " bytes, got " + output.length);
        }
        return ByteBuffer.wrap(output).getDouble();
    }
}
