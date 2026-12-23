package io.github.marcodibiasi.job;

/**
 * Parameters of a Monte Carlo estimation of pi.
 *
 * @param samples the number of random points to draw; greater than 0
 * @param seed the seed of the random generator; any value is valid
 */
public record MonteCarloPiParameters(long samples, long seed) implements JobParameters {

    /**
     * Validates the parameters.
     *
     * @param samples the number of random points to draw
     * @param seed the seed of the random generator
     * @throws IllegalArgumentException if {@code samples} is not greater than 0
     */
    public MonteCarloPiParameters {
        if (samples <= 0) {
            throw new IllegalArgumentException("Number of samples must be greater than 0, got " + samples);
        }
    }

    /**
     * Returns {@link JobType#MONTE_CARLO_PI}.
     *
     * @return {@link JobType#MONTE_CARLO_PI}
     */
    @Override
    public JobType jobType() {
        return JobType.MONTE_CARLO_PI;
    }
}
