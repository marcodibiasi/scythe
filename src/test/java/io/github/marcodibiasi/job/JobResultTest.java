package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JobResultTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void componentsReadBack() {
        JobResult result = new JobResult(ID, JobType.MONTE_CARLO_PI, new byte[] {1, 2});
        assertEquals(ID, result.jobId());
        assertEquals(JobType.MONTE_CARLO_PI, result.jobType());
        assertArrayEquals(new byte[] {1, 2}, result.output());
    }

    @Test
    void mutatingInputArrayDoesNotChangeResult() {
        byte[] bytes = {1, 2, 3};
        JobResult result = new JobResult(ID, JobType.MONTE_CARLO_PI, bytes);
        bytes[0] = 9;
        assertArrayEquals(new byte[] {1, 2, 3}, result.output());
    }

    @Test
    void mutatingReturnedArrayDoesNotChangeResult() {
        JobResult result = new JobResult(ID, JobType.MONTE_CARLO_PI, new byte[] {1, 2, 3});
        result.output()[0] = 9;
        assertArrayEquals(new byte[] {1, 2, 3}, result.output());
    }

    @Test
    void equalContentIsEqual() {
        JobResult a = new JobResult(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 5});
        JobResult b = new JobResult(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 5});
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new JobResult(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 6}));
    }

    @Test
    void toStringShowsLengthNotContent() {
        assertTrue(new JobResult(ID, JobType.MONTE_CARLO_PI, new byte[3]).toString().contains("3 bytes"));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> new JobResult(null, JobType.MONTE_CARLO_PI, new byte[0]));
        assertThrows(NullPointerException.class, () -> new JobResult(ID, null, new byte[0]));
        assertThrows(NullPointerException.class, () -> new JobResult(ID, JobType.MONTE_CARLO_PI, null));
    }
}
