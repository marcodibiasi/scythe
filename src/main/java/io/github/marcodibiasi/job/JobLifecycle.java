package io.github.marcodibiasi.job;

import java.util.Objects;
import java.util.Optional;

/**
 * The current state of a job on one Worker, and the failure message once it failed.
 *
 * <p>Starts at {@link JobState#QUEUED} and only moves along the transitions allowed by
 * {@link JobState#canTransitionTo(JobState)}. This class is mutable and not thread-safe.
 */
public final class JobLifecycle {

    private JobState state = JobState.QUEUED;
    private String failureMessage;

    /**
     * Creates a lifecycle in state {@link JobState#QUEUED}, with no failure message.
     */
    public JobLifecycle() {
    }

    /**
     * Returns the current state.
     *
     * @return the current state
     */
    public JobState state() {
        return state;
    }

    /**
     * Returns the failure message.
     *
     * @return the message given to {@link #fail(String)}; present only in {@link JobState#FAILED}
     */
    public Optional<String> failureMessage() {
        return Optional.ofNullable(failureMessage);
    }

    /**
     * Moves the job to the given state. To enter {@link JobState#FAILED}, use {@link #fail(String)}.
     *
     * @param target the state to move to
     * @throws NullPointerException if {@code target} is {@code null}
     * @throws IllegalArgumentException if {@code target} is {@link JobState#FAILED}; the state is
     *     unchanged
     * @throws IllegalStateException if the transition is not allowed; the state is unchanged
     */
    public void transitionTo(JobState target) {
        Objects.requireNonNull(target, "target");
        if (target == JobState.FAILED) {
            throw new IllegalArgumentException(
                    "Cannot move job to FAILED with transitionTo, use fail(message) to enter FAILED");
        }
        if (!state.canTransitionTo(target)) {
            throw new IllegalStateException("Cannot move job from " + state + " to " + target);
        }
        state = target;
    }

    /**
     * Moves the job from {@link JobState#RUNNING} to {@link JobState#FAILED} and stores the reason.
     *
     * @param message a short plain-text reason, e.g. "not enough memory for a 20000 x 20000
     *     matrix"; no stack trace
     * @throws IllegalArgumentException if {@code message} is {@code null} or blank; the state is
     *     unchanged
     * @throws IllegalStateException if the job is not {@link JobState#RUNNING}; the state is
     *     unchanged
     */
    public void fail(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Failure message must not be null or blank, got " + (message == null ? "null" : "\"" + message + "\""));
        }
        if (!state.canTransitionTo(JobState.FAILED)) {
            throw new IllegalStateException("Cannot move job from " + state + " to " + JobState.FAILED);
        }
        state = JobState.FAILED;
        failureMessage = message;
    }
}
