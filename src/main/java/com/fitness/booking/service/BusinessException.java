package com.fitness.booking.service;

import jakarta.ejb.ApplicationException;

/**
 * Domain exception carrying semantic HTTP/UI error categories.
 * Marked with {@code rollback = true} so any EJB/JTA transaction rolls back on failure.
 */
@ApplicationException(rollback = true)
public class BusinessException extends RuntimeException {

    public enum ErrorType {
        VALIDATION(400, "Bad Request"),
        UNAUTHORIZED(401, "Unauthorized"),
        FORBIDDEN(403, "Forbidden"),
        NOT_FOUND(404, "Not Found"),
        CONFLICT(409, "Conflict");

        private final int statusCode;
        private final String reason;

        ErrorType(int statusCode, String reason) {
            this.statusCode = statusCode;
            this.reason = reason;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getReason() {
            return reason;
        }
    }

    private final ErrorType errorType;

    public BusinessException(ErrorType errorType, String message) {
        super(message);
        this.errorType = errorType;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public static BusinessException validation(String message) {
        return new BusinessException(ErrorType.VALIDATION, message);
    }

    public static BusinessException unauthorized(String message) {
        return new BusinessException(ErrorType.UNAUTHORIZED, message);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(ErrorType.FORBIDDEN, message);
    }

    public static BusinessException notFound(String message) {
        return new BusinessException(ErrorType.NOT_FOUND, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(ErrorType.CONFLICT, message);
    }
}
