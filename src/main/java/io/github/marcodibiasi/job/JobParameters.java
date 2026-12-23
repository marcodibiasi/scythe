package io.github.marcodibiasi.job;

/**
 * The user-chosen parameters of a job, one implementation per {@link JobType}.
 *
 * <p>Internal tuning such as batch size or block size is not a parameter: it stays inside each job
 * implementation.
 */
public sealed interface JobParameters permits MonteCarloPiParameters, MatrixMultiplicationParameters {

    /**
     * Returns the job type these parameters belong to.
     *
     * @return the job type
     */
    JobType jobType();
}
