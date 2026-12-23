package io.github.marcodibiasi.job;

import java.util.Objects;

/**
 * Parameters of the multiplication of two n x n matrices.
 *
 * @param size the side length n of the two n x n input matrices; greater than 0
 * @param inputSource where the input matrices come from
 * @param seed the seed of the random generator; not {@code null} exactly when
 *     {@code inputSource} is {@link MatrixInputSource#SEED}
 */
public record MatrixMultiplicationParameters(int size, MatrixInputSource inputSource, Long seed)
        implements JobParameters {

    /**
     * Validates the parameters.
     *
     * @param size the side length n of the two n x n input matrices
     * @param inputSource where the input matrices come from
     * @param seed the seed of the random generator, or {@code null} for {@link MatrixInputSource#FORMULA}
     * @throws IllegalArgumentException if {@code size} is not greater than 0, if the source is
     *     {@link MatrixInputSource#SEED} without a seed, or {@link MatrixInputSource#FORMULA} with one
     * @throws NullPointerException if {@code inputSource} is {@code null}
     */
    public MatrixMultiplicationParameters {
        if (size <= 0) {
            throw new IllegalArgumentException("Matrix size must be greater than 0, got " + size);
        }
        Objects.requireNonNull(inputSource, "inputSource");
        if (inputSource == MatrixInputSource.SEED && seed == null) {
            throw new IllegalArgumentException("Matrix seed is required when the input source is SEED, got null");
        }
        if (inputSource == MatrixInputSource.FORMULA && seed != null) {
            throw new IllegalArgumentException(
                    "Matrix seed must be absent when the input source is FORMULA, got " + seed);
        }
    }

    /**
     * Creates parameters whose matrices are computed from the fixed formula.
     *
     * @param size the side length n of the two n x n input matrices; greater than 0
     * @return the parameters, with no seed
     * @throws IllegalArgumentException if {@code size} is not greater than 0
     */
    public static MatrixMultiplicationParameters ofFormula(int size) {
        return new MatrixMultiplicationParameters(size, MatrixInputSource.FORMULA, null);
    }

    /**
     * Creates parameters whose matrices are generated randomly from a seed.
     *
     * @param size the side length n of the two n x n input matrices; greater than 0
     * @param seed the seed of the random generator
     * @return the parameters
     * @throws IllegalArgumentException if {@code size} is not greater than 0
     */
    public static MatrixMultiplicationParameters ofSeed(int size, long seed) {
        return new MatrixMultiplicationParameters(size, MatrixInputSource.SEED, seed);
    }

    /**
     * Returns {@link JobType#MATRIX_MULTIPLICATION}.
     *
     * @return {@link JobType#MATRIX_MULTIPLICATION}
     */
    @Override
    public JobType jobType() {
        return JobType.MATRIX_MULTIPLICATION;
    }
}
