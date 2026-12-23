package io.github.marcodibiasi.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MatrixMultiplicationParametersTest {

    @Test
    void formulaValuesReadBack() {
        MatrixMultiplicationParameters parameters = MatrixMultiplicationParameters.ofFormula(100);
        assertEquals(100, parameters.size());
        assertEquals(MatrixInputSource.FORMULA, parameters.inputSource());
        assertNull(parameters.seed());
    }

    @Test
    void seedValuesReadBack() {
        MatrixMultiplicationParameters parameters = MatrixMultiplicationParameters.ofSeed(50, 123L);
        assertEquals(50, parameters.size());
        assertEquals(MatrixInputSource.SEED, parameters.inputSource());
        assertEquals(123L, parameters.seed());
    }

    @Test
    void jobTypeIsMatrixMultiplication() {
        assertEquals(JobType.MATRIX_MULTIPLICATION, MatrixMultiplicationParameters.ofFormula(1).jobType());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void nonPositiveSizeIsRejected(int size) {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> MatrixMultiplicationParameters.ofFormula(size));
        assertTrue(e.getMessage().contains("Matrix size"));
    }

    @Test
    void seedSourceWithoutSeedIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new MatrixMultiplicationParameters(10, MatrixInputSource.SEED, null));
        assertTrue(e.getMessage().contains("seed"));
    }

    @Test
    void formulaSourceWithSeedIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new MatrixMultiplicationParameters(10, MatrixInputSource.FORMULA, 5L));
        assertTrue(e.getMessage().contains("seed"));
    }

    @Test
    void nullInputSourceIsRejected() {
        assertThrows(NullPointerException.class, () -> new MatrixMultiplicationParameters(10, null, null));
    }
}
