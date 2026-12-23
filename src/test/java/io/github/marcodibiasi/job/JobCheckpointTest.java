package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class JobCheckpointTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void componentsReadBack() {
        JobCheckpoint checkpoint = new JobCheckpoint(ID, JobType.MONTE_CARLO_PI, new byte[] {1, 2});
        assertEquals(ID, checkpoint.jobId());
        assertEquals(JobType.MONTE_CARLO_PI, checkpoint.jobType());
        assertArrayEquals(new byte[] {1, 2}, checkpoint.state());
    }

    @Test
    void mutatingInputArrayDoesNotChangeCheckpoint() {
        byte[] bytes = {1, 2, 3};
        JobCheckpoint checkpoint = new JobCheckpoint(ID, JobType.MONTE_CARLO_PI, bytes);
        bytes[0] = 9;
        assertArrayEquals(new byte[] {1, 2, 3}, checkpoint.state());
    }

    @Test
    void mutatingReturnedArrayDoesNotChangeCheckpoint() {
        JobCheckpoint checkpoint = new JobCheckpoint(ID, JobType.MONTE_CARLO_PI, new byte[] {1, 2, 3});
        checkpoint.state()[0] = 9;
        assertArrayEquals(new byte[] {1, 2, 3}, checkpoint.state());
    }

    @Test
    void equalContentIsEqual() {
        JobCheckpoint a = new JobCheckpoint(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 5});
        JobCheckpoint b = new JobCheckpoint(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 5});
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new JobCheckpoint(ID, JobType.MATRIX_MULTIPLICATION, new byte[] {4, 6}));
    }

    @Test
    void toStringShowsLengthNotContent() {
        assertTrue(new JobCheckpoint(ID, JobType.MONTE_CARLO_PI, new byte[3]).toString().contains("3 bytes"));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> new JobCheckpoint(null, JobType.MONTE_CARLO_PI, new byte[0]));
        assertThrows(NullPointerException.class, () -> new JobCheckpoint(ID, null, new byte[0]));
        assertThrows(NullPointerException.class, () -> new JobCheckpoint(ID, JobType.MONTE_CARLO_PI, null));
    }
}
