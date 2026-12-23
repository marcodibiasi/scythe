package io.github.marcodibiasi.job;

/**
 * The computation of one job. It holds no lifecycle state: the executor pairs it with a
 * {@link JobLifecycle}.
 */
public interface Job {

    /**
     * Returns the job's specification.
     *
     * @return the specification
     */
    JobSpecification specification();

    /**
     * Runs one bounded unit of work. Pausing happens between steps. A runtime exception thrown from
     * here means the job failed.
     *
     * @throws IllegalStateException if the job is already complete
     */
    void step();

    /**
     * Tells whether all the work is done.
     *
     * @return {@code true} once the result is available
     */
    boolean isComplete();

    /**
     * Saves the job's progress.
     *
     * @return a checkpoint carrying this job's ID and type
     */
    JobCheckpoint saveCheckpoint();

    /**
     * Restores the job's progress from a checkpoint.
     *
     * @param checkpoint a checkpoint saved by this job, possibly on another Worker
     * @throws IllegalArgumentException if the checkpoint's job ID or type differs from the
     *     specification's
     */
    void restore(JobCheckpoint checkpoint);

    /**
     * Returns the job's result.
     *
     * @return the result, carrying this job's ID and type
     * @throws IllegalStateException if the job is not complete
     */
    JobResult result();
}
