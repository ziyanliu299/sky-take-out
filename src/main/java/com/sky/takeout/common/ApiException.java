package com.sky.takeout.common;

/** A rejected request that carries a message meant for the end user. */
public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}
