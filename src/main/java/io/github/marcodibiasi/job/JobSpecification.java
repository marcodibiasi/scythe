package io.github.marcodibiasi.job;

import java.util.Objects;
import java.util.UUID;

/**
 * Everything needed to run a job: its ID, parameters, the user's resource limits and the job's
 * estimates. Immutable.
 *
 * @param jobId the job's ID; set once by the submitting node and never changed
 * @param parameters the job's parameters, which also fix its {@link #jobType()}
 * @param cpuLimitCores the most CPU the job may use, in cores; decimals allowed ({@code 0.5} = at
 *     most half of one core's time, {@code 1.5} = one and a half cores); greater than 0 and finite
 * @param ramLimitBytes the most memory the job may use, chosen by the user, in bytes; greater than 0
 * @param estimatedRamBytes the memory the job is estimated to need, in bytes; not negative and not
 *     greater than {@code ramLimitBytes}
 * @param estimatedCostOperations the estimated work of the job, in basic arithmetic operations; not
 *     negative
 */
public record JobSpecification(
        UUID jobId,
        JobParameters parameters,
        double cpuLimitCores,
        long ramLimitBytes,
        long estimatedRamBytes,
        long estimatedCostOperations) {

    /**
     * Validates the specification. Public so a received specification can be rebuilt with its
     * existing ID; new jobs use {@link #create(JobDefinition, JobParameters, double, long)}.
     *
     * @param jobId the job's ID
     * @param parameters the job's parameters
     * @param cpuLimitCores the most CPU the job may use, in cores; decimals allowed
     * @param ramLimitBytes the most memory the job may use, in bytes
     * @param estimatedRamBytes the memory the job is estimated to need, in bytes
     * @param estimatedCostOperations the estimated work of the job, in basic arithmetic operations
     * @throws NullPointerException if {@code jobId} or {@code parameters} is {@code null}
     * @throws IllegalArgumentException if a limit or estimate is out of range, or the estimated RAM
     *     exceeds the RAM limit
     */
    public JobSpecification {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(parameters, "parameters");
        if (!(cpuLimitCores > 0) || Double.isInfinite(cpuLimitCores)) {
            throw new IllegalArgumentException(
                    "CPU limit must be a finite number greater than 0 cores, got " + cpuLimitCores);
        }
        if (ramLimitBytes <= 0) {
            throw new IllegalArgumentException("RAM limit must be greater than 0 bytes, got " + ramLimitBytes);
        }
        if (estimatedRamBytes < 0) {
            throw new IllegalArgumentException("Estimated RAM must not be negative, got " + estimatedRamBytes);
        }
        if (estimatedCostOperations < 0) {
            throw new IllegalArgumentException(
                    "Estimated cost must not be negative, got " + estimatedCostOperations);
        }
        if (estimatedRamBytes > ramLimitBytes) {
            throw new IllegalArgumentException("Estimated RAM of " + estimatedRamBytes
                    + " bytes exceeds the RAM limit of " + ramLimitBytes + " bytes");
        }
    }

    /**
     * Creates the specification of a new job with a random ID and the estimates of its type.
     *
     * <p>Called once by the submitting node. The ID never changes afterwards: not on pause, on move
     * to another Worker, or on resubmission after a Worker failure. Comparing the limits with the
     * computer owner's maximum is not done here.
     *
     * @param <P> the parameters' type
     * @param definition the definition of the job's type, which provides the estimates
     * @param parameters the job's parameters
     * @param cpuLimitCores the most CPU the job may use, in cores; decimals allowed
     * @param ramLimitBytes the most memory the job may use, in bytes
     * @return the new specification
     * @throws NullPointerException if {@code definition} or {@code parameters} is {@code null}
     * @throws IllegalArgumentException if the definition's type differs from the parameters' type,
     *     or the specification is invalid
     */
    public static <P extends JobParameters> JobSpecification create(
            JobDefinition<P, ?> definition, P parameters, double cpuLimitCores, long ramLimitBytes) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(parameters, "parameters");
        if (definition.jobType() != parameters.jobType()) {
            throw new IllegalArgumentException("Job definition type " + definition.jobType()
                    + " does not match parameters type " + parameters.jobType());
        }
        return new JobSpecification(
                UUID.randomUUID(),
                parameters,
                cpuLimitCores,
                ramLimitBytes,
                definition.estimateRamBytes(parameters),
                definition.estimateCostOperations(parameters));
    }

    /**
     * Returns the job's type, taken from its parameters.
     *
     * @return the job type
     */
    public JobType jobType() {
        return parameters.jobType();
    }
}
