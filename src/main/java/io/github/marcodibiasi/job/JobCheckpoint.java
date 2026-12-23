package io.github.marcodibiasi.job;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/**
 * A saved snapshot of a job's progress (the Memento), from which the job can resume on any Worker.
 *
 * <p>Only the job type that wrote the bytes interprets them; storage and network code copy them
 * unchanged, so a new job type needs no change there. Immutable: the bytes are copied on the way in
 * and on the way out.
 *
 * @param jobId the ID of the job that saved the checkpoint
 * @param jobType the type of the job that saved the checkpoint
 * @param state the job's saved state, as opaque bytes
 */
public record JobCheckpoint(UUID jobId, JobType jobType, byte[] state) {

    /**
     * Validates the arguments and copies the bytes.
     *
     * @param jobId the ID of the job that saved the checkpoint
     * @param jobType the type of the job that saved the checkpoint
     * @param state the job's saved state, as opaque bytes
     * @throws NullPointerException if any argument is {@code null}
     */
    public JobCheckpoint {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(jobType, "jobType");
        state = Objects.requireNonNull(state, "state").clone();
    }

    /**
     * Returns a copy of the job's saved state.
     *
     * @return a copy of the state bytes
     */
    @Override
    public byte[] state() {
        return state.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JobCheckpoint other
                && jobId.equals(other.jobId)
                && jobType == other.jobType
                && Arrays.equals(state, other.state);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(jobId, jobType) + Arrays.hashCode(state);
    }

    @Override
    public String toString() {
        return "JobCheckpoint[jobId=" + jobId + ", jobType=" + jobType + ", state=" + state.length + " bytes]";
    }
}
