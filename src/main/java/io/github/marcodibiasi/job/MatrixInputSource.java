package io.github.marcodibiasi.job;

/**
 * Where the input matrices of a matrix multiplication come from.
 */
public enum MatrixInputSource {

    /** The matrices are computed from a fixed formula; no seed is used. */
    FORMULA,

    /** The matrices are generated randomly from a seed. */
    SEED
}
