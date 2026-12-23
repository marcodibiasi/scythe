package io.github.marcodibiasi.job;

import java.util.Objects;

/**
 * The state of a job on one Worker, with the transitions allowed between states.
 *
 * <p>A state describes the job on a single Worker only. A job moved to another Worker enters that
 * Worker as {@link #QUEUED}, together with its checkpoint. There is no network-level job state.
 *
 * <p>Allowed transitions: {@code QUEUED -> RUNNING}, {@code RUNNING -> PAUSED},
 * {@code RUNNING -> COMPLETED}, {@code RUNNING -> FAILED} and {@code PAUSED -> RUNNING}.
 * {@link #COMPLETED} and {@link #FAILED} are final.
 */
public enum JobState {

    /** Accepted by the Worker and waiting to run. */
    QUEUED,

    /** Being computed by the Worker. */
    RUNNING,

    /** Stopped between two steps; it can resume later. */
    PAUSED,

    /** Finished successfully; a result exists. Final. */
    COMPLETED,

    /** Stopped because of an error; a failure message exists. Final. */
    FAILED;

    /**
     * Tells whether a job in this state may move to the given state.
     *
     * @param target the state to move to
     * @return {@code true} if the transition is allowed
     * @throws NullPointerException if {@code target} is {@code null}
     */
    public boolean canTransitionTo(JobState target) {
        Objects.requireNonNull(target, "target");
        return switch (this) {
            case QUEUED -> target == RUNNING;
            case RUNNING -> target == PAUSED || target == COMPLETED || target == FAILED;
            case PAUSED -> target == RUNNING;
            case COMPLETED, FAILED -> false;
        };
    }

    /**
     * Tells whether this state is final, so no transition leaves it.
     *
     * @return {@code true} for {@link #COMPLETED} and {@link #FAILED}
     */
    public boolean isFinal() {
        return this == COMPLETED || this == FAILED;
    }
}
