package com.sgp.simka.util;

/** Kesalahan input/aturan bisnis; pesannya langsung ditampilkan ke pengguna. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) { super(message); }
}
