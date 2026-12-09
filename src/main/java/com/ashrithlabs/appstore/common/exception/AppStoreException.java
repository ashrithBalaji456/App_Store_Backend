package com.ashrithlabs.appstore.common.exception;

import org.springframework.http.HttpStatus;

public class AppStoreException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public AppStoreException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public AppStoreException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
