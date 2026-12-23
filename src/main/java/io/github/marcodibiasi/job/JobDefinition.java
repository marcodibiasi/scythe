package io.github.marcodibiasi.job;

/**
 * What every job type provides besides the computation itself: its estimates and how to read its
 * result. Implemented once per {@link JobType}.
 *
 * @param <P> the parameters of this job type
 * @param <R> the readable value of this job type's result
 */
public interface JobDefinition<P extends JobParameters, R> {

    /**
     * Returns the job type this definition describes.
     *
     * @return the job type
     */
    JobType jobType();

    /**
     * Estimates the work a job with the given parameters needs.
     *
     * <p>The unit is the approximate whole number of basic arithmetic operations (additions and
     * multiplications), the same for every job type so the costs of different jobs can be added;
     * for example, multiplying two 1000 x 1000 matrices costs about 2 * 10^9 operations. The value
     * only needs to be good enough to compare Workers.
     *
     * @param parameters the job's parameters
     * @return the estimated cost, in operations; not negative
     */
    long estimateCostOperations(P parameters);

    /**
     * Estimates the memory a job with the given parameters needs while running.
     *
     * @param parameters the job's parameters
     * @return the estimated RAM, in bytes; not negative
     */
    long estimateRamBytes(P parameters);

    /**
     * Turns the output bytes of a {@link JobResult} of this type into a readable value, such as a
     * number for pi or a matrix for matrix multiplication.
     *
     * @param output the result's output bytes
     * @return the readable value
     */
    R decodeResult(byte[] output);
}
