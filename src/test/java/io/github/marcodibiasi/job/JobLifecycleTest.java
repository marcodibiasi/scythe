package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class JobLifecycleTest {

    private static final Set<List<JobState>> ALLOWED = Set.of(
            List.of(JobState.QUEUED, JobState.RUNNING),
            List.of(JobState.RUNNING, JobState.PAUSED),
            List.of(JobState.RUNNING, JobState.COMPLETED),
            List.of(JobState.RUNNING, JobState.FAILED),
            List.of(JobState.PAUSED, JobState.RUNNING));

    static JobLifecycle lifecycleIn(JobState s) {
        JobLifecycle lifecycle = new JobLifecycle();
        switch (s) {
            case QUEUED -> { }
            case RUNNING -> lifecycle.transitionTo(JobState.RUNNING);
            case PAUSED -> {
                lifecycle.transitionTo(JobState.RUNNING);
                lifecycle.transitionTo(JobState.PAUSED);
            }
            case COMPLETED -> {
                lifecycle.transitionTo(JobState.RUNNING);
                lifecycle.transitionTo(JobState.COMPLETED);
            }
            case FAILED -> {
                lifecycle.transitionTo(JobState.RUNNING);
                lifecycle.fail("boom");
            }
        }
        return lifecycle;
    }

    private static void move(JobLifecycle lifecycle, JobState target) {
        if (target == JobState.FAILED) {
            lifecycle.fail("some reason");
        } else {
            lifecycle.transitionTo(target);
        }
    }

    static Stream<Arguments> allowedTransitions() {
        return ALLOWED.stream().map(pair -> Arguments.of(pair.get(0), pair.get(1)));
    }

    static Stream<Arguments> forbiddenTransitions() {
        List<Arguments> pairs = Arrays.stream(JobState.values())
                .flatMap(from -> Arrays.stream(JobState.values())
                        .filter(to -> !from.canTransitionTo(to))
                        .map(to -> Arguments.of(from, to)))
                .collect(Collectors.toList());
        assertEquals(20, pairs.size());
        return pairs.stream();
    }

    @Test
    void newLifecycleIsQueuedWithoutMessage() {
        JobLifecycle lifecycle = new JobLifecycle();
        assertEquals(JobState.QUEUED, lifecycle.state());
        assertEquals(Optional.empty(), lifecycle.failureMessage());
    }

    @Test
    void allowedSetIsExactlyTheFiveListedPairs() {
        Set<List<JobState>> computed = Arrays.stream(JobState.values())
                .flatMap(from -> Arrays.stream(JobState.values())
                        .filter(from::canTransitionTo)
                        .map(to -> List.of(from, to)))
                .collect(Collectors.toSet());
        assertEquals(ALLOWED, computed);
    }

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void allowedTransitionSucceeds(JobState from, JobState to) {
        JobLifecycle lifecycle = lifecycleIn(from);
        move(lifecycle, to);
        assertEquals(to, lifecycle.state());
    }

    @ParameterizedTest
    @MethodSource("forbiddenTransitions")
    void forbiddenTransitionIsRejectedAndStateUnchanged(JobState from, JobState to) {
        JobLifecycle lifecycle = lifecycleIn(from);
        Optional<String> messageBefore = lifecycle.failureMessage();
        assertThrows(IllegalStateException.class, () -> move(lifecycle, to));
        assertEquals(from, lifecycle.state());
        assertEquals(messageBefore, lifecycle.failureMessage());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void failWithoutMessageIsRejected(String message) {
        JobLifecycle lifecycle = lifecycleIn(JobState.RUNNING);
        IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> lifecycle.fail(message));
        assertTrue(e.getMessage().contains("Failure message"));
        assertEquals(JobState.RUNNING, lifecycle.state());
        assertEquals(Optional.empty(), lifecycle.failureMessage());
    }

    @Test
    void transitionToFailedIsRejected() {
        JobLifecycle lifecycle = lifecycleIn(JobState.RUNNING);
        assertThrows(IllegalArgumentException.class, () -> lifecycle.transitionTo(JobState.FAILED));
        assertEquals(JobState.RUNNING, lifecycle.state());
    }

    @Test
    void failStoresMessage() {
        JobLifecycle lifecycle = lifecycleIn(JobState.RUNNING);
        lifecycle.fail("not enough memory");
        assertEquals(JobState.FAILED, lifecycle.state());
        assertEquals(Optional.of("not enough memory"), lifecycle.failureMessage());
    }

    @ParameterizedTest
    @EnumSource(JobState.class)
    void onlyCompletedAndFailedAreFinal(JobState state) {
        if (state == JobState.COMPLETED || state == JobState.FAILED) {
            assertTrue(state.isFinal());
        } else {
            assertFalse(state.isFinal());
        }
    }

    @Test
    void transitionToNullIsRejected() {
        assertThrows(NullPointerException.class, () -> new JobLifecycle().transitionTo(null));
        assertThrows(NullPointerException.class, () -> JobState.QUEUED.canTransitionTo(null));
    }
}
