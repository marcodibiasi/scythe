package io.github.marcodibiasi.job;

/**
 * Random generator (SplitMix64) whose state can be read and restored. Not safe for use by several
 * threads at once.
 *
 * <p>It exists because {@link java.util.Random} and {@link java.util.SplittableRandom} do not expose
 * their state, which a checkpoint needs. The algorithm is fixed here, so the same seed gives the
 * same numbers on every computer and every Java version.
 */
final class SplitMix64 {

    /** Added to the state on every draw. */
    private static final long GAMMA = 0x9E3779B97F4A7C15L;

    private long state;

    /** Starts from a seed, or from the {@link #state()} of another generator; any value is valid. */
    SplitMix64(long state) {
        this.state = state;
    }

    /** Returns the current state; a generator created from it continues with the same numbers. */
    long state() {
        return state;
    }

    /** Returns the next number; every {@code long} value is possible. */
    long nextLong() {
        state += GAMMA;
        long z = state;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Returns the next number from 0 (included) to 1 (excluded); uses one {@link #nextLong()}. */
    double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    /** Returns the state after {@code draws} calls to {@link #nextLong()} starting from a seed. */
    static long stateAfter(long seed, long draws) {
        // Overflow wraps around on purpose, exactly as the state does in nextLong().
        return seed + draws * GAMMA;
    }
}
