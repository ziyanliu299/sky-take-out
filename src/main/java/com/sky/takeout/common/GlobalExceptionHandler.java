package com.sky.takeout.common;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

/**
 * Turns every failure into the same {code, msg, data} envelope the frontends
 * expect, so invalid input always comes back as a readable sentence.
 *
 * Much of the validation in this project lives in the database itself: CHECK
 * constraints, foreign keys, and the SIGNAL statements raised by the triggers
 * and by sp_place_order. Those arrive here as SQLExceptions, and the handler
 * unwraps them so the user sees the database's own message rather than a stack
 * trace.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ApiResponse<Void> handleApi(ApiException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Invalid request body");
        return ApiResponse.fail(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<Void> handleUnreadable(HttpMessageNotReadableException e) {
        return ApiResponse.fail("The request body could not be read. Check the field types.");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ApiResponse<Void> handleDuplicate(DuplicateKeyException e) {
        return ApiResponse.fail(describe(e, "That value already exists. Choose a different one."));
    }

    @ExceptionHandler(DataAccessException.class)
    public ApiResponse<Void> handleDataAccess(DataAccessException e) {
        return ApiResponse.fail(describe(e, "The database rejected this operation."));
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleOther(Exception e) {
        String message = e.getMessage();
        return ApiResponse.fail(message == null || message.isBlank()
                ? "Unexpected server error" : message);
    }

    /**
     * Digs the original SQLException out of Spring's wrapper and rewrites the
     * well-known MySQL error codes as plain English. Messages raised with
     * SIGNAL SQLSTATE '45000' are already written for the user, so they pass
     * through unchanged.
     */
    private String describe(DataAccessException e, String fallback) {
        Throwable cause = e;
        while (cause != null && !(cause instanceof SQLException)) {
            cause = cause.getCause();
        }
        if (cause == null) {
            return fallback;
        }
        SQLException sql = (SQLException) cause;
        String state = sql.getSQLState();
        String raw = sql.getMessage() == null ? "" : sql.getMessage();

        if ("45000".equals(state)) {
            return raw;
        }
        return switch (sql.getErrorCode()) {
            case 1062 -> "That value is already taken: " + betweenQuotes(raw);
            case 1451 -> "This record is still referenced by other data and cannot be deleted.";
            case 1452 -> "The referenced record does not exist.";
            case 3819 -> "A value broke a CHECK constraint: " + betweenQuotes(raw);
            case 1406 -> "A value is too long for its column.";
            case 1264 -> "A numeric value is out of range for its column.";
            case 1265 -> "A value is not one of the allowed options for its column.";
            default -> fallback;
        };
    }

    /** Pulls the constraint or value name MySQL quotes in its error text. */
    private String betweenQuotes(String message) {
        int start = message.indexOf('\'');
        int end = message.indexOf('\'', start + 1);
        return (start >= 0 && end > start) ? message.substring(start + 1, end) : message;
    }
}
