package com.stockpulse.api.common.error;

import java.util.Objects;
import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final String errorCode;

    public ApiException(HttpStatus httpStatus, String errorCode, String message) {
        super(message);
        this.httpStatus = Objects.requireNonNull(httpStatus, "httpStatus must not be null");
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public ApiException(HttpStatus httpStatus, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = Objects.requireNonNull(httpStatus, "httpStatus must not be null");
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
