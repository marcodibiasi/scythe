package io.github.marcodibiasi.job;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/**
 * The output of a job that ended {@link JobState#COMPLETED}.
 *
 * <p>Decode the bytes with the type's {@link JobDefinition#decodeResult(byte[])}. Immutable: the
 * bytes are copied on the way in and on the way out.
 *
 * @param jobId the ID of the job that produced the result
 * @param jobType the type of the job that produced the result
 * @param output the job's output, as opaque bytes
 */
public record JobResult(UUID jobId, JobType jobType, byte[] output) {

    /**
     * Validates the arguments and copies the bytes.
     *
     * @param jobId the ID of the job that produced the result
     * @param jobType the type of the job that produced the result
     * @param output the job's output, as opaque bytes
     * @throws NullPointerException if any argument is {@code null}
     */
    public JobResult {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(jobType, "jobType");
        output = Objects.requireNonNull(output, "output").clone();
    }

    /**
     * Returns a copy of the job's output.
     *
     * @return a copy of the output bytes
     */
    @Override
    public byte[] output() {
        return output.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JobResult other
                && jobId.equals(other.jobId)
                && jobType == other.jobType
                && Arrays.equals(output, other.output);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(jobId, jobType) + Arrays.hashCode(output);
    }

    @Override
    public String toString() {
        return "JobResult[jobId=" + jobId + ", jobType=" + jobType + ", output=" + output.length + " bytes]";
    }
}
